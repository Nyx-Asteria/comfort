package dev.lemoyne.comfort;

import java.util.Map;

/** Combined policy/simulated vehicle regression; not a production transport test. */
public final class ClimateCoexistenceTest {
    private static void check(boolean ok,String label) {
        if(!ok)throw new AssertionError(label);
        System.out.println("ok "+label);
    }
    private static void apply(EmulatorVehicle v,ComfortConfig c,ComfortPolicy.Plan p,boolean watchdog) {
        for(ComfortPolicy.Action a:p.actions){
            ComfortPolicy.CommandDisposition d=watchdog?
                ComfortPolicy.watchdogDisposition(a,v.readings(),c,v.presence(),v.caps(),v.metric()):
                ComfortPolicy.commandDisposition(a,v.readings(),c,v.presence(),v.caps());
            if(d==ComfortPolicy.CommandDisposition.SEND)v.apply(a);
        }
    }
    private static boolean seat(EmulatorVehicle v,String seat,String raw) {
        return raw.equals(v.readings().get("seat_state."+seat));
    }
    public static void main(String[] args) {
        EmulatorVehicle v=new EmulatorVehicle();
        ComfortConfig cfg=ComfortConfig.defaults().withPassengerPolicy(ComfortConfig.POLICY_MATCH)
                .withPassengerAutoDetect(true).withWatchdog(true,1);
        ComfortPolicy.PassengerBoardingTracker boarding=new ComfortPolicy.PassengerBoardingTracker();
        ComfortPolicy.TemperatureWatchdog watchdog=new ComfortPolicy.TemperatureWatchdog();
        v.set(EmulatorVehicleTest.patch("temp_f","20","occupancy","empty"));
        apply(v,cfg,ComfortPolicy.evaluateClimate(cfg,v.readings(),v.presence(),v.caps(),false),false);
        boarding.onSessionClimateEvaluated(cfg,v.presence(),false);
        watchdog.seed(1000L,cfg,false,v.readings());
        check(seat(v,"driver","8")&&seat(v,"passenger","2")&&"1".equals(v.readings().get("wheel_heat")),"cold solo startup");
        v.set(EmulatorVehicleTest.patch("occupancy","occupied"));
        boolean eligible=boarding.shouldTriggerLateBoarding(cfg,v.readings(),true,v.ignOn(),v.presence());
        if(!eligible)eligible=boarding.shouldTriggerLateBoarding(cfg,v.readings(),true,v.ignOn(),v.presence());
        check(eligible,"late passenger eligible");
        boarding.markBoardingHandled();
        apply(v,cfg,ComfortPolicy.evaluatePassengerBoarding(cfg,v.readings(),v.presence(),v.caps(),false),false);
        check(seat(v,"passenger","8"),"late passenger receives heating");
        v.set(EmulatorVehicleTest.patch("passenger","off","driver","heat1"));
        check(!boarding.shouldTriggerLateBoarding(cfg,v.readings(),true,v.ignOn(),v.presence()),"same occupant manual off preserved");
        ComfortPolicy.TemperatureWatchdog.Check unchanged=watchdog.check(61000L,cfg,false,v.readings(),true);
        check(unchanged!=null&&!unchanged.changed&&seat(v,"driver","6")&&seat(v,"passenger","2"),"unchanged temperature never restores manual levels");
        v.set(EmulatorVehicleTest.patch("temp_f","30"));
        ComfortPolicy.TemperatureWatchdog.Check changed=watchdog.check(121000L,cfg,false,v.readings(),true);
        check(changed!=null&&changed.changed,"changed temperature triggers watchdog");
        apply(v,cfg,ComfortPolicy.evaluateWatchdog(cfg,v.readings(),v.presence(),v.caps(),false,changed.previousTemp),true);
        watchdog.complete(changed,"Applied");
        check(seat(v,"driver","7")&&seat(v,"passenger","7"),"watchdog supersedes manual levels on temperature change");
        // Same ambient temperature, manually pick ventilation; test explicit override.
        v.set(EmulatorVehicleTest.patch("driver","vent3"));
        ComfortPolicy.TemperatureWatchdog overrideTimer=new ComfortPolicy.TemperatureWatchdog();
        ComfortConfig override=cfg.withWatchdogOverride(true);
        overrideTimer.seed(121000L,override,false,v.readings());
        ComfortPolicy.TemperatureWatchdog.Check correction=overrideTimer.check(181000L,override,false,v.readings(),true);
        check(correction!=null&&!correction.changed&&correction.evaluate,"opt-in schedules correction with unchanged temperature");
        apply(v,override,ComfortPolicy.evaluateWatchdog(override,v.readings(),v.presence(),v.caps(),false,correction.previousTemp),true);
        check(seat(v,"driver","7"),"same-temperature override restores heat after manual ventilation");
        v.set(EmulatorVehicleTest.patch("temp_f","60"));
        changed=watchdog.check(181000L,cfg,false,v.readings(),true);
        check(changed!=null&&changed.changed,"neutral transition due");
        apply(v,cfg,ComfortPolicy.evaluateWatchdog(cfg,v.readings(),v.presence(),v.caps(),false,changed.previousTemp),true);
        watchdog.complete(changed,"Applied");
        check(seat(v,"driver","2")&&seat(v,"passenger","2")&&"0".equals(v.readings().get("wheel_heat")),"neutral switches heat and wheel off");
        v.set(EmulatorVehicleTest.patch("temp_f","95"));
        changed=watchdog.check(241000L,cfg,false,v.readings(),true);
        check(changed!=null&&changed.changed,"hot transition due");
        apply(v,cfg,ComfortPolicy.evaluateWatchdog(cfg,v.readings(),v.presence(),v.caps(),false,changed.previousTemp),true);
        watchdog.complete(changed,"Applied");
        check(seat(v,"driver","5")&&seat(v,"passenger","5"),"hot transition ventilates both front seats");
        v.set(EmulatorVehicleTest.patch("ignition","off","temp_f","20"));
        check(!ComfortPolicy.isActiveClimateSession(v.readings(),true,v.ignOn()),"ignition off inactive");
        check(watchdog.check(301000L,cfg,false,v.readings(),false)==null,"inactive cabin watchdog does not dispatch");
        check(!boarding.shouldTriggerLateBoarding(cfg,v.readings(),true,v.ignOn(),v.presence()),"inactive cabin boarding does not dispatch");
        ComfortConfig disabled=cfg.withWatchdog(false,1);
        check(ComfortPolicy.evaluateWatchdog(disabled,v.readings(),v.presence(),v.caps(),false,95f).actions.isEmpty(),"disabled watchdog no commands");
        check(!disabled.diagnosticsEnabled,"functional cycle leaves diagnostics off");
    }
}
