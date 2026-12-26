package dev.lemoyne.comfort;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.PowerManager;
import android.os.SystemClock;

import hmgapi.client.HmgApi;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Background coordinator for Comfort:
 * - Multi-tier cold/warm seat & steering wheel climate on EV Ready and plugged-in/Utility cabin sessions
 */
public final class ComfortEngine {
    private static final String TAG = "HmgComfort";
    private static final String MOD_ID = "hmgapi-comfort";
    private static final String HW_PREFS = "comfort_hw_caps";
    private static final File STATE_FILE = new File("/data/hmgapi/public/state.json");
    private static final long COLD_BOOT_UPTIME_GUARD_MS = 26_000L;
    static final String[] READ_KEYS = {
        "hv.ready", "gear.park", "charging", "outside_temp_f", "outside_temp", "wheel_heat",
        "seat_heat.driver", "seat_heat.passenger", "seat_heat.rear_left", "seat_heat.rear_right",
        "seat_vent.driver", "seat_vent.passenger",
        "seat_state.driver", "seat_state.passenger", "seat_state.rear_left", "seat_state.rear_right"
    };

    public interface Listener {
        void onStateUpdated(Snapshot snapshot);
    }

    public static final class Snapshot {
        public final ComfortConfig config;
        public final Map<String, String> readings;
        public final OccupantSignalProbe.PassengerPresence passengerPresence;
        public final OccupantSignalProbe.CabinState cabinState;
        public final OccupantSignalProbe.SeatCapabilities seatCaps;
        public final String lastClimateStatus;
        public final boolean connected;
        public final boolean metricUnits;
        public final long configSeq;
        public final String watchdogState, watchdogLastCheck, watchdogResult;

        Snapshot(
                ComfortConfig config,
                Map<String, String> readings,
                OccupantSignalProbe.PassengerPresence passengerPresence,
                OccupantSignalProbe.CabinState cabinState,
                OccupantSignalProbe.SeatCapabilities seatCaps,
                String lastClimateStatus,
                boolean connected) {
            this(config, readings, passengerPresence, cabinState, seatCaps,
                    lastClimateStatus, connected, false, 0L);
        }

        Snapshot(
                ComfortConfig config,
                Map<String, String> readings,
                OccupantSignalProbe.PassengerPresence passengerPresence,
                OccupantSignalProbe.CabinState cabinState,
                OccupantSignalProbe.SeatCapabilities seatCaps,
                String lastClimateStatus,
                boolean connected,
                boolean metricUnits) {
            this(config, readings, passengerPresence, cabinState, seatCaps,
                    lastClimateStatus, connected, metricUnits, 0L);
        }

        Snapshot(
                ComfortConfig config,
                Map<String, String> readings,
                OccupantSignalProbe.PassengerPresence passengerPresence,
                OccupantSignalProbe.CabinState cabinState,
                OccupantSignalProbe.SeatCapabilities seatCaps,
                String lastClimateStatus,
                boolean connected,
                boolean metricUnits,
                long configSeq) {
            this(config, readings, passengerPresence, cabinState, seatCaps, lastClimateStatus,
                    connected, metricUnits, configSeq, "Waiting for vehicle start", "Not yet", "No scheduled check yet");
        }

        Snapshot(ComfortConfig config, Map<String, String> readings,
                OccupantSignalProbe.PassengerPresence passengerPresence,
                OccupantSignalProbe.CabinState cabinState,
                OccupantSignalProbe.SeatCapabilities seatCaps, String lastClimateStatus,
                boolean connected, boolean metricUnits, long configSeq,
                String watchdogState, String watchdogLastCheck, String watchdogResult) {
            this.config = config;
            this.watchdogState = watchdogState;
            this.watchdogLastCheck = watchdogLastCheck;
            this.watchdogResult = watchdogResult;
            this.readings = readings;
            this.passengerPresence = passengerPresence == null
                    ? OccupantSignalProbe.PassengerPresence.UNAVAILABLE
                    : passengerPresence;
            this.cabinState = cabinState == null
                    ? OccupantSignalProbe.CabinState.UNAVAILABLE
                    : cabinState;
            this.seatCaps = seatCaps == null
                    ? OccupantSignalProbe.SeatCapabilities.UNKNOWN
                    : seatCaps;
            this.lastClimateStatus = lastClimateStatus;
            this.connected = connected;
            this.metricUnits = metricUnits;
            this.configSeq = configSeq;
        }
    }

    private static ComfortEngine instance;

    public static synchronized ComfortEngine getInstance(Context ctx) {
        if (instance == null) {
            instance = new ComfortEngine(ctx.getApplicationContext());
        }
        return instance;
    }

    /**
     * Reads vehicle telemetry in <= 8-key batches so hmgapid's wire MAX_ARGS (16) is never exceeded,
     * falling back per-key if an older HMG-API runtime has not declared one of the newer readings.
     */
    static Map<String, String> readVehicleReadings(HmgApi api, String[] keys) throws IOException {
        Map<String, String> merged = new LinkedHashMap<String, String>();
        List<String[]> batches = ComfortPolicy.chunkVehicleKeys(keys, ComfortPolicy.MAX_VEHICLE_BATCH_KEYS);
        for (int i = 0; i < batches.size(); i++) {
            String[] batch = batches.get(i);
            try {
                Map<String, String> part = api.vehicle(batch);
                if (part != null) {
                    merged.putAll(part);
                }
            } catch (HmgApi.HmgApiException e) {
                String msg = e.getMessage() == null ? "" : e.getMessage();
                if (msg.contains("not declared")) {
                    for (int k = 0; k < batch.length; k++) {
                        String key = batch[k];
                        try {
                            Map<String, String> single = api.vehicle(key);
                            String val = single == null ? null : single.get(key);
                            merged.put(key, val == null ? "-" : val);
                        } catch (HmgApi.HmgApiException e2) {
                            String m2 = e2.getMessage() == null ? "" : e2.getMessage();
                            if (m2.contains("not declared")) {
                                merged.put(key, "-");
                            } else {
                                throw e2;
                            }
                        }
                    }
                } else {
                    throw e;
                }
            }
        }
        return merged;
    }

    /**
     * Returns true ONLY when hmgapid definitively answers code 13 ("not allowed" / mod disabled)
     * across two checks, preventing transient cold-boot conditions — hmgapid not up yet, socket
     * timeout, MAX_WORKERS busy (code 75), or brief PackageManager list rewrites — from stopping
     * or skipping ComfortService.
     */
    public static boolean isModExplicitlyDisabled(HmgApi api) {
        if (api == null) return false;
        try {
            if (api.call("whoami").code != 13) return false;
            sleepQuietly(300);
            return api.call("whoami").code == 13;
        } catch (IOException e) {
            return false;
        }
    }

