package dev.lemoyne.comfort;

import android.content.ComponentName;
import android.content.Intent;
import android.os.SystemClock;

import hmgapi.client.HmgApi;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.Method;

/**
 * Low-overhead cabin telemetry & QuickBoot STR resume daemon run under app_process
 * (user=system, start=android) by hmgapid.
 *
 *  - Launches once sys.boot_completed=1 so zero Dalvik startup work runs during early zygote boot.
 *  - Suppresses service wakeups during silent parked wakes
 *    (Bluelink polls, charge checks, door unlock, or Mobis BlackScreen / AV-PowerOff).
 *  - Defers starting ComfortService by 12 s on cold boot (or until Wireless AA / CarPlay TCP
 *    projection is already established) so the projection connect window stays contention-free.
 *  - Starts ComfortService directly via ActivityManagerNative Binder IPC (0 am shell forks).
 */
public final class CabinDaemon {
    private static final String TAG = "HmgComfort";
    private static final String MOD_ID = "hmgapi-comfort";
    private static final File STATE_FILE = new File("/data/hmgapi/public/state.json");
    private static final File WAKE_FILE = new File("/data/hmgapi/public/wake");

    private static Method getPropMethod;
    private static Object cachedAm;
    private static Method cachedStartService;
    private static int cachedStartServiceArity;

    private static volatile OccupantSignalProbe activeProbe;
    private static volatile OccupantSignalProbe.LoopbackServer activeServer;
    private static StandaloneTransport.Server standaloneServer;
    private static StandaloneVehicleBridge standaloneBridge;
    private static boolean standalone;
    private static volatile boolean modDisabled = false;
    private static long lastStateMtime = -1L;

    private CabinDaemon() {}

