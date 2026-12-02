package dev.lemoyne.comfort;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Standalone emulator-only backend. All calls occur on the Android main thread. */
final class EmulatorBackend implements ComfortUiBackend {
    private static EmulatorBackend instance;
    static synchronized EmulatorBackend get(Context c){
        if(instance==null)instance=new EmulatorBackend(c.getApplicationContext());
        return instance;
    }
    private final SharedPreferences prefs;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final List<Listener> listeners=new ArrayList<Listener>();
    private EmulatorVehicle car=new EmulatorVehicle();
    private ComfortConfig config;
    private long sequence,offset;
    private boolean foreground,completed;
    private String status="Simulated vehicle ready";
    private final ComfortPolicy.TemperatureWatchdog watchdog=new ComfortPolicy.TemperatureWatchdog();
    private final ComfortPolicy.ClimateAdjustmentTracker adjustments=new ComfortPolicy.ClimateAdjustmentTracker();
    private final ComfortPolicy.PassengerBoardingTracker boarding=new ComfortPolicy.PassengerBoardingTracker();
    private final Runnable pulse=new Runnable(){public void run(){
        if(!foreground)return;
        tick();
        handler.postDelayed(this,1000L);
    }};

    private EmulatorBackend(Context c){
        prefs=c.getSharedPreferences("comfort_emulator_settings",Context.MODE_PRIVATE);
        try{config=ComfortSettingsJson.parseConfig(new JSONObject(prefs.getString("settings","{}")));}
        catch(Exception ex){config=ComfortConfig.defaults();}
        initial();
    }
    private long now(){return SystemClock.elapsedRealtime()+offset;}
    private boolean active(){return car.connected()&&ComfortPolicy.isActiveClimateSession(car.readings(),true,car.ignOn());}
    private void emit(){Snapshot s=snapshot();for(Listener l:new ArrayList<Listener>(listeners))l.onStateUpdated(s);}
    public Snapshot snapshot(){
        ComfortPolicy.TemperatureWatchdog.Status wd=watchdog.status();
        long n=now();
        String gate=!config.watchdogEnabled?"Disabled":!config.climateEnabled?"Auto climate off":
                !car.connected()?"Waiting for HMG-API":!completed?"Waiting for initial check":
                !active()?"Waiting for powered cabin":wd.nextDue<0?"Arming":
                wd.nextDue<=n?"Check due":"Next check in "+((wd.nextDue-n+999)/1000)+" s";
        boolean enabled=config.watchdogEnabled&&config.climateEnabled;
        return new Snapshot(config,car.readings(),car.presence(),car.cabin(),car.caps(),status,
                car.connected(),car.metric(),sequence,gate,
                enabled&&wd.lastEvaluation>=0?Math.max(0,(n-wd.lastEvaluation)/1000)+" s ago":"Not yet",
                enabled?wd.result:"Not running");
    }
    public long getConfigSeq(){return sequence;}
    public void applyUserConfig(ComfortConfig next){
        config=next;sequence++;
        try{if(!prefs.edit().putString("settings",ComfortSettingsJson.toJson(next).toString()).commit())
                status="Local settings write failed";}
        catch(Exception ex){status="Local settings write failed";}
        if(!config.climateEnabled||!config.watchdogEnabled)watchdog.reset();
        emit();
    }
    public void flushPendingSettingsSave(){} // synchronous local commit
    public void requestSettingsReload(){emit();}
    public void setUiForeground(boolean value){
        foreground=value;handler.removeCallbacks(pulse);
        if(value)handler.post(pulse);
    }
    public void addListener(Listener l){if(!listeners.contains(l))listeners.add(l);l.onStateUpdated(snapshot());}
    public void removeListener(Listener l){listeners.remove(l);}
    public void exportDiagnostics(ExportResult result){result.complete("USB export unavailable in emulator");}
    public void triggerClimateNow(){
        if(!active()){status="Simulated climate check: powered cabin and connection required";emit();return;}
        boolean passengerActive=ComfortPolicy.isSeatAlreadyActive(car.readings(),"passenger");
        runPlan(ComfortPolicy.evaluateClimate(config,car.readings(),car.presence(),car.caps(),car.metric()),true);
        completed=true;boarding.onSessionClimateEvaluated(config,car.presence(),passengerActive);
        watchdog.seed(now(),config,car.metric(),car.readings());emit();
    }
    private int runPlan(ComfortPolicy.Plan plan,boolean manual){
        return runPlan(plan,manual,false);
    }
    private int runPlan(ComfortPolicy.Plan plan,boolean manual,boolean watchdogRound){
        int applied=0;
        for(ComfortPolicy.Action action:plan.actions){
            if(!watchdogRound&&!manual&&adjustments.isHeld(action))continue;
            ComfortPolicy.CommandDisposition disposition=watchdogRound?
                    ComfortPolicy.watchdogDisposition(action,car.readings(),config,car.presence(),car.caps(),car.metric()):
                    ComfortPolicy.commandDisposition(action,car.readings(),config,car.presence(),car.caps());
            if(disposition!=ComfortPolicy.CommandDisposition.SEND)continue;
            car.apply(action);applied++;
        }
        status="Simulated: "+plan.summary+" ("+applied+" applied)";
        adjustments.observe(car.readings(),active(),car.ignOn());
        return applied;
    }
    private void initial(){
        if(!active()||!config.climateEnabled)return;
        boolean passengerActive=ComfortPolicy.isSeatAlreadyActive(car.readings(),"passenger");
        runPlan(ComfortPolicy.evaluateClimate(config,car.readings(),car.presence(),car.caps(),car.metric()),false);
        completed=true;boarding.onSessionClimateEvaluated(config,car.presence(),passengerActive);
        watchdog.seed(now(),config,car.metric(),car.readings());
    }
    private void tick(){
        if(active()&&config.climateEnabled){
            if(!completed)initial();
            else if(boarding.shouldTriggerLateBoarding(config,car.readings(),true,car.ignOn(),car.presence())){
                boarding.markBoardingHandled();
                runPlan(ComfortPolicy.evaluatePassengerBoarding(config,car.readings(),car.presence(),car.caps(),car.metric()),false);
            }else{
                ComfortPolicy.TemperatureWatchdog.Check check=watchdog.check(now(),config,car.metric(),car.readings(),true);
                if(check!=null&&check.changed){
                    ComfortPolicy.Plan plan=ComfortPolicy.evaluateWatchdog(config,car.readings(),car.presence(),car.caps(),car.metric(),check.previousTemp);
                    int applied=runPlan(plan,false,true);
                    watchdog.complete(check,plan.actions.isEmpty()?"No climate adjustment needed":
                            applied==0?"No confirmed changes":"Simulated "+applied+" adjustment(s)");
                }
            }
        }
        emit();
    }
    void set(Map<String,String> values){
        int before=car.ignOn();
        car.set(values);
        if(before==0&&car.ignOn()==1||car.ignOn()==0){
            completed=false;adjustments.reset();boarding.reset();watchdog.reset();
        }
        adjustments.observe(car.readings(),active(),car.ignOn());
        status="Simulated signals updated";
        // SET is a direct telemetry injection. A normal worker tick may run eligible automation.
        emit();
    }
    void advance(int minutes){
        if(minutes<1||minutes>60)throw new IllegalArgumentException("minutes must be 1..60");
        offset+=minutes*60000L;tick();
    }
    void resetVehicle(){
        car=new EmulatorVehicle();offset=0;completed=false;
        adjustments.reset();boarding.reset();watchdog.reset();
        status="Simulated vehicle reset";initial();emit();
    }
    void resetSettings(){applyUserConfig(ComfortConfig.defaults());}
    String describe(){
        try{return car.describe()+" settings="+ComfortSettingsJson.toJson(config).toString();}
        catch(Exception ex){return car.describe();}
    }
}