    private final Context appContext;
    private final boolean standaloneMode = !StandaloneVehicleBridge.isHmgApiInstalled();
    private final List<Listener> listeners = new ArrayList<Listener>();
    private final ComfortPolicy.DriveTracker driveTracker = new ComfortPolicy.DriveTracker();
    private final ComfortPolicy.TemperatureWatchdog temperatureWatchdog = new ComfortPolicy.TemperatureWatchdog();
    private final ComfortPolicy.InitialRecovery initialRecovery = new ComfortPolicy.InitialRecovery();
    private final ComfortPolicy.ClimateAdjustmentTracker adjustmentTracker =
            new ComfortPolicy.ClimateAdjustmentTracker();
    private final ComfortPolicy.PassengerBoardingTracker boardingTracker =
            new ComfortPolicy.PassengerBoardingTracker();
    private final OccupantSignalProbe.LoopbackClient occupancyClient =
            new OccupantSignalProbe.LoopbackClient(OccupantSignalProbe.DEFAULT_PORT, null);

    private volatile ComfortConfig config = ComfortConfig.defaults();
    private volatile Map<String, String> lastReadings = new LinkedHashMap<String, String>();
    private volatile OccupantSignalProbe.PassengerPresence lastPassengerPresence =
            OccupantSignalProbe.PassengerPresence.UNAVAILABLE;
    private volatile OccupantSignalProbe.CabinState lastCabinState =
            OccupantSignalProbe.CabinState.UNAVAILABLE;
    private volatile OccupantSignalProbe.SeatCapabilities seatCaps =
            OccupantSignalProbe.SeatCapabilities.UNKNOWN;
    private volatile int tempUnit = OccupantSignalProbe.TEMP_UNIT_UNKNOWN;
    private volatile String lastClimateStatus = "Waiting for vehicle start";
    private volatile boolean connected;
    private volatile boolean running;
    private volatile boolean reloadSettings = true;
    private volatile boolean forceClimateRun;
    private volatile boolean mobisAwake = true;
    private volatile boolean uiForeground;
    private final Object wakeLock = new Object();
    private final ComfortPolicy.SettingsSyncGuard syncGuard =
            new ComfortPolicy.SettingsSyncGuard();
    private boolean wakeSignaled;
    private boolean lastPublicStateDisabled;
    private Thread worker;
    private Thread saveWorker;
    private int tempTimeoutRetries;
    private long lastEngineSleepGap = Long.MIN_VALUE;
    private long lastEngineWakeSeq = Long.MIN_VALUE;
    private int lastEngineMobisSleeping = -1;
    private boolean showingAccStandbyNote;

    private ComfortEngine(Context appContext) {
        this.appContext = appContext;
        this.seatCaps = loadCachedSeatCapabilities(appContext);
        this.tempUnit = loadCachedTempUnit(appContext);
        if (!standaloneMode) refreshFromPublicStateFile();
        this.reloadSettings = true;
    }

    private static OccupantSignalProbe.SeatCapabilities loadCachedSeatCapabilities(Context ctx) {
        if (ctx == null) return OccupantSignalProbe.SeatCapabilities.UNKNOWN;
        try {
            SharedPreferences sp = ctx.getSharedPreferences(HW_PREFS, Context.MODE_PRIVATE);
            return new OccupantSignalProbe.SeatCapabilities(
                    sp.getInt("front_vent", -1),
                    sp.getInt("rear_left_heat", -1),
                    sp.getInt("rear_right_heat", -1));
        } catch (Throwable ignored) {
            return OccupantSignalProbe.SeatCapabilities.UNKNOWN;
        }
    }

    private static int loadCachedTempUnit(Context ctx) {
        if (ctx == null) return OccupantSignalProbe.TEMP_UNIT_UNKNOWN;
        try {
            SharedPreferences sp = ctx.getSharedPreferences(HW_PREFS, Context.MODE_PRIVATE);
            int u = sp.getInt("temp_unit", OccupantSignalProbe.TEMP_UNIT_UNKNOWN);
            return (u == OccupantSignalProbe.TEMP_UNIT_C || u == OccupantSignalProbe.TEMP_UNIT_F)
                    ? u
                    : OccupantSignalProbe.TEMP_UNIT_UNKNOWN;
        } catch (Throwable ignored) {
            return OccupantSignalProbe.TEMP_UNIT_UNKNOWN;
        }
    }

    private boolean isMetricUnits() {
        return tempUnit == OccupantSignalProbe.TEMP_UNIT_C;
    }

    private void updateSeatCapabilities(OccupantSignalProbe.SeatCapabilities live) {
        if (live == null) return;
        OccupantSignalProbe.SeatCapabilities prev = this.seatCaps;
        OccupantSignalProbe.SeatCapabilities next = prev.mergeKnown(live);
        if (!next.equals(prev)) {
            this.seatCaps = next;
            try {
                SharedPreferences sp = appContext.getSharedPreferences(HW_PREFS, Context.MODE_PRIVATE);
                sp.edit()
                        .putInt("front_vent", next.frontVent)
                        .putInt("rear_left_heat", next.rearLeftHeat)
                        .putInt("rear_right_heat", next.rearRightHeat)
                        .apply();
            } catch (Throwable ignored) {
            }
            DiagnosticLog.i(TAG, "[hmgapi-comfort] detected seat hardware capabilities: " + next.summary());
        }
    }

    private void updateTempUnit(int liveUnit, Map<String, String> rawReadings) {
        int next = OccupantSignalProbe.TEMP_UNIT_UNKNOWN;
        if (liveUnit == OccupantSignalProbe.TEMP_UNIT_C || liveUnit == OccupantSignalProbe.TEMP_UNIT_F) {
            next = liveUnit;
        } else if (this.tempUnit == OccupantSignalProbe.TEMP_UNIT_UNKNOWN && rawReadings != null) {
            float f = ComfortPolicy.parseAmbientF(rawReadings.get("outside_temp_f"));
            float c = ComfortPolicy.parseAmbientC(rawReadings.get("outside_temp"));
            if (Float.isNaN(f) && !Float.isNaN(c)) {
                next = OccupantSignalProbe.TEMP_UNIT_C;
            }
        }
        if ((next == OccupantSignalProbe.TEMP_UNIT_C || next == OccupantSignalProbe.TEMP_UNIT_F)
                && next != this.tempUnit) {
            this.tempUnit = next;
            try {
                SharedPreferences sp = appContext.getSharedPreferences(HW_PREFS, Context.MODE_PRIVATE);
                sp.edit().putInt("temp_unit", next).apply();
            } catch (Throwable ignored) {
            }
            DiagnosticLog.i(TAG, "[hmgapi-comfort] detected vehicle temperature unit: "
                    + (next == OccupantSignalProbe.TEMP_UNIT_C ? "C" : "F"));
        }
    }

    public synchronized void ensureStarted() {
        if (running && worker != null && worker.isAlive()) return;
        running = true;
        worker = new Thread("ComfortEngineLoop") {
            @Override
            public void run() {
                loop();
            }
        };
        worker.setDaemon(true);
        worker.start();
    }

    public synchronized void stop() {
        flushPendingSettingsSave();
        running = false;
        wakeWorker();
        if (worker != null) {
            worker.interrupt();
            worker = null;
        }
    }

