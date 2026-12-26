package dev.lemoyne.comfort;

import android.os.SystemClock;
import android.util.Log;
import org.json.JSONObject;

/** Comfort's sole production diagnostic sink. HMG-API owns retention, viewing and report export. */
final class DiagnosticLog {
    private static final String STATE = "/data/hmgapi/public/state.json";
    private static final String TAG = "HMG-API";
    private static final DiagnosticFilter filter = new DiagnosticFilter();
    private static boolean localVeto;
    private DiagnosticLog() {}

    static synchronized void setLocalConsent(boolean enabled) {
        localVeto = !enabled;
        if (!enabled) filter.clear();
    }

    private static boolean consent() {
        if (localVeto) return false;
        try {
            if (!StandaloneVehicleBridge.isHmgApiInstalled()) {
                if (!StandaloneVehicleBridge.standaloneEnabled()) return false;
                JSONObject settings = new JSONObject(ComfortPolicy.readSmallTextFile(
                        StandaloneVehicleBridge.STANDALONE_PKG_DIR + "/state/settings.json"));
                return ComfortConfig.explicitDiagnosticConsent(settings.opt("diagnostics_enabled"));
            }
            JSONObject root = new JSONObject(ComfortPolicy.readSmallTextFile(STATE));
            JSONObject mods = root.optJSONObject("mods");
            JSONObject mod = mods == null ? null : mods.optJSONObject("hmgapi-comfort");
            if (mod == null || !Boolean.TRUE.equals(mod.opt("enabled"))) return false;
            JSONObject settings = mod.optJSONObject("settings");
            return settings != null &&
                    ComfortConfig.explicitDiagnosticConsent(settings.opt("diagnostics_enabled"));
        } catch (Throwable ignored) { return false; }
    }

    private static void emit(String level, String message) {
        if (!consent()) { filter.clear(); return; }
        String safe = filter.accept(level, message, SystemClock.elapsedRealtime());
        if (safe == null) return;
        if ("W".equals(level)) Log.w(TAG, safe);
        else Log.i(TAG, safe);
    }
    static synchronized void i(String tag, String message) { emit("I", message); }
    static synchronized void w(String tag, String message) { emit("W", message); }
}