    public static void main(String[] args) {
        standalone = args.length == 1 && "standalone".equals(args[0]);
        if (standalone && !StandaloneVehicleBridge.standaloneEnabled()) return;
        initSystemProperties();
        log("cabin telemetry daemon started");

        while (!"1".equals(getProp("sys.boot_completed"))) {
            sleepQuietly(50);
        }

        long bootReadyAtMs = SystemClock.elapsedRealtime();
        startProbeServer();
        refreshEnabledState(true);

        long lastSleepGap = currentSleepGap();
        long lastWakeSeq = readWakeSeq();

        OccupantSignalProbe p0 = activeProbe;
        int lastMobisSleeping = p0 == null ? -1 : p0.readMobisSleepingFast();
        int lastIgnOn = p0 == null ? -1 : p0.readIgnStatusFast();
        boolean wasSilent = isSilentWakeNow();
        boolean serviceStartedOnce = false;
        long lastStartAttemptMs = 0L;
        long lastSupervisorMs = SystemClock.elapsedRealtime();
        int mobisTick = 0;

        // Resident QuickBoot STR, wake.sh, Mobis BlackScreen/AV-Off, and ComfortService supervisor
        while (true) {
            if (standalone && !StandaloneVehicleBridge.standaloneEnabled()) return;
            if (standalone && standaloneServer != null && !standaloneServer.healthy()) System.exit(1);
            sleepQuietly(wasSilent ? 1500L : 200L);
            refreshEnabledState(false);

            long now = SystemClock.elapsedRealtime();
            long gap = currentSleepGap();
            long wakeSeq = readWakeSeq();
            boolean gapWoke = gap - lastSleepGap >= 3000L;
            boolean seqWoke = wakeSeq > lastWakeSeq;
            lastSleepGap = gap;
            lastWakeSeq = wakeSeq;

            boolean mobisWoke = false;
            boolean ignWoke = false;
            boolean silentCleared = false;
            mobisTick++;
            if (wasSilent || gapWoke || seqWoke || mobisTick >= 7) {
                mobisTick = 0;
                OccupantSignalProbe p = activeProbe;
                int ms = p == null ? -1 : p.readMobisSleepingFast();
                int ign = p == null ? -1 : p.readIgnStatusFast();
                int pwr = p == null ? -1 : p.readPowerStatusFast();
                boolean silentNow = ComfortPolicy.isSilentParkedStandby(pwr, ms, ign);

                if (ms == 0 || ms == 1) {
                    if (lastMobisSleeping == 1 && ms == 0) {
                        mobisWoke = true;
                    } else if (lastMobisSleeping == 0 && ms == 1 && ign != 1 && p != null) {
                        p.onWake();
                        if (standaloneBridge != null) standaloneBridge.onWake();
                    }
                    lastMobisSleeping = ms;
                }
                if (ign == 0 || ign == 1) {
                    if (lastIgnOn == 0 && ign == 1) {
                        ignWoke = true;
                    }
                    lastIgnOn = ign;
                }
                if (wasSilent && !silentNow) {
                    silentCleared = true;
                }
                wasSilent = silentNow;
            }

            if (modDisabled || wasSilent) {
                continue;
            }

            if (gapWoke || seqWoke || mobisWoke || silentCleared) {
                OccupantSignalProbe p = activeProbe;
                if (p != null) {
                    p.onWake();
                    if (standaloneBridge != null) standaloneBridge.onWake();
                }
                if (startComfortServiceDirect(ComfortService.ACTION_MOBIS_SCREEN_ON)) {
                    serviceStartedOnce = true;
                    lastStartAttemptMs = now;
                    lastSupervisorMs = now;
                }
                continue;
            }

            if (ignWoke) {
                OccupantSignalProbe p = activeProbe;
                if (p != null) {
                    p.onWake();
                    if (standaloneBridge != null) standaloneBridge.onWake();
                }
                if (startComfortServiceDirect(ComfortService.ACTION_MOBIS_SCREEN_ON)) {
                    serviceStartedOnce = true;
                    lastStartAttemptMs = now;
                    lastSupervisorMs = now;
                }
                continue;
            }

            if (!serviceStartedOnce) {
                if (now - lastStartAttemptMs >= 3000L
                        && ComfortPolicy.isColdBootRunwayReady(
                                now,
                                bootReadyAtMs,
                                ComfortPolicy.COLD_BOOT_RUNWAY_MS,
                                ComfortPolicy.isProjectionTcpConnected(),
                                false)) {
                    lastStartAttemptMs = now;
                    if (startComfortServiceDirect(ComfortService.ACTION_ENSURE_RUNNING)) {
                        serviceStartedOnce = true;
                        lastSupervisorMs = now;
                        log("started ComfortService via Binder after cold-boot runway");
                    }
                }
            } else if (now - lastSupervisorMs >= 60000L) {
                lastSupervisorMs = now;
                OccupantSignalProbe.LoopbackServer srv = activeServer;
                long since = standalone ? (standaloneServer == null ? Long.MAX_VALUE : standaloneServer.msSinceLastClient())
                        : (srv == null ? Long.MAX_VALUE : srv.msSinceLastClient());
                if (since > 45000L) {
                    boolean started = startComfortServiceDirect(ComfortService.ACTION_ENSURE_RUNNING);
                    log("service supervisor recovery " + (started ? "requested" : "unavailable"));
                }
            }
        }
    }

    private static boolean isSilentWakeNow() {
        OccupantSignalProbe p = activeProbe;
        int pwr = p == null ? -1 : p.readPowerStatusFast();
        int ms = p == null ? -1 : p.readMobisSleepingFast();
        int ign = p == null ? -1 : p.readIgnStatusFast();
        return ComfortPolicy.isSilentParkedStandby(pwr, ms, ign);
    }

