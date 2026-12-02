package dev.lemoyne.comfort;

import android.os.SystemClock;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONObject;

/** Production-only, fail-closed gate. No background polling or disabled-state buffering. */
final class DiagnosticLog {
    private static final String STATE = "/data/hmgapi/public/state.json";
    private static boolean localVeto;
    private static DiagnosticStore store;
    private static boolean daemon;
    private static long lastFailure = -1;
    private static final long REPEAT_MS = 30000;
    private static final Map<String, Long> recent = new LinkedHashMap<String, Long>();
    static synchronized void initApp(File files) {
        if (store == null && files != null && !daemon) store = new DiagnosticStore(files);
    }
    static synchronized void initDaemon() { daemon = true; }
    private static void clearHistory() { recent.clear(); lastFailure = -1; }
    private DiagnosticLog() {}

    // UI disable takes effect in this process before the debounced setting is published.
    static synchronized void setLocalConsent(boolean enabled) { localVeto = !enabled; if (!enabled) clearHistory(); }

    private static boolean consent() {
        if (localVeto) return false;
        try {
            JSONObject root = new JSONObject(ComfortPolicy.readSmallTextFile(STATE));
            JSONObject mods = root.optJSONObject("mods");
            JSONObject mod = mods == null ? null : mods.optJSONObject("hmgapi-comfort");
            if (mod == null || !Boolean.TRUE.equals(mod.opt("enabled"))) return false;
            JSONObject settings = mod.optJSONObject("settings");
            return settings != null &&
                    ComfortConfig.explicitDiagnosticConsent(settings.opt("diagnostics_enabled"));
        } catch (Throwable ignored) { return false; }
    }

    static synchronized byte[] snapshot() throws java.io.IOException {
        return store == null ? new byte[0] : store.snapshot();
    }

    private static void emit(String level, String message) {
        if (!consent()) { clearHistory(); return; }
        if (store == null && !daemon) return;
        String safe = DiagnosticStore.singleLine(message);
        long now = SystemClock.elapsedRealtime();
        String key = level + " " + safe;
        Long last = recent.get(key);
        if (last != null && now - last < REPEAT_MS) return;
        if (recent.size() >= 64 && !recent.containsKey(key)) recent.remove(recent.keySet().iterator().next());
        recent.put(key, now);
        if (daemon) {
            // HMG-API supervises and rotates this service's stdout; no independent daemon file.
            System.out.println(System.currentTimeMillis() + " " + level + " " + safe);
        } else if (lastFailure < 0 || now - lastFailure >= REPEAT_MS) {
            try { store.append(System.currentTimeMillis(), level, safe); lastFailure = -1; }
            catch (Exception ignored) { lastFailure = now; }
        }
    }
    static synchronized void i(String tag, String message) { emit("I", message); }
    static synchronized void w(String tag, String message) { emit("W", message); }
}
