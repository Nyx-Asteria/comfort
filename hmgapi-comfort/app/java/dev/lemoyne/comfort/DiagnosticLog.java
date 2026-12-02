package dev.lemoyne.comfort;

import android.util.Log;
import org.json.JSONObject;

/** Production-only, fail-closed gate. No diagnostic queue, file or background polling. */
final class DiagnosticLog {
    private static final String STATE = "/data/hmgapi/public/state.json";
    private static boolean localVeto;
    private DiagnosticLog() {}

    // UI disable takes effect in this process before the debounced setting is published.
    static synchronized void setLocalConsent(boolean enabled) { localVeto = !enabled; }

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

    static synchronized void i(String tag, String message) {
        if (consent()) try { Log.i(tag, message); } catch (Throwable ignored) {}
    }
    static synchronized void w(String tag, String message) {
        if (consent()) try { Log.w(tag, message); } catch (Throwable ignored) {}
    }
}
