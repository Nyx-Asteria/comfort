package dev.lemoyne.comfort;

import java.util.Map;

/** Pure presentation model. No vehicle writes or platform dependencies. */
final class CabinDisplay {
    static final int UNKNOWN = -1, OFF = 0, HEAT = 1, VENT = 2;
    final int mode, level;
    private CabinDisplay(int mode, int level) { this.mode=mode; this.level=level; }
    private static int number(String raw) {
        try { return Integer.parseInt(raw == null ? "" : raw.trim()); }
        catch (NumberFormatException e) { return -1; }
    }
    static CabinDisplay seat(Map<String,String> r, String name, boolean ventSupported) {
        if (r == null) return new CabinDisplay(UNKNOWN,0);
        int raw=number(r.get("seat_state."+name));
        if(raw==2) return new CabinDisplay(OFF,0);
        if(raw>=3 && raw<=5) return ventSupported ? new CabinDisplay(VENT,raw-2) : new CabinDisplay(UNKNOWN,0);
        if(raw>=6 && raw<=8) return new CabinDisplay(HEAT,raw-5);
        int heat=number(r.get("seat_heat."+name));
        int vent=ventSupported ? number(r.get("seat_vent."+name)) : 0;
        if(heat>0 && heat<=3 && vent<=0) return new CabinDisplay(HEAT,heat);
        if(vent>0 && vent<=3 && heat<=0) return new CabinDisplay(VENT,vent);
        if(heat==0 && vent==0) return new CabinDisplay(OFF,0);
        return new CabinDisplay(UNKNOWN,0);
    }
    static CabinDisplay wheel(Map<String,String> r) {
        String raw=r==null?null:r.get("wheel_heat");
        return "1".equals(raw)?new CabinDisplay(HEAT,1):
                "0".equals(raw)?new CabinDisplay(OFF,0):new CabinDisplay(UNKNOWN,0);
    }
    String label(boolean wheel) {
        if(mode==UNKNOWN)return "Unknown";
        if(mode==OFF)return "Off";
        if(wheel)return "On";
        return (mode==HEAT?"Heating":"Ventilation")+" "+level;
    }
    static int threshold(ComfortConfig c,int i,boolean metric) {
        switch(i) {
            case 0:return metric?c.heatHighC:c.heatHighF;
            case 1:return metric?c.heatMedC:c.heatMedF;
            case 2:return metric?c.heatLowC:c.heatLowF;
            case 3:return metric?c.wheelC:c.wheelF;
            case 4:return metric?c.ventLowC:c.ventLowF;
            case 5:return metric?c.ventMedC:c.ventMedF;
            case 6:return metric?c.ventHighC:c.ventHighF;
            default:throw new IllegalArgumentException("Unknown threshold");
        }
    }
    static boolean canStep(ComfortConfig c,int i,int delta,boolean metric) {
        return threshold(c,i,metric)!=threshold(c.withAdjustedThreshold(i,delta,metric),i,metric);
    }
}