    public void addListener(Listener l) {
        synchronized (listeners) {
            if (!listeners.contains(l)) listeners.add(l);
        }
        l.onStateUpdated(snapshot());
    }

    public void removeListener(Listener l) {
        synchronized (listeners) {
            listeners.remove(l);
        }
    }

    String backendName() { return standaloneMode ? "Nemesis" : "HMG-API"; }

    public long getConfigSeq() {
        return syncGuard.getConfigSeq();
    }

    public Snapshot snapshot() {
        ComfortConfig cfg;
        long seq;
        synchronized (syncGuard) {
            cfg = config;
            seq = syncGuard.getConfigSeq();
        }
        ComfortPolicy.TemperatureWatchdog.Status wd = temperatureWatchdog.status();
        long now = SystemClock.elapsedRealtime();
        Map<String, String> readings = new LinkedHashMap<String, String>(lastReadings);
        OccupantSignalProbe.CabinState cabin = lastCabinState;
        boolean completed = driveTracker.isCompleted();
        boolean active = ComfortPolicy.isContinuingClimateSession(readings,
                isScreenInteractive(cabin), cabin.ignOn, completed);
        boolean enabled = cfg.climateEnabled && cfg.watchdogEnabled;
        String state = !cfg.watchdogEnabled ? "Disabled" : !cfg.climateEnabled ? "Auto climate off"
                : !connected ? (standaloneMode ? "Waiting for Nemesis" : "Waiting for HMG-API") : !completed ? "Waiting for initial check"
                : !active ? "Waiting for powered cabin" : initialRecovery.isPending() ? "Initial recovery pending"
                : wd.nextDue < 0L ? "Arming" : wd.nextDue <= now ? "Check due"
                : "Next check in " + ((wd.nextDue - now + 999L) / 1000L) + " s";
        String last = !enabled || wd.lastEvaluation < 0L ? "Not yet"
                : Math.max(0L, (now - wd.lastEvaluation) / 1000L) + " s ago";
        return new Snapshot(cfg, readings, lastPassengerPresence, cabin, seatCaps,
                lastClimateStatus, connected, isMetricUnits(), seq, state, last,
                enabled ? wd.result : "Not running");
    }

    /**
     * Updates in-memory configuration immediately on UI edit and schedules a single
     * debounced {@code setting-set} write so rapid stepper taps never snap back or
     * spawn concurrent {@code Engine publish-state} Dalvik forks.
     */
    public void applyUserConfig(ComfortConfig next) {
        if (next == null) return;
        synchronized (syncGuard) {
            this.config = next;
            DiagnosticLog.setLocalConsent(next.diagnosticsEnabled);
            this.reloadSettings = false;
            syncGuard.onLocalEdit(next, SystemClock.elapsedRealtime());
            ensureSaveWorkerLocked();
            syncGuard.notifyAll();
        }
    }

    public void flushPendingSettingsSave() {
        synchronized (syncGuard) {
            if (!syncGuard.hasPendingOrInFlightSave()) {
                return;
            }
            syncGuard.requestImmediateFlush(SystemClock.elapsedRealtime());
            ensureSaveWorkerLocked();
            syncGuard.notifyAll();
        }
    }

    private void ensureSaveWorkerLocked() {
        if (saveWorker != null && saveWorker.isAlive()) {
            return;
        }
        saveWorker = new Thread("ComfortSettingsSaver") {
            @Override
            public void run() {
                runSaveLoop();
            }
        };
        saveWorker.setDaemon(true);
        saveWorker.start();
    }

    private void runSaveLoop() {
        while (true) {
            ComfortConfig toWrite;
            synchronized (syncGuard) {
                long waitMs = syncGuard.msUntilNextSave(SystemClock.elapsedRealtime());
                if (waitMs < 0L) {
                    saveWorker = null;
                    return;
                }
                if (waitMs > 0L) {
                    try {
                        syncGuard.wait(waitMs);
                    } catch (InterruptedException ignored) {
                    }
                    continue;
                }
                toWrite = syncGuard.takeDueSave(SystemClock.elapsedRealtime());
                if (toWrite == null) {
                    continue;
                }
            }

            try {
                JSONObject payload = toJson(toWrite);
                for (int attempt = 0; attempt < 2; attempt++) {
                    try {
                        VehicleConnection connection = new VehicleConnection(3000);
                        if (connection.standalone != standaloneMode) throw new IOException("Runtime changed");
                        connection.saveSettings(payload);
                        break;
                    } catch (Throwable err) {
                        if (attempt == 0 && syncGuard.msUntilNextSave(SystemClock.elapsedRealtime()) < 0L) {
                            sleepQuietly(300);
                        } else {
                            DiagnosticLog.w(TAG, "[hmgapi-comfort] settings save failed: " + err.getClass().getSimpleName());
                        }
                    }
                }
            } catch (Throwable err) {
                DiagnosticLog.w(TAG, "[hmgapi-comfort] settings encode failed: " + err.getClass().getSimpleName());
            } finally {
                synchronized (syncGuard) {
                    syncGuard.onSaveFinished(SystemClock.elapsedRealtime());
                }
            }
        }
    }

    public void setUiForeground(boolean foreground) {
        this.uiForeground = foreground;
        if (foreground) {
            mobisAwake = true;
            wakeWorker();
        }
    }

    public void onScreenOff() {
        mobisAwake = false;
        wakeWorker();
    }

    public void onScreenOn() {
        mobisAwake = true;
        wakeWorker();
    }

    public void onVehiclePowerOff() {
        mobisAwake = false;
        driveTracker.onPowerOff(); // invalidate in-flight command batches before clearing their state
        adjustmentTracker.reset();
        temperatureWatchdog.reset();
        initialRecovery.reset();
        boardingTracker.reset();
        tempTimeoutRetries = 0;
        showingAccStandbyNote = false;
        wakeWorker();
    }

    public void onSupervisorPing() {
        wakeWorker();
    }

    public void requestSettingsReload() {
        if (syncGuard.hasPendingOrInFlightSave()) {
            return;
        }
        reloadSettings = true;
        wakeWorker();
    }

    public void onExternalStateChanged() {
        if (syncGuard.isSettlingLocalSave(SystemClock.elapsedRealtime())) {
            return;
        }
        reloadSettings = true;
        wakeWorker();
    }

    public void triggerClimateNow() {
        forceClimateRun = true;
        wakeWorker();
    }

    private boolean isDisplayOn() {
        try {
            PowerManager pm = (PowerManager) appContext.getSystemService(Context.POWER_SERVICE);
            return pm == null || pm.isScreenOn();
        } catch (Throwable ignored) {
            return true;
        }
    }

    private boolean isScreenInteractive(OccupantSignalProbe.CabinState cabin) {
        if (uiForeground) {
            return true;
        }
        if (cabin != null) {
            if (cabin.avAwake == 1) {
                return isDisplayOn();
            }
            if (cabin.avAwake == 0) {
                return false;
            }
        }
        return mobisAwake && isDisplayOn();
    }

