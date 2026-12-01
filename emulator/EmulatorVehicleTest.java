package dev.lemoyne.comfort;

import java.util.LinkedHashMap;
import java.util.Map;

public final class EmulatorVehicleTest {
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);System.out.println("ok "+name);}
    static Map<String,String> patch(String... kv){Map<String,String> m=new LinkedHashMap<String,String>();for(int i=0;i<kv.length;i+=2)m.put(kv[i],kv[i+1]);return m;}
    public static void main(String[] args){
        EmulatorVehicle v=new EmulatorVehicle();
        check(EmulatorVehicle.K5.isFrontVentSupported()&&!EmulatorVehicle.K5.hasAnyRearHeatSupported(),"K5 equipment");
        check(v.ignOn()==1&&v.connected()&&!v.metric(),"initial gasoline state");
        check("-".equals(v.readings().get("hv.ready")),"not EV");
        v.set(patch("driver","heat3","passenger","vent2","wheel","on","occupancy","occupied","gear","drive","temp_f","28.5"));
        check("8".equals(v.readings().get("seat_state.driver"))&&"4".equals(v.readings().get("seat_state.passenger")),"independent combined state");
        check("3".equals(v.readings().get("seat_heat.driver"))&&"2".equals(v.readings().get("seat_vent.passenger")),"independent level state");
        check(v.presence().occupied&&"1".equals(v.readings().get("wheel_heat"))&&"0".equals(v.readings().get("gear.park")),"occupancy wheel gear");
        try{v.set(patch("driver","off","passenger","invalid"));throw new AssertionError("invalid accepted");}catch(IllegalArgumentException expected){}
        check("8".equals(v.readings().get("seat_state.driver")),"atomic rejection");
        v.set(patch("units","C","temp_c","10","ignition","acc","connected","false"));
        check(v.metric()&&v.ignOn()==0&&!v.connected()&&Math.abs(ComfortPolicy.readAmbientF(v.readings())-50f)<.001f,"units ignition connection");
        v.set(patch("driver","unknown","passenger","off","wheel","unknown","occupancy","unknown","temp_f","unknown"));
        check("15".equals(v.readings().get("seat_state.driver"))&&"2".equals(v.readings().get("seat_state.passenger"))&&!v.presence().available&&Float.isNaN(ComfortPolicy.readAmbientF(v.readings())),"unknown separate from off");
        v.apply(new ComfortPolicy.Action("seat_heat","driver","medium"));
        v.apply(new ComfortPolicy.Action("seat_vent","passenger","high"));
        v.apply(new ComfortPolicy.Action("wheel_heat","on",""));
        check("7".equals(v.readings().get("seat_state.driver"))&&"5".equals(v.readings().get("seat_state.passenger"))&&"1".equals(v.readings().get("wheel_heat")),"simulated writes");
        check(!v.caps().hasAnyRearHeatSupported()&&!v.readings().containsKey("seat_state.rear_left"),"default rear absent");
        v.set(patch("rear_left","heat2","rear_seats","both","rear_right","heat1"));
        check(v.caps().isRearLeftHeatSupported()&&v.caps().isRearRightHeatSupported(),"both rear fitted");
        check("7".equals(v.readings().get("seat_state.rear_left"))&&"6".equals(v.readings().get("seat_state.rear_right")),"rear heat independently");
        v.apply(new ComfortPolicy.Action("seat_heat","rear_right","medium"));
        check("7".equals(v.readings().get("seat_state.rear_right")),"rear policy write");
        try{v.set(patch("rear_left","vent2","rear_seats","none"));throw new AssertionError("rear vent accepted");}catch(IllegalArgumentException expected){}
        check(v.caps().hasAnyRearHeatSupported(),"invalid rear vent atomic");
        v.set(patch("rear_seats","left"));
        check(v.caps().isRearLeftHeatSupported()&&!v.caps().isRearRightHeatSupported()&&!v.readings().containsKey("seat_state.rear_right"),"left only");
        try{v.set(patch("rear_right","heat1"));throw new AssertionError("absent rear accepted");}catch(IllegalArgumentException expected){}
        v.set(patch("rear_seats","none"));
        v.set(patch("rear_seats","both"));
        check("2".equals(v.readings().get("seat_state.rear_left"))&&"2".equals(v.readings().get("seat_state.rear_right")),"removed equipment clears stale states");
        check(!new EmulatorVehicle().caps().hasAnyRearHeatSupported(),"reset returns K5");
        v.set(patch("profile","k5_ex"));
        check(!v.caps().hasAnyRearHeatSupported(),"named K5 profile");
        v.set(patch("profile","rear_heat_test","rear_left","heat2"));
        check(v.caps().isRearRightHeatSupported(),"named rear test profile");
        v.apply(new ComfortPolicy.Action("seat_heat","rear_left","off"));
        v.apply(new ComfortPolicy.Action("seat_heat","driver","off"));
        v.apply(new ComfortPolicy.Action("wheel_heat","off",""));
        check("2".equals(v.readings().get("seat_state.rear_left"))&&"2".equals(v.readings().get("seat_state.driver"))&&"0".equals(v.readings().get("wheel_heat")),"simulated off commands");
        v.set(patch("has_rear_heated_seats","false"));
        check(!v.caps().hasAnyRearHeatSupported(),"boolean rear capability");
        System.out.println("EmulatorVehicleTest passed");
    }
}
