package dev.lemoyne.comfort;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import hmgapi.client.HmgApi;
import org.json.JSONObject;
import java.io.IOException;
import java.util.Map;

/** Shared engine contract; the only code that chooses the transport. Never fall back on an HMG denial. */
final class VehicleConnection {
    final boolean standalone;
    private final HmgApi api;
    VehicleConnection(int timeout) {
        standalone = !StandaloneVehicleBridge.isHmgApiInstalled();
        api = standalone ? null : HmgApi.connect().timeout(timeout);
    }

    boolean isModExplicitlyDisabled() { return !standalone && ComfortEngine.isModExplicitlyDisabled(api); }

    int readiness() throws IOException {
        if (standalone) return "NEMESIS".equals(StandaloneTransport.request("PING")) ? 0 : 75;
        HmgApi.Result who = api.call("whoami");
        String text = who.text == null ? "" : who.text.trim();
        return who.code == 0 && ("root".equals(text) || text.isEmpty()) ? 75 : who.code;
    }

    Map<String,String> readings(String[] keys) throws IOException {
        return standalone ? StandaloneVehicleBridge.decodeVehicleMap(StandaloneTransport.request("READ"))
                : ComfortEngine.readVehicleReadings(api,keys);
    }

    JSONObject settings() throws IOException {
        if (!standalone) return api.settings();
        try { return new JSONObject(StandaloneTransport.request("SETTINGS")); }
        catch (Exception e) { throw new IOException("Standalone settings unavailable",e); }
    }

    void saveSettings(JSONObject payload) throws IOException {
        if (!standalone) api.saveSettings(payload);
        else if (!"OK".equals(StandaloneTransport.request("SAVE",payload.toString())))
            throw new IOException("Standalone settings save failed");
    }

    static final class Refusal extends IOException {
        Refusal(String message) { super(message); }
    }
    void command(String command,String... args) throws IOException {
        if (!standalone) {
            try { api.command(command,args); }
            catch (HmgApi.HmgApiException e) { throw new Refusal(e.getMessage()); }
            return;
        }
        String result = StandaloneTransport.request("COMMAND",command,
                args.length > 0 ? args[0] : "",args.length > 1 ? args[1] : "");
        if (result.startsWith("OK:")) return;
        if (result.startsWith("ERR:")) throw new Refusal(result.substring(4));
        throw new IOException("Invalid standalone response");
    }

    OccupantSignalProbe.CabinState cabin(OccupantSignalProbe.LoopbackClient legacy) throws IOException {
        return standalone ? OccupantSignalProbe.CabinState.decode(StandaloneTransport.request("CABIN"))
                : legacy.queryCabinState();
    }

    void wake(OccupantSignalProbe.LoopbackClient legacy) throws IOException {
        if (standalone) StandaloneTransport.request("WAKE");
        else legacy.notifyWake();
    }

    void toast(final Context ctx,final String message) {
        if (!standalone) HmgApi.toast(ctx,message);
        else new Handler(Looper.getMainLooper()).post(new Runnable() {
            public void run() { Toast.makeText(ctx,message,Toast.LENGTH_SHORT).show(); }
        });
    }
}