    private static boolean startComfortServiceDirect(String action) {
        if (!"1".equals(getProp("sys.boot_completed")) || modDisabled
                || (standalone && !StandaloneVehicleBridge.standaloneEnabled())) {
            return false;
        }
        try {
            Intent svc = new Intent(action);
            svc.setComponent(new ComponentName("dev.lemoyne.comfort", "dev.lemoyne.comfort.ComfortService"));
            Object am = cachedAm;
            Method m = cachedStartService;
            int arity = cachedStartServiceArity;
            if (am == null || m == null) {
                Class<?> amn = Class.forName("android.app.ActivityManagerNative");
                am = amn.getMethod("getDefault").invoke(null);
                if (am != null) {
                    Method[] methods = am.getClass().getMethods();
                    for (int i = 0; i < methods.length; i++) {
                        Method cand = methods[i];
                        if (!"startService".equals(cand.getName())) continue;
                        int len = cand.getParameterTypes().length;
                        if (len == 4 || len == 5 || len == 3) {
                            m = cand;
                            arity = len;
                            break;
                        }
                    }
                }
                if (am != null && m != null) {
                    cachedAm = am;
                    cachedStartService = m;
                    cachedStartServiceArity = arity;
                }
            }
            if (am != null && m != null) {
                Object comp;
                if (arity == 4) {
                    comp = m.invoke(am, null, svc, null, Integer.valueOf(0));
                } else if (arity == 5) {
                    comp = m.invoke(am, null, svc, null, "android", Integer.valueOf(0));
                } else {
                    comp = m.invoke(am, null, svc, null);
                }
                return comp != null;
            }
        } catch (Throwable ignored) {
            cachedAm = null;
            cachedStartService = null;
        }
        // Fallback only if ActivityManagerNative reflection was unavailable on this firmware
        try {
            Process p = new ProcessBuilder(
                    "/system/bin/am", "startservice", "--user", "0",
                    "-a", action,
                    "-n", "dev.lemoyne.comfort/.ComfortService")
                    .redirectErrorStream(true)
                    .start();
            return p.waitFor() == 0;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void startProbeServer() {
        OccupantSignalProbe probe = new OccupantSignalProbe(
                new OccupantSignalProbe.ReflectionGen5wSignalSource(new CabinPushBridge()));
        activeProbe = probe;
        try {
            if (standalone) {
                standaloneBridge = new StandaloneVehicleBridge();
                standaloneServer = new StandaloneTransport.Server(probe,standaloneBridge);
                standaloneServer.start();
                log("Nemesis cabin bridge started");
                return;
            }
            OccupantSignalProbe.LoopbackServer srv =
                    new OccupantSignalProbe.LoopbackServer(probe, OccupantSignalProbe.DEFAULT_PORT);
            srv.start();
            activeServer = srv;
            log("cabin telemetry bridge listening on 127.0.0.1:" + OccupantSignalProbe.DEFAULT_PORT);
        } catch (Throwable t) {
            log("cabin telemetry bridge unavailable: " + t.getClass().getSimpleName());
            if (standalone) System.exit(1);
        }
    }

    private static void refreshEnabledState(boolean force) {
        if (standalone) {
            modDisabled = !StandaloneVehicleBridge.standaloneEnabled();
            return;
        }
        long mtime = STATE_FILE.isFile() ? STATE_FILE.lastModified() : 0L;
        if (!force && mtime == lastStateMtime) return;
        if (mtime > 0L) {
            try {
                String raw = ComfortPolicy.readSmallTextFile(STATE_FILE.getAbsolutePath());
                if (!raw.isEmpty()) {
                    JSONObject root = new JSONObject(raw);
                    JSONObject mods = root.optJSONObject("mods");
                    JSONObject mod = mods == null ? null : mods.optJSONObject(MOD_ID);
                    if (mod != null) {
                        modDisabled = !mod.optBoolean("enabled", true);
                        lastStateMtime = mtime;
                        return;
                    }
                }
            } catch (Throwable ignored) {}
        }
        try {
            HmgApi api = HmgApi.connect().timeout(3500);
            if (ComfortEngine.isModExplicitlyDisabled(api)) {
                modDisabled = true;
                lastStateMtime = mtime;
                return;
            }
            modDisabled = false;
            lastStateMtime = mtime;
        } catch (Throwable ignored) {}
    }

    private static long currentSleepGap() {
        return SystemClock.elapsedRealtime() - SystemClock.uptimeMillis();
    }

    static long readWakeSeq() {
        if (!WAKE_FILE.isFile()) return 0L;
        FileInputStream in = null;
        try {
            in = new FileInputStream(WAKE_FILE);
            byte[] b = new byte[32];
            int n = in.read(b);
            if (n <= 0) return 0L;
            return Long.parseLong(new String(b, 0, n, "UTF-8").trim());
        } catch (Throwable ignored) {
            return 0L;
        } finally {
            if (in != null) try { in.close(); } catch (Throwable ignored) {}
        }
    }

    private static void initSystemProperties() {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            getPropMethod = sp.getMethod("get", String.class);
        } catch (Throwable ignored) {}
    }

    private static String getProp(String key) {
        if (getPropMethod != null) {
            try {
                Object v = getPropMethod.invoke(null, key);
                return v == null ? "" : String.valueOf(v).trim();
            } catch (Throwable ignored) {}
        }
        return "";
    }

    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void log(String msg) {
        String line = "[hmgapi-comfort] " + msg;
        DiagnosticLog.i(TAG, line);
    }
}