    private OccupantSignalProbe.CabinState readMergedTelemetry(VehicleConnection api) throws IOException {
        Map<String, String> raw = api.readings(READ_KEYS);
        OccupantSignalProbe.CabinState cabin = api.cabin(occupancyClient);
        if (cabin == null) {
            cabin = OccupantSignalProbe.CabinState.UNAVAILABLE;
        }
        updateSeatCapabilities(cabin.seatCaps);
        updateTempUnit(cabin.tempUnit, raw);
        Map<String, String> merged = ComfortPolicy.mergeCabinFallback(raw, cabin);
        lastReadings = merged;
        lastCabinState = cabin;
        lastPassengerPresence = cabin.passenger;
        boolean active = ComfortPolicy.isActiveClimateSession(merged, isScreenInteractive(cabin), cabin.ignOn)
                || (driveTracker.isCompleted() && cabin.ignOn == 1);
        for (String device : adjustmentTracker.observe(merged, active, cabin.ignOn)) {
            DiagnosticLog.i(TAG, "[hmgapi-comfort] observed climate adjustment; holding " + device);
        }
        return cabin;
    }

    private void wakeWorker() {
        synchronized (wakeLock) {
            wakeSignaled = true;
            wakeLock.notifyAll();
        }
    }

    private void waitQuietly(long ms) {
        if (ms <= 0L) return;
        synchronized (wakeLock) {
            if (!wakeSignaled && running) {
                try {
                    wakeLock.wait(ms);
                } catch (InterruptedException ignored) {
                }
            }
            wakeSignaled = false;
        }
    }

