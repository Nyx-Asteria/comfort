package dev.lemoyne.comfort;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Locale;

/** Independent, in-memory DL322 gasoline vehicle signals. No platform or I/O calls. */
final class EmulatorVehicle {
    static final OccupantSignalProbe.SeatCapabilities K5=new OccupantSignalProbe.SeatCapabilities(1,0,0);
    private int driver=2,passenger=2,rearLeft=2,rearRight=2;
    private boolean rearLeftEquipped,rearRightEquipped;
    OccupantSignalProbe.SeatCapabilities caps(){return new OccupantSignalProbe.SeatCapabilities(1,rearLeftEquipped?1:0,rearRightEquipped?1:0);}
    private String wheel="0",occupancy="empty",ignition="on",gear="park";
    private float tempF=60f;
    private boolean connected=true,metric=false;

    boolean connected(){return connected;}
    boolean metric(){return metric;}
    int ignOn(){return "on".equals(ignition)?1:"unknown".equals(ignition)?-1:0;}
    OccupantSignalProbe.PassengerPresence presence(){
        if("unknown".equals(occupancy))return OccupantSignalProbe.PassengerPresence.UNAVAILABLE;
        return "occupied".equals(occupancy)?OccupantSignalProbe.PassengerPresence.fromRaw(2,2,0,1):
                OccupantSignalProbe.PassengerPresence.fromRaw(1,1,0,0);
    }
    Map<String,String> readings(){
        Map<String,String> m=new LinkedHashMap<String,String>();
        m.put("hv.ready","-");m.put("charging","0");
        m.put("gear.park","unknown".equals(gear)?"-":"park".equals(gear)?"1":"0");
        m.put("outside_temp_f",Float.isNaN(tempF)?"-":Float.toString(tempF));
        m.put("outside_temp",Float.isNaN(tempF)?"-":Float.toString(ComfortPolicy.fahrenheitToCelsius(tempF)));
        m.put("wheel_heat",wheel);
        seat(m,"driver",driver);seat(m,"passenger",passenger);
        if(rearLeftEquipped)seat(m,"rear_left",rearLeft);
        if(rearRightEquipped)seat(m,"rear_right",rearRight);
        return m;
    }
    OccupantSignalProbe.CabinState cabin(){
        Map<String,String> m=readings();
        return new OccupantSignalProbe.CabinState(presence(),m.get("outside_temp_f"),m.get("outside_temp"),
                wheel,ignOn(),ignOn(),1,0,false,caps(),metric?OccupantSignalProbe.TEMP_UNIT_C:OccupantSignalProbe.TEMP_UNIT_F);
    }
    private static void seat(Map<String,String> m,String key,int raw){
        m.put("seat_state."+key,Integer.toString(raw));
        m.put("seat_heat."+key,raw<2||raw>8?"-":raw>=6?Integer.toString(raw-5):"0");
        m.put("seat_vent."+key,raw<2||raw>8?"-":raw>=3&&raw<=5?Integer.toString(raw-2):"0");
    }
    private static int seatValue(String s){
        if("unknown".equals(s))return 15;
        if("off".equals(s))return 2;
        for(int n=1;n<=3;n++){
            if(("heat"+n).equals(s))return 5+n;
            if(("vent"+n).equals(s))return 2+n;
        }
        throw new IllegalArgumentException("Seat must be off, heat1..3, vent1..3 or unknown");
    }
    private static String seatText(int v){return v==2?"off":v>=3&&v<=5?"vent"+(v-2):v>=6&&v<=8?"heat"+(v-5):"unknown";}
    private static String choice(String key,String value,String... allowed){
        for(String a:allowed)if(a.equals(value))return value;
        throw new IllegalArgumentException("Invalid "+key+": "+value);
    }
    private static float temperature(String v,boolean c){
        if("unknown".equals(v))return Float.NaN;
        float n;
        try{n=Float.parseFloat(v);}catch(NumberFormatException ex){throw new IllegalArgumentException("Invalid temperature");}
        if(!(c?ComfortPolicy.validAmbientC(n):ComfortPolicy.validAmbientF(n)))throw new IllegalArgumentException("Temperature out of range or reserved sentinel");
        return c?ComfortPolicy.celsiusToFahrenheit(n):n;
    }
    /** All fields validated before any mutation. */
    void set(Map<String,String> patch){
        int d=driver,p=passenger,l=rearLeft,r=rearRight;
        boolean le=rearLeftEquipped,re=rearRightEquipped;
        String w=wheel,o=occupancy,i=ignition,g=gear;
        float f=tempF;boolean c=connected,m=metric;
        if((patch.containsKey("profile")?1:0)+(patch.containsKey("rear_seats")?1:0)+(patch.containsKey("has_rear_heated_seats")?1:0)>1)
            throw new IllegalArgumentException("Specify one equipment selector");
        if(patch.containsKey("temp_f")&&patch.containsKey("temp_c"))throw new IllegalArgumentException("Specify one temperature unit");
        for(Map.Entry<String,String> entry:patch.entrySet()){
            String key=entry.getKey(),v=entry.getValue().trim().toLowerCase(Locale.US);
            if("driver".equals(key))d=seatValue(v);
            else if("passenger".equals(key))p=seatValue(v);
            else if("profile".equals(key)){
                choice(key,v,"k5_ex","rear_heat_test");
                le=re="rear_heat_test".equals(v);
            }
            else if("has_rear_heated_seats".equals(key)){
                choice(key,v,"true","false");le=re="true".equals(v);
            }
            else if("rear_seats".equals(key)){
                choice(key,v,"none","both","left","right");
                le="both".equals(v)||"left".equals(v);
                re="both".equals(v)||"right".equals(v);
            }
            else if("rear_left".equals(key)||"rear_right".equals(key)){
                int raw=seatValue(v);
                if(raw>=3&&raw<=5)throw new IllegalArgumentException("Rear seats support heating only");
                if("rear_left".equals(key))l=raw;else r=raw;
            }
            else if("wheel".equals(key)){choice(key,v,"off","on","unknown");w="off".equals(v)?"0":"on".equals(v)?"1":"-";}
            else if("occupancy".equals(key))o=choice(key,v,"empty","occupied","unknown");
            else if("ignition".equals(key))i=choice(key,v,"off","acc","on","unknown");
            else if("gear".equals(key))g=choice(key,v,"park","reverse","neutral","drive","unknown");
            else if("temp_f".equals(key))f=temperature(v,false);
            else if("temp_c".equals(key))f=temperature(v,true);
            else if("connected".equals(key))c="true".equals(choice(key,v,"true","false"));
            else if("units".equals(key))m="c".equals(choice(key,v,"f","c"));
            else throw new IllegalArgumentException("Unknown field: "+key);
        }
        if(patch.containsKey("rear_left")&&!le)throw new IllegalArgumentException("Rear left seat not equipped");
        if(patch.containsKey("rear_right")&&!re)throw new IllegalArgumentException("Rear right seat not equipped");
        driver=d;passenger=p;wheel=w;occupancy=o;ignition=i;gear=g;tempF=f;connected=c;metric=m;
        rearLeftEquipped=le;rearRightEquipped=re;rearLeft=le?l:2;rearRight=re?r:2;
    }
    void apply(ComfortPolicy.Action action){
        if("wheel_heat".equals(action.command)){if("on".equals(action.target))wheel="1";else if("off".equals(action.target))wheel="0";return;}
        int level="high".equals(action.level)?3:"medium".equals(action.level)?2:"low".equals(action.level)?1:0;
        if(level==0&&!"off".equals(action.level))return;
        int raw=("seat_heat".equals(action.command)||"seat_vent".equals(action.command))?
                (level==0?2:("seat_heat".equals(action.command)?5:2)+level):15;
        if(raw==15)return;
        if("driver".equals(action.target))driver=raw;
        else if("passenger".equals(action.target))passenger=raw;
        else if("seat_heat".equals(action.command)&&"rear_left".equals(action.target)&&rearLeftEquipped)rearLeft=raw;
        else if("seat_heat".equals(action.command)&&"rear_right".equals(action.target)&&rearRightEquipped)rearRight=raw;
    }
    String describe(){
        return "profile="+(!rearLeftEquipped&&!rearRightEquipped?"DL322_K5_EX":rearLeftEquipped&&rearRightEquipped?"REAR_HEAT_TEST":"CUSTOM_REAR_TEST")+" driver="+seatText(driver)+" passenger="+seatText(passenger)+
                " rear_seats="+(rearLeftEquipped?(rearRightEquipped?"both":"left"):(rearRightEquipped?"right":"none"))+
                " rear_left="+(rearLeftEquipped?seatText(rearLeft):"absent")+
                " rear_right="+(rearRightEquipped?seatText(rearRight):"absent")+
                " wheel="+("1".equals(wheel)?"on":"0".equals(wheel)?"off":"unknown")+
                " temp_f="+(Float.isNaN(tempF)?"unknown":Float.toString(tempF))+" occupancy="+occupancy+
                " ignition="+ignition+" gear="+gear+" connected="+connected+" units="+(metric?"C":"F");
    }
}
