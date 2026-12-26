package dev.lemoyne.comfort;

import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.os.SystemClock;
import org.json.JSONObject;
import java.io.*;
import java.lang.reflect.Method;
import java.util.Map;

/**
 * Nemesis-only IPC. Privileged operations never use the legacy unauthenticated TCP probe.
 * The daemon checks kernel peer credentials against Comfort's installed Android UID;
 * the client checks the peer is UID 1000 (Nemesis service user).
 */
final class StandaloneTransport {
    private static final String NAME = "nyx.comfort.vehicle.v1";
    private static final String PACKAGE = "dev.lemoyne.comfort";
    private static final int MAX = 16384;
    private static final int SYSTEM_UID = 1000;

    private static void write(DataOutputStream out, String s) throws IOException {
        byte[] b = s.getBytes("UTF-8");
        if (b.length > MAX) throw new IOException("Too large");
        out.writeInt(b.length);
        out.write(b);
    }
    private static String read(DataInputStream in) throws IOException {
        int n = in.readInt();
        if (n < 0 || n > MAX) throw new IOException("Bad frame");
        byte[] b = new byte[n];
        in.readFully(b);
        return new String(b, "UTF-8");
    }

    static String request(String... frames) throws IOException {
        if (StandaloneVehicleBridge.isHmgApiInstalled()) throw new IOException("HMG-API owns Comfort");
        LocalSocket s = new LocalSocket();
        try {
            s.connect(new LocalSocketAddress(NAME));
            s.setSoTimeout(3500);
            if (s.getPeerCredentials().getUid() != SYSTEM_UID)
                throw new IOException("Untrusted Comfort service");
            DataOutputStream out = new DataOutputStream(s.getOutputStream());
            for (String f : frames) write(out,f);
            out.flush();
            return read(new DataInputStream(s.getInputStream()));
        } finally { s.close(); }
    }

    static int installedUid() {
        try {
            Class<?> globals = Class.forName("android.app.AppGlobals");
            Object pm = globals.getMethod("getPackageManager").invoke(null);
            Class<?> pmInterface = Class.forName("android.content.pm.IPackageManager");
            Method getUid = pmInterface.getMethod("getPackageUid", String.class, int.class);
            Object uid = getUid.invoke(pm, PACKAGE, 0);
            return uid instanceof Number ? ((Number)uid).intValue() : -1;
        } catch (Throwable ignored) { return -1; }
    }

    static final class Server {
        private final LocalServerSocket listener;
        private final OccupantSignalProbe probe;
        private final StandaloneVehicleBridge bridge;
        private volatile long lastClient = 0L;
        private volatile boolean healthy = true;

        Server(OccupantSignalProbe probe, StandaloneVehicleBridge bridge) throws IOException {
            this.probe = probe;
            this.bridge = bridge;
            listener = new LocalServerSocket(NAME);
        }

        boolean healthy() { return healthy; }

        long msSinceLastClient() { return lastClient == 0L ? Long.MAX_VALUE : SystemClock.elapsedRealtime()-lastClient; }

        void start() {
            Thread t = new Thread("ComfortNemesisServer") {
                public void run() {
                    while (StandaloneVehicleBridge.standaloneEnabled()) {
                        LocalSocket s;
                        try { s = listener.accept(); }
                        catch (IOException failure) { break; }
                        try {
                            s.setSoTimeout(1500);
                            int uid = installedUid();
                            if (uid >= 10000 && s.getPeerCredentials().getUid() == uid
                                    && StandaloneVehicleBridge.standaloneEnabled()) {
                                lastClient = SystemClock.elapsedRealtime();
                                handle(s);
                            }
                        } catch (Throwable ignored) {
                        } finally {
                            if (s != null) try { s.close(); } catch (IOException ignored) {}
                        }
                    }
                    healthy = false;
                    try { listener.close(); } catch (IOException ignored) {}
                }
            };
            t.setDaemon(true);
            t.start();
        }

        private void handle(LocalSocket s) throws Exception {
            DataInputStream in = new DataInputStream(s.getInputStream());
            DataOutputStream out = new DataOutputStream(s.getOutputStream());
            String op = read(in);
            String response;
            if ("PING".equals(op)) response = "NEMESIS";
            else if ("CABIN".equals(op)) response = probe.readCabinState().encode();
            else if ("READ".equals(op)) response = StandaloneVehicleBridge.encodeVehicleMap(bridge.readVehicleMap(probe.readCabinState()));
            else if ("WAKE".equals(op)) {
                probe.onWake();
                bridge.onWake();
                response = "OK";
            } else if ("SETTINGS".equals(op)) response = bridge.loadSettingsJson();
            else if ("SAVE".equals(op)) {
                JSONObject json = new JSONObject(read(in));
                // Authoritative shared schema; reject malformed JSON instead of enabling defaults.
                response = bridge.saveSettingsJson(json.toString()) ? "OK" : "ERR:save failed";
            } else if ("COMMAND".equals(op)) {
                String command = read(in), a0 = read(in), a1 = read(in);
                // Never act during a silent parked wake or when the active runtime changed.
                OccupantSignalProbe.CabinState cabin = probe.readCabinState();
                Map<String,String> readings = bridge.readVehicleMap(cabin);
                boolean interactive = cabin.mobisSleeping == 0 && cabin.avAwake != 0;
                boolean active = ComfortPolicy.isContinuingClimateSession(readings,interactive,cabin.ignOn,true);
                if (!StandaloneVehicleBridge.standaloneEnabled() || !active
                        || ComfortPolicy.isSilentParkedStandby(probe.readPowerStatusFast(),cabin.mobisSleeping,cabin.ignOn)) {
                    response = "ERR:vehicle cabin unavailable";
                } else {
                    response = bridge.executeCommand(command,a0,a1);
                }
            } else response = "ERR:refused: unknown command";
            write(out,response);
            out.flush();
        }
    }
}