    private boolean refreshFromPublicStateFile() {
        long mtime = STATE_FILE.isFile() ? STATE_FILE.lastModified() : 0L;
        if (mtime <= 0L) return false;
        if (!syncGuard.hasPublicStateMtimeChanged(mtime)) {
            return lastPublicStateDisabled;
        }
        long seqBefore = syncGuard.getConfigSeq();
        String raw = ComfortPolicy.readSmallTextFile(STATE_FILE.getAbsolutePath());
        if (raw.isEmpty()) return false;
        syncGuard.recordPublicStateMtime(mtime);
        lastPublicStateDisabled = ComfortPolicy.isModDisabledInPublicState(raw, MOD_ID);
        if (lastPublicStateDisabled) {
            return true;
        }
        if (!syncGuard.canApplyPublicStateSettings(SystemClock.elapsedRealtime(), seqBefore)) {
            return false;
        }
        try {
            JSONObject root = new JSONObject(raw);
            JSONObject mods = root.optJSONObject("mods");
            JSONObject mod = mods == null ? null : mods.optJSONObject(MOD_ID);
            JSONObject s = mod == null ? null : mod.optJSONObject("settings");
            if (s != null) {
                ComfortConfig parsed = parseConfig(s);
                synchronized (syncGuard) {
                    if (syncGuard.canApplyPublicStateSettings(SystemClock.elapsedRealtime(), seqBefore)) {
                        config = parsed;
                        DiagnosticLog.setLocalConsent(parsed.diagnosticsEnabled);
                        syncGuard.onExternalSettingsApplied();
                        reloadSettings = false;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private void loop() {
        DiagnosticLog.i(TAG, "[hmgapi-comfort] background coordinator started");
        while (running) {
            try {
                // Dormant standby: zero @hmgapi IPC and zero OEM Binder queries while screen is off / silent wake
                boolean darkStandby = !uiForeground
                        && !forceClimateRun
                        && !"1".equals(lastReadings.get("hv.ready"))
                        && !mobisAwake && !isDisplayOn()
                        && !(driveTracker.isCompleted() && lastCabinState.ignOn == 1);
                if (darkStandby) {
                    waitQuietly(15_000L);
                    continue;
                }

                // Honor the cold-boot AA/CarPlay connection runway unless the Comfort UI is open
                if (!uiForeground
                        && !forceClimateRun
                        && SystemClock.elapsedRealtime() < COLD_BOOT_UPTIME_GUARD_MS
                        && !ComfortPolicy.isProjectionTcpConnected()) {
                    waitQuietly(2000L);
                    continue;
                }

                VehicleConnection api = new VehicleConnection(5000);
                if (api.standalone != standaloneMode) {
                    connected = false;
                    notifyListeners();
                    waitQuietly(5000L);
                    continue;
                }
                long now = SystemClock.elapsedRealtime();
                long sleepGap = now - SystemClock.uptimeMillis();
                long wakeSeq = CabinDaemon.readWakeSeq();
                if ((lastEngineSleepGap != Long.MIN_VALUE && sleepGap - lastEngineSleepGap >= 3000L)
                        || (lastEngineWakeSeq != Long.MIN_VALUE && wakeSeq > lastEngineWakeSeq)) {
                    mobisAwake = isDisplayOn();
                    try { api.wake(occupancyClient); }
                    catch (IOException ignored) { connected = false; }
                    boardingTracker.reset();
                    tempTimeoutRetries = 0;
                    showingAccStandbyNote = false;
                }
                lastEngineSleepGap = sleepGap;
                lastEngineWakeSeq = wakeSeq;

                driveTracker.onSuspendCheck(sleepGap);
                driveTracker.onWakeSeqCheck(wakeSeq);

                if (!standaloneMode && refreshFromPublicStateFile()) {
                    connected = false;
                    notifyListeners();
                    waitQuietly(5000L);
                    continue;
                }

                if (seatCaps.frontVent == -1 || seatCaps.rearLeftHeat == -1 || seatCaps.rearRightHeat == -1
                        || tempUnit == OccupantSignalProbe.TEMP_UNIT_UNKNOWN) {
                    try {
                        OccupantSignalProbe.CabinState earlyCabin = api.cabin(occupancyClient);
                        if (earlyCabin != null) {
                            updateSeatCapabilities(earlyCabin.seatCaps);
                            updateTempUnit(earlyCabin.tempUnit, null);
                        }
                    } catch (IOException ignored) {
                        if (standaloneMode) connected = false;
                    }
                }

                if (!connected) {
                    int code;
                    try {
                        code = api.readiness();
                    } catch (IOException e) {
                        connected = false;
                        notifyListeners();
                        waitQuietly(1500L);
                        continue;
                    }
                    if (code == 13) {
                        connected = false;
                        notifyListeners();
                        waitQuietly(5000L);
                        continue;
                    }
                    if (code != 0) {
                        waitQuietly(800L);
                        continue;
                    }
                    connected = true;
                    if (standaloneMode) reloadSettings = true;
                    DiagnosticLog.i(TAG, "[hmgapi-comfort] backend connected: " + (standaloneMode ? "Nemesis" : "HMG-API"));
                }

                if (reloadSettings) {
                    if (syncGuard.hasPendingOrInFlightSave()) {
                        reloadSettings = false;
                    } else {
                        long seqBefore = syncGuard.getConfigSeq();
                        try {
                            ComfortConfig parsed = parseConfig(api.settings());
                            synchronized (syncGuard) {
                                if (syncGuard.canApplyDirectSettings(seqBefore)) {
                                    config = parsed;
                                    DiagnosticLog.setLocalConsent(parsed.diagnosticsEnabled);
                                    syncGuard.onExternalSettingsApplied();
                                }
                                reloadSettings = false;
                            }
                        } catch (IOException e) {
                            DiagnosticLog.w(TAG, "[hmgapi-comfort] settings read retry later: " + e.getClass().getSimpleName());
                            if (standaloneMode) {
                                connected = false;
                                notifyListeners();
                                waitQuietly(1500L);
                                continue;
                            }
                        }
                    }
                }

                OccupantSignalProbe.CabinState cabin;
                try {
                    cabin = readMergedTelemetry(api);
                } catch (IOException e) {
                    connected = false;
                    throw e;
                }
                Map<String, String> v = lastReadings;

                if (cabin.mobisSleeping == 1) {
                    mobisAwake = false;
                    if (!"1".equals(v.get("hv.ready")) && cabin.ignOn == 0) {
                        // Display sleep alone is not an ignition cycle on a gasoline vehicle.
                        driveTracker.onPowerOff();
                        boardingTracker.reset();
                        tempTimeoutRetries = 0;
                        showingAccStandbyNote = false;
                    }
                    lastEngineMobisSleeping = 1;
                } else if (cabin.mobisSleeping == 0) {
                    mobisAwake = true;
                    if (lastEngineMobisSleeping == 1) {
                        if (!"1".equals(v.get("hv.ready")) && cabin.ignOn == 0) {
                            driveTracker.onPowerOff();
                            boardingTracker.reset();
                            tempTimeoutRetries = 0;
                            showingAccStandbyNote = false;
                        }
                    }
                    lastEngineMobisSleeping = 0;
                }

                OccupantSignalProbe.PassengerPresence presence = cabin.passenger;

                // Cold/Warm auto-climate on EV Ready or plugged-in/Utility cabin session (or manual test button)
                boolean manualClimate = forceClimateRun;
                forceClimateRun = false;
                boolean interactive = isScreenInteractive(cabin);
                boolean startSession = driveTracker.shouldTrigger(v, interactive, cabin.ignOn);
                if (!driveTracker.isCompleted()) {
                    temperatureWatchdog.reset();
                    initialRecovery.reset();
                    if (!startSession) boardingTracker.reset();
                }

                if (manualClimate || (config.climateEnabled && startSession)) {
                    initialRecovery.reset();
                    showingAccStandbyNote = false;
                    runClimateSequence(api, manualClimate);
                } else if (boardingTracker.shouldTriggerLateBoarding(
                        config, v, interactive, cabin.ignOn, presence)) {
                    runPassengerBoardingSequence(api, v, presence);
                } else if (driveTracker.isCompleted()) {
                    boolean active = ComfortPolicy.isContinuingClimateSession(v, interactive, cabin.ignOn, true);
                    long recoveryToken = initialRecovery.token();
                    List<ComfortPolicy.Action> due = initialRecovery.take(SystemClock.elapsedRealtime(),
                            config, isMetricUnits(), active);
                    if (!due.isEmpty()) {
                        runInitialRecovery(api, due, recoveryToken, v, cabin);
                    } else if (!initialRecovery.isPending()) {
                        runTemperatureWatchdog(api, v, cabin, interactive);
                    }
                } else if (config.climateEnabled
                        && !driveTracker.isCompleted()
                        && ComfortPolicy.isPluggedInAccStandby(v, interactive, cabin.ignOn)) {
                    String ambDisp = ComfortPolicy.formatAmbientDisplay(v, isMetricUnits());
                    String ambTag = ambDisp.isEmpty() ? "" : (" (" + ambDisp + ")");
                    String nextMsg = "Charging (ACC)" + ambTag
                            + " — press Start (no brake) for Ignition ON & heaters";
                    if (!showingAccStandbyNote || !lastClimateStatus.endsWith(nextMsg)) {
                        lastClimateStatus = stamp(nextMsg);
                        showingAccStandbyNote = true;
                    }
                } else if (showingAccStandbyNote && !driveTracker.isCompleted()) {
                    showingAccStandbyNote = false;
                    lastClimateStatus = "Waiting for vehicle start";
                }

                notifyListeners();
                long pollSleepMs = (uiForeground || showingAccStandbyNote)
                        ? 1200L : (driveTracker.isCompleted() ? 3500L : 2500L);
                waitQuietly(pollSleepMs);
            } catch (Throwable t) {
                if (standaloneMode) connected = false;
                DiagnosticLog.w(TAG, "[hmgapi-comfort] loop error: " + t.getClass().getSimpleName());
                notifyListeners();
                waitQuietly(1500L);
            }
        }
        DiagnosticLog.i(TAG, "[hmgapi-comfort] background coordinator stopped");
    }

    private void runClimateSequence(VehicleConnection api, boolean manual) throws IOException {
        final long sessionToken = driveTracker.generation();
        if (!manual) {
            sleepQuietly(1500);   // let BCM/USM/VR settle after EV Ready / cabin power transition
        }
        // Wait up to 60 s for valid post-wake outside temperature (°C or °F) and BCM seat climate readiness
        // (bounded to 5 s when manually tapped in ACC standby so the UI responds promptly)
        Map<String, String> v = null;
        OccupantSignalProbe.CabinState cabin = lastCabinState;
        boolean hasTemp = false;
        long tempValidSince = 0L;
        int powerLostTicks = 0;
        boolean initialAccManual = manual
                && cabin.ignOn == 0
                && !"1".equals(lastReadings.get("hv.ready"))
                && !ComfortPolicy.isBcmSeatClimateReady(lastReadings);
        long deadline = SystemClock.elapsedRealtime() + (initialAccManual ? 5000L : 60000L);
        while (running && driveTracker.isCurrent(sessionToken) && SystemClock.elapsedRealtime() < deadline) {
            try {
                cabin = readMergedTelemetry(api);
                v = lastReadings;
            } catch (IOException e) {
                DiagnosticLog.w(TAG, "[hmgapi-comfort] vehicle read retry during climate wait: " + e.getClass().getSimpleName());
                sleepQuietly(1200);
                continue;
            }
            if (!manual) {
                if (!"1".equals(v.get("hv.ready"))
                        && (cabin.ignOn == 0 || ("0".equals(v.get("hv.ready"))
                                && !ComfortPolicy.isBcmSeatClimateReady(v) && cabin.ignOn != 1))) {
                    powerLostTicks++;
                    if (powerLostTicks >= 2) {
                        lastClimateStatus = stamp("Aborted (vehicle turned off)");
                        return;
                    }
                } else {
                    powerLostTicks = 0;
                }
            }
            hasTemp = !Float.isNaN(ComfortPolicy.readAmbientF(v));
            boolean inAccStandby = !"1".equals(v.get("hv.ready"))
                    && !ComfortPolicy.isBcmSeatClimateReady(v)
                    && cabin.ignOn == 0;
            if (manual && inAccStandby && (hasTemp || cabin.datcSentinel)) {
                String ambDisp = ComfortPolicy.formatAmbientDisplay(v, isMetricUnits());
                String ambTag = ambDisp.isEmpty() ? "" : (" (" + ambDisp + ")");
                lastClimateStatus = stamp("Ignition in ACC" + ambTag
                        + " — press Start (no brake) for Ignition ON & heaters");
                return;
            }
            if (hasTemp) {
                if (tempValidSince == 0L) {
                    tempValidSince = SystemClock.elapsedRealtime();
                }
                if (manual
                        || ComfortPolicy.isBcmSeatClimateReady(v)
                        || SystemClock.elapsedRealtime() - tempValidSince >= 10000L) {
                    break;
                }
                lastClimateStatus = stamp("Waiting for seat climate controller...");
                notifyListeners();
                sleepQuietly(1000);
                continue;
            }
            lastClimateStatus = stamp("Waiting for valid outside temperature...");
            notifyListeners();
            sleepQuietly(1500);
        }

        if (!running || !driveTracker.isCurrent(sessionToken)) return;

        if (manual
                && v != null
                && !"1".equals(v.get("hv.ready"))
                && !ComfortPolicy.isBcmSeatClimateReady(v)
                && cabin.ignOn == 0) {
            String ambDisp = ComfortPolicy.formatAmbientDisplay(v, isMetricUnits());
            String ambTag = ambDisp.isEmpty() ? "" : (" (" + ambDisp + ")");
            lastClimateStatus = stamp("Ignition in ACC" + ambTag
                    + " — press Start (no brake) for Ignition ON & heaters");
            return;
        }

        if (!hasTemp || v == null) {
            if (manual) {
                lastClimateStatus = stamp("Outside temperature unavailable (check Ignition ON)");
                return;
            }
            if (tempTimeoutRetries < 2) {
                tempTimeoutRetries++;
                lastClimateStatus = stamp("Outside temperature delayed (retry " + tempTimeoutRetries + "/2)...");
                DiagnosticLog.w(TAG, "[hmgapi-comfort] outside temperature unavailable after 60 s; will retry ("
                        + tempTimeoutRetries + "/2)");
                return;
            }
            if (!driveTracker.markCompleted(sessionToken)) return;
            lastClimateStatus = stamp("Skipped (outside temperature unavailable)");
            DiagnosticLog.w(TAG, "[hmgapi-comfort] outside temperature unavailable; skipping climate for this session");
            return;
        }

        OccupantSignalProbe.PassengerPresence presence = cabin.passenger;
        if (!manual
                && config.passengerAutoDetect
                && !ComfortConfig.POLICY_OFF.equals(config.passengerPolicy)
                && !presence.available) {
            for (int i = 0; i < 5 && running && !presence.available; i++) {
                sleepQuietly(500);
                OccupantSignalProbe.CabinState refreshed = api.cabin(occupancyClient);
                if (refreshed != null) {
                    cabin = refreshed;
                    updateSeatCapabilities(cabin.seatCaps);
                    updateTempUnit(cabin.tempUnit, null);
                    presence = cabin.passenger;
                }
            }
        }
        if (!running || !driveTracker.isCurrent(sessionToken)) return;
        lastCabinState = cabin;
        lastPassengerPresence = presence;

        tempTimeoutRetries = 0;
        ComfortConfig evaluatedConfig = config;
        boolean evaluatedMetric = isMetricUnits();
        ComfortPolicy.Plan plan = ComfortPolicy.evaluateClimate(
                evaluatedConfig, v, presence, seatCaps, evaluatedMetric);
        temperatureWatchdog.seed(SystemClock.elapsedRealtime(), evaluatedConfig, evaluatedMetric, v);
        if (plan.actions.isEmpty()) {
            if (!driveTracker.markCompleted(sessionToken)) return;
            boardingTracker.onSessionClimateEvaluated(config, presence,
                    ComfortPolicy.isSeatAlreadyActive(v, "passenger"));
            lastClimateStatus = stamp(plan.summary);
            DiagnosticLog.i(TAG, "[hmgapi-comfort] " + plan.summary);
            return;
        }

        boolean passengerAlreadyActive = ComfortPolicy.isSeatAlreadyActive(v, "passenger");
        boolean appliedAll;
        if (manual) {
            appliedAll = executeActionsWithRetry(api, plan.actions, true, -1L, sessionToken);
        } else {
            long token = initialRecovery.begin(SystemClock.elapsedRealtime(), evaluatedConfig, evaluatedMetric);
            appliedAll = executeActionsWithRetry(api, plan.actions, false, token, sessionToken);
            if (!initialRecovery.current(token)) return; // power-off cancelled this batch
        }
        if (!driveTracker.markCompleted(sessionToken)) return;
        boardingTracker.onSessionClimateEvaluated(config, presence, passengerAlreadyActive);
        lastClimateStatus = stamp(plan.summary + (appliedAll ? "" : " (partial)"));
        DiagnosticLog.i(TAG, "[hmgapi-comfort] " + lastClimateStatus);
        if (config.toastOnApply) {
            api.toast(appContext, "Comfort: " + plan.summary);
        }
    }

    private void runPassengerBoardingSequence(
            VehicleConnection api,
            Map<String, String> v,
            OccupantSignalProbe.PassengerPresence presence) throws IOException {
        if (Float.isNaN(ComfortPolicy.readAmbientF(v))) {
            return;
        }
        ComfortPolicy.Plan plan = ComfortPolicy.evaluatePassengerBoarding(
                config, v, presence, seatCaps, isMetricUnits());
        boardingTracker.markBoardingHandled();
        if (plan.actions.isEmpty()) {
            DiagnosticLog.i(TAG, "[hmgapi-comfort] " + plan.summary);
            return;
        }
        boolean appliedAll = executeActionsWithRetry(api, plan.actions, false);
        lastClimateStatus = stamp(plan.summary + (appliedAll ? "" : " (partial)"));
        DiagnosticLog.i(TAG, "[hmgapi-comfort] " + lastClimateStatus);
        if (config.toastOnApply) {
            api.toast(appContext, "Comfort: " + plan.summary);
        }
    }

    private void runInitialRecovery(VehicleConnection api, List<ComfortPolicy.Action> due, long token,
            Map<String, String> readings, OccupantSignalProbe.CabinState cabin) throws IOException {
        if (!initialRecovery.current(token)) return;
        // Do not resurrect a stale initial target after the temperature band or occupancy changed.
        // Recheck against the current policy, allowing the existing rear two-step fallback.
        if (Float.isNaN(isMetricUnits() ? ComfortPolicy.readAmbientC(readings)
                : ComfortPolicy.readAmbientF(readings))) {
            initialRecovery.update(token, due);
            return;
        }
        ComfortPolicy.Plan current = ComfortPolicy.evaluateClimate(
                config, readings, cabin.passenger, seatCaps, isMetricUnits());
        List<ComfortPolicy.Action> stillEligible = new ArrayList<ComfortPolicy.Action>();
        for (ComfortPolicy.Action action : due) {
            for (ComfortPolicy.Action target : current.actions) {
                if (action.command.equals(target.command) && action.target.equals(target.target)
                        && (action.level.equals(target.level)
                        || (action.target.startsWith("rear_") && "low".equals(action.level)
                                && "medium".equals(target.level)))) {
                    stillEligible.add(action);
                    break;
                }
            }
        }
        if (stillEligible.isEmpty()) return;
        boolean applied = executeActionsWithRetry(api, stillEligible, false, token);
        DiagnosticLog.i(TAG, "[hmgapi-comfort] initial recovery " + (applied ? "resolved" : "partial"));
    }

    private void runTemperatureWatchdog(VehicleConnection api, Map<String, String> readings,
            OccupantSignalProbe.CabinState cabin, boolean interactive) throws IOException {
        ComfortConfig cfg = config;
        boolean metric = isMetricUnits();
        ComfortPolicy.TemperatureWatchdog.Check check = temperatureWatchdog.check(
                SystemClock.elapsedRealtime(), cfg, metric, readings,
                ComfortPolicy.isContinuingClimateSession(readings, interactive, cabin.ignOn,
                        driveTracker.isCompleted()));
        if (check == null) return;
        if (!check.evaluate) {
            lastClimateStatus = stamp("Watchdog: Temperature unchanged");
            DiagnosticLog.i(TAG, "[hmgapi-comfort] watchdog skipped (temperature unchanged)");
            return;
        }
        ComfortPolicy.Plan plan = ComfortPolicy.evaluateWatchdog(
                cfg, readings, cabin.passenger, seatCaps, metric, check.previousTemp);
        List<ComfortPolicy.Action> eligible = plan.actions;
        if (eligible.isEmpty()) {
            String result = "No climate adjustment needed";
            temperatureWatchdog.complete(check, result);
            lastClimateStatus = stamp("Watchdog: " + result);
            DiagnosticLog.i(TAG, "[hmgapi-comfort] watchdog skipped (" + result + ")");
            return;
        }
        if (!config.sameOperationalSettings(cfg) || !config.watchdogEnabled || !running) {
            temperatureWatchdog.complete(check, "Cancelled (settings or worker changed)");
            return;
        }
        long token = driveTracker.generation();
        boolean applied;
        CommandRoundReport report = new CommandRoundReport();
        try {
            applied = executeActionsWithRetry(api, eligible, false, -1L, token, true, report);
        } catch (IOException ex) {
            temperatureWatchdog.complete(check, "Command check interrupted");
            throw ex;
        }
        if (!driveTracker.isCurrent(token)) return;
        String reason = report.detail();
        String result = applied ? "Command round resolved" : "Command round incomplete"
                + (reason.isEmpty() ? "" : ": " + reason);
        temperatureWatchdog.complete(check, result);
        lastClimateStatus = stamp("Watchdog: " + result);
        DiagnosticLog.i(TAG, "[hmgapi-comfort] " + lastClimateStatus);
    }

    private boolean executeActionsWithRetry(VehicleConnection api, List<ComfortPolicy.Action> actions,
            boolean explicitManualCheck) throws IOException {
        return executeActionsWithRetry(api, actions, explicitManualCheck, -1L, driveTracker.generation());
    }

    private boolean executeActionsWithRetry(VehicleConnection api, List<ComfortPolicy.Action> actions,
            boolean explicitManualCheck, long recoveryToken) throws IOException {
        return executeActionsWithRetry(api, actions, explicitManualCheck, recoveryToken, driveTracker.generation());
    }

    private boolean executeActionsWithRetry(VehicleConnection api, List<ComfortPolicy.Action> actions,
            boolean explicitManualCheck, long recoveryToken, long sessionToken) throws IOException {
        return executeActionsWithRetry(api,actions,explicitManualCheck,recoveryToken,sessionToken,false,null);
    }

    /** Compact, bounded on-screen failure reason for a watchdog round; no raw exception text. */
    private static final class CommandRoundReport {
        private final Map<String,String> unresolved = new LinkedHashMap<String,String>();
        private String general = "";
        private String key(ComfortPolicy.Action act) { return act.command + ":" + act.target; }
        void update(ComfortPolicy.Action act, String reason) {
            if (act == null) general = reason;
            else {
                String target = "wheel_heat".equals(act.command) ? "wheel " + act.target :
                        act.target + " " + ("seat_vent".equals(act.command) ? "vent " : "heat ") + act.level;
                unresolved.put(key(act), target + ": " + reason);
            }
        }
        void resolved(ComfortPolicy.Action act) { unresolved.remove(key(act)); }
        String detail() { return unresolved.isEmpty() ? general : unresolved.values().iterator().next(); }
    }

    private static String refusalSummary(String message) {
        if (message.contains("cabin unavailable")) return "cabin unavailable";
        if (message.contains("seat service unavailable")) return "seat service unavailable";
        if (message.contains("wheel service unavailable")) return "wheel service unavailable";
        if (message.contains("equipment unavailable")) return "equipment unavailable";
        if (message.contains("waiting for the owner")) return "owner approval pending";
        return "command refused";
    }

    private boolean executeActionsWithRetry(VehicleConnection api,List<ComfortPolicy.Action> actions,
            boolean explicitManualCheck,long recoveryToken,long sessionToken,boolean watchdogRound,
            CommandRoundReport report) throws IOException {
        boolean singleRound = recoveryToken >= 0L;
        List<ComfortPolicy.Action> pending = new ArrayList<ComfortPolicy.Action>(actions);
        boolean hadPermanentRefusal = false;
        int ownerWaits = 0;
        ComfortConfig plannedConfig = config;
        for (int attempt = 0; attempt < (singleRound ? 1 : 6) && !pending.isEmpty() && running; ) {
            if (!driveTracker.isCurrent(sessionToken)
                    || (singleRound && !initialRecovery.current(recoveryToken))) return false;
            // Re-read before each round, not only after sending. Never resend against a stale
            // previous round when telemetry failed or another controller has changed the mode.
            OccupantSignalProbe.CabinState preflight;
            try {
                preflight = readMergedTelemetry(api);
            } catch (IOException e) {
                if (report != null) report.update(null, "vehicle read unavailable");
                DiagnosticLog.w(TAG, "[hmgapi-comfort] command preflight read failed: " + e.getClass().getSimpleName());
                attempt++;
                sleepQuietly(2000);
                continue;
            }
            if (!running || !config.sameOperationalSettings(plannedConfig) || !driveTracker.isCurrent(sessionToken)
                    || (singleRound && !initialRecovery.current(recoveryToken))
                    || !ComfortPolicy.isContinuingClimateSession(
                    lastReadings, isScreenInteractive(preflight), preflight.ignOn, driveTracker.isCompleted())) {
                if (report != null) report.update(null, "session or settings changed");
                DiagnosticLog.i(TAG, "[hmgapi-comfort] command round cancelled (session or config changed)");
                return false;
            }
            boolean waitingOwner = false;
            List<ComfortPolicy.Action> candidates = new ArrayList<ComfortPolicy.Action>();
            for (ComfortPolicy.Action act : pending) {
                if (!running || !config.sameOperationalSettings(plannedConfig) || !driveTracker.isCurrent(sessionToken)
                        || (singleRound && !initialRecovery.current(recoveryToken))) return false;
                if (!watchdogRound && !explicitManualCheck && adjustmentTracker.isHeld(act)) {
                    DiagnosticLog.i(TAG, "[hmgapi-comfort] preserving observed adjustment: " + act);
                    continue;
                }
                ComfortPolicy.CommandDisposition disposition = watchdogRound
                        ? ComfortPolicy.watchdogDisposition(act,lastReadings,config,preflight.passenger,seatCaps,isMetricUnits())
                        : ComfortPolicy.commandDisposition(act,lastReadings,config,preflight.passenger,seatCaps);
                if (disposition == ComfortPolicy.CommandDisposition.SATISFIED) {
                    if (report != null) report.resolved(act);
                    continue;
                }
                if (disposition == ComfortPolicy.CommandDisposition.PRESERVE) {
                    if (report != null) report.resolved(act);
                    DiagnosticLog.i(TAG, "[hmgapi-comfort] preserving current state: " + act);
                    continue;
                }
                if (disposition == ComfortPolicy.CommandDisposition.DEFER) {
                    if (report != null) report.update(act, "state unavailable");
                    candidates.add(act);
                    continue;
                }
                ComfortPolicy.Action actual = act;
                try {
                    api.command(act.command, act.args());
                    if (report != null) report.update(act, "not confirmed");
                    candidates.add(actual);
                } catch (VehicleConnection.Refusal e) {
                    String msg = e.getMessage() == null ? "" : e.getMessage();
                    if (report != null) report.update(act, refusalSummary(msg));
                    if (msg.contains("two levels") && "medium".equals(act.level)) {
                        actual = new ComfortPolicy.Action(
                                act.command, act.target, ComfortPolicy.fallbackTwoStep(act.level));
                        try {
                            if (!running || !driveTracker.isCurrent(sessionToken)
                                    || !config.sameOperationalSettings(plannedConfig)) return false;
                            api.command(actual.command, actual.args());
                            if (report != null) report.update(actual, "not confirmed");
                            candidates.add(actual);
                        } catch (VehicleConnection.Refusal e2) {
                            String msg2 = e2.getMessage() == null ? "" : e2.getMessage();
                            if (report != null) report.update(actual, refusalSummary(msg2));
                            if (ComfortPolicy.isPermanentCommandRefusal(msg2)) {
                                hadPermanentRefusal = true;
                            } else {
                                candidates.add(actual);
                            }
                            DiagnosticLog.w(TAG, "[hmgapi-comfort] two-step fallback (" + actual + "): " + "Vehicle command refusal");
                        } catch (IOException e2) {
                            candidates.add(actual);
                            if (report != null) report.update(actual, "command I/O error");
                            DiagnosticLog.w(TAG, "[hmgapi-comfort] two-step fallback I/O (" + actual + "): " + e2.getClass().getSimpleName());
                        }
                    } else if (msg.contains("waiting for the owner")) {
                        waitingOwner = true;
                        candidates.add(actual);
                    } else if (ComfortPolicy.isPermanentCommandRefusal(msg)) {
                        hadPermanentRefusal = true;
                        DiagnosticLog.w(TAG, "[hmgapi-comfort] permanent command refusal (" + act + "): " + "Vehicle command refusal");
                    } else {
                        candidates.add(actual);
                        DiagnosticLog.w(TAG, "[hmgapi-comfort] transient command failure (" + act + ", attempt "
                                + (attempt + 1) + "): " + "Vehicle command refusal");
                    }
                } catch (IOException e) {
                    candidates.add(actual);
                    if (report != null) report.update(act, "command I/O error");
                    DiagnosticLog.w(TAG, "[hmgapi-comfort] command I/O error (" + act + ", attempt "
                            + (attempt + 1) + "): " + e.getClass().getSimpleName());
                }
                sleepQuietly(250);
            }

            if (candidates.isEmpty()) {
                if (singleRound) initialRecovery.update(recoveryToken, candidates);
                return !hadPermanentRefusal;
            }

            if (waitingOwner && ownerWaits < 6 && !singleRound) {
                ownerWaits++;
                lastClimateStatus = stamp("Waiting for owner command approval on screen...");
                notifyListeners();
                sleepQuietly(5000);
            } else {
                attempt++;
                sleepQuietly(2000);   // > Hub's 1000 ms cache window so fresh BCM/VR telemetry is verified
            }

            try {
                readMergedTelemetry(api);
                Map<String, String> check = lastReadings;
                List<ComfortPolicy.Action> retry = new ArrayList<ComfortPolicy.Action>();
                for (ComfortPolicy.Action act : candidates) {
                    if (!watchdogRound && !explicitManualCheck && adjustmentTracker.isHeld(act)) continue;
                    ComfortPolicy.CommandDisposition disposition = watchdogRound
                            ? ComfortPolicy.watchdogDisposition(act,check,config,lastPassengerPresence,seatCaps,isMetricUnits())
                            : ComfortPolicy.commandDisposition(act,check,config,lastPassengerPresence,seatCaps);
                    if (disposition == ComfortPolicy.CommandDisposition.SEND
                            || disposition == ComfortPolicy.CommandDisposition.DEFER) {
                        retry.add(act);
                    } else {
                        if (report != null) report.resolved(act);
                        if (disposition == ComfortPolicy.CommandDisposition.PRESERVE)
                            DiagnosticLog.i(TAG, "[hmgapi-comfort] verification preserving current state: " + act);
                    }
                }
                pending = retry;
            } catch (IOException e) {
                if (report != null) report.update(null, "confirmation read unavailable");
                DiagnosticLog.w(TAG, "[hmgapi-comfort] verification read failed: " + e.getClass().getSimpleName());
                pending = candidates;
            }
        }
        if (singleRound && running && config.sameOperationalSettings(plannedConfig) && driveTracker.isCurrent(sessionToken))
            initialRecovery.update(recoveryToken, pending);
        return pending.isEmpty() && !hadPermanentRefusal;
    }

    public static ComfortConfig parseConfig(JSONObject j) {
        return ComfortSettingsJson.parseConfig(j);
    }

    public static JSONObject toJson(ComfortConfig c) throws JSONException {
        return ComfortSettingsJson.toJson(c);
    }

    private void notifyListeners() {
        Snapshot s = snapshot();
        List<Listener> copy;
        synchronized (listeners) {
            copy = new ArrayList<Listener>(listeners);
        }
        for (Listener l : copy) {
            try {
                l.onStateUpdated(s);
            } catch (Throwable ignored) {}
        }
    }

    private static String stamp(String msg) {
        String t = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        return "[" + t + "] " + msg;
    }

    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {}
    }
}
