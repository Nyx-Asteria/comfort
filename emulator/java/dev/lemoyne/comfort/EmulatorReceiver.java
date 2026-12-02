package dev.lemoyne.comfort;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import java.util.LinkedHashMap;
import java.util.Map;

/** Explicit adb receiver only in the separately installed emulator package. */
public final class EmulatorReceiver extends BroadcastReceiver {
    private static final String PREFIX="dev.lemoyne.comfort.emulator.";
    @Override public void onReceive(Context context,Intent intent){
        String action=intent.getAction();
        if(action==null||!action.startsWith(PREFIX))return;
        try{
            EmulatorBackend backend=EmulatorBackend.get(context);
            String cmd=action.substring(PREFIX.length());
            Bundle extras=intent.getExtras();
            if("SET".equals(cmd)){
                Map<String,String> patch=new LinkedHashMap<String,String>();
                if(extras==null||extras.isEmpty())throw new IllegalArgumentException("SET requires fields");
                for(String key:extras.keySet()){
                    Object value=extras.get(key);
                    if(!(value instanceof String))throw new IllegalArgumentException("Use --es for SET: "+key);
                    patch.put(key,(String)value);
                }
                backend.set(patch);
            }else if("ADVANCE".equals(cmd)){
                if(extras==null||extras.size()!=1||!(extras.get("minutes") instanceof Integer))throw new IllegalArgumentException("Use --ei minutes 1..60");
                backend.advance(extras.getInt("minutes"));
            }else{
                if(extras!=null&&!extras.isEmpty())throw new IllegalArgumentException("Unexpected extras");
                if("CHECK".equals(cmd))backend.triggerClimateNow();
                else if("RESET".equals(cmd))backend.resetVehicle();
                else if("RESET_SETTINGS".equals(cmd))backend.resetSettings();
                else if(!"QUERY".equals(cmd))throw new IllegalArgumentException("Unknown command");
            }
            String result=backend.describe();
            Log.i("ComfortEmulator",cmd+": "+result);
            if(isOrderedBroadcast()){setResultCode(Activity.RESULT_OK);setResultData(result);}
        }catch(Exception ex){
            String error="ERROR: "+ex.getMessage();
            Log.w("ComfortEmulator",error);
            if(isOrderedBroadcast()){setResultCode(Activity.RESULT_CANCELED);setResultData(error);}
        }
    }
}
