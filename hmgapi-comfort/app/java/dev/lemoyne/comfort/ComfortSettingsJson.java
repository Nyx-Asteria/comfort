package dev.lemoyne.comfort;

import org.json.JSONException;
import org.json.JSONObject;

/** Shared configuration encoding. Neither implementation has a different settings schema. */
final class ComfortSettingsJson {
    public static ComfortConfig parseConfig(JSONObject j) {
        ComfortConfig d = ComfortConfig.defaults();
        if (j == null) return d;
        boolean climateEnabled = j.optBoolean("climate_enabled", d.climateEnabled);
        int heatHighF = j.optInt("heat_high_f", d.heatHighF);
        int heatMedF = j.optInt("heat_med_f", d.heatMedF);
        int heatLowF = j.optInt("heat_low_f", d.heatLowF);
        boolean wheelEnabled = j.optBoolean("wheel_enabled", d.wheelEnabled);
        int wheelF = j.optInt("wheel_f", d.wheelF);
        String passengerPolicy = j.optString("passenger_policy", d.passengerPolicy);
        boolean passengerAutoDetect = j.optBoolean("passenger_auto_detect", d.passengerAutoDetect);
        String rearLeftPolicy = j.optString("rear_left_policy", d.rearLeftPolicy);
        String rearRightPolicy = j.optString("rear_right_policy", d.rearRightPolicy);
        boolean ventEnabled = j.optBoolean("vent_enabled", d.ventEnabled);
        int ventLowF = j.optInt("vent_low_f", d.ventLowF);
        int ventMedF = j.optInt("vent_med_f", d.ventMedF);
        int ventHighF = j.optInt("vent_high_f", d.ventHighF);
        boolean toastOnApply = j.optBoolean("toast_on_apply", d.toastOnApply);
        boolean watchdogEnabled = j.optBoolean("watchdog_enabled", d.watchdogEnabled);
        int watchdogMinutes = j.optInt("watchdog_minutes", d.watchdogMinutes);
        boolean watchdogOverride = Boolean.TRUE.equals(j.opt("watchdog_override"));
        if (j.has("heat_high_c")) {
            return new ComfortConfig(

                    climateEnabled, heatHighF, heatMedF, heatLowF,
                    wheelEnabled, wheelF,
                    passengerPolicy, passengerAutoDetect,
                    rearLeftPolicy, rearRightPolicy,
                    ventEnabled, ventLowF, ventMedF, ventHighF,
                    toastOnApply,
                    j.optInt("heat_high_c", ComfortConfig.fToC(heatHighF)),
                    j.optInt("heat_med_c", ComfortConfig.fToC(heatMedF)),
                    j.optInt("heat_low_c", ComfortConfig.fToC(heatLowF)),
                    j.optInt("wheel_c", ComfortConfig.fToC(wheelF)),
                    j.optInt("vent_low_c", ComfortConfig.fToC(ventLowF)),
                    j.optInt("vent_med_c", ComfortConfig.fToC(ventMedF)),
                    j.optInt("vent_high_c", ComfortConfig.fToC(ventHighF)))
                    .withWatchdog(watchdogEnabled, watchdogMinutes).withWatchdogOverride(watchdogOverride).withDiagnostics(ComfortConfig.explicitDiagnosticConsent(j.opt("diagnostics_enabled"))).withAppTheme(j.optString("app_theme", AppTheme.KIA));
        }
        return new ComfortConfig(

                climateEnabled, heatHighF, heatMedF, heatLowF,
                wheelEnabled, wheelF,
                passengerPolicy, passengerAutoDetect,
                rearLeftPolicy, rearRightPolicy,
                ventEnabled, ventLowF, ventMedF, ventHighF,
                toastOnApply).withWatchdog(watchdogEnabled, watchdogMinutes).withWatchdogOverride(watchdogOverride).withDiagnostics(ComfortConfig.explicitDiagnosticConsent(j.opt("diagnostics_enabled"))).withAppTheme(j.optString("app_theme", AppTheme.KIA));
    }

    public static JSONObject toJson(ComfortConfig c) throws JSONException {
        JSONObject j = new JSONObject();
        j.put("climate_enabled", c.climateEnabled);
        j.put("heat_high_f", c.heatHighF);
        j.put("heat_med_f", c.heatMedF);
        j.put("heat_low_f", c.heatLowF);
        j.put("wheel_enabled", c.wheelEnabled);
        j.put("wheel_f", c.wheelF);
        j.put("passenger_policy", c.passengerPolicy);
        j.put("passenger_auto_detect", c.passengerAutoDetect);
        j.put("rear_left_policy", c.rearLeftPolicy);
        j.put("rear_right_policy", c.rearRightPolicy);
        j.put("vent_enabled", c.ventEnabled);
        j.put("vent_low_f", c.ventLowF);
        j.put("vent_med_f", c.ventMedF);
        j.put("vent_high_f", c.ventHighF);
        j.put("toast_on_apply", c.toastOnApply);
        j.put("watchdog_enabled", c.watchdogEnabled);
        j.put("watchdog_minutes", c.watchdogMinutes);
        j.put("watchdog_override", c.watchdogOverride);
        j.put("diagnostics_enabled", c.diagnosticsEnabled);
        j.put("app_theme", c.appTheme);
        j.put("heat_high_c", c.heatHighC);
        j.put("heat_med_c", c.heatMedC);
        j.put("heat_low_c", c.heatLowC);
        j.put("wheel_c", c.wheelC);
        j.put("vent_low_c", c.ventLowC);
        j.put("vent_med_c", c.ventMedC);
        j.put("vent_high_c", c.ventHighC);
        return j;
    }

}
