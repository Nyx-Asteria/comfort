package dev.lemoyne.comfort;

import java.io.File;
import java.nio.file.Files;
import java.util.Map;

public final class StandaloneBridgeTest {
    private static final class Fake implements StandaloneVehicleBridge.Backend {
        int drv=2, passenger=2, rear=2, wheel=0, gear=0, ready=0, option=3, writes=0;
        public int readEvReady(){return ready;}
        public int readGearPark(){return gear;}
        public int readChargingStatus(){return 0;}
        public int readSeatState(String seat){return "driver".equals(seat)?drv:"passenger".equals(seat)?passenger:rear;}
        public int readSeatOption(String seat){return seat.startsWith("rear")?1:option;}
        public void setSeatStep(String seat,int step){writes++;if("driver".equals(seat))drv=step;else if("passenger".equals(seat))passenger=step;else rear=step;}
        public void setWheelHeat(int on){writes++;wheel=on;}
    }
    private static OccupantSignalProbe.CabinState cabin(Fake f,int temp) {
        return new OccupantSignalProbe.CabinState(
            OccupantSignalProbe.PassengerPresence.UNAVAILABLE,Integer.toString(temp),
            Integer.toString(ComfortConfig.fToC(temp)),Integer.toString(f.wheel),1,1,1,0,false,
            OccupantSignalProbe.SeatCapabilities.ALL_EQUIPPED,OccupantSignalProbe.TEMP_UNIT_F);
    }
    private static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    private static void send(StandaloneVehicleBridge bridge,ComfortPolicy.Plan plan) {
        for(ComfortPolicy.Action a:plan.actions) {
            String[] args=a.args();
            check(bridge.executeCommand(a.command,args[0],args.length>1?args[1]:"").startsWith("OK:"),"dispatch "+a);
        }
    }
    public static void main(String[] args) throws Exception {
        File dir=Files.createTempDirectory("comfort-bridge").toFile();
        File settings=new File(dir,"settings.json");
        try {
            Fake f=new Fake();
            StandaloneVehicleBridge b=new StandaloneVehicleBridge(f,settings);
            Map<String,String> cold=b.readVehicleMap(cabin(f,23));
            check("0".equals(cold.get("gear.park")),"out of Park");
            check(ComfortPolicy.isActiveClimateSession(cold,true,1),"ICE ignition session outside Park");
            check(!ComfortPolicy.isActiveClimateSession(cold,false,0),"inactive gate");
            ComfortConfig config=ComfortConfig.defaults().withWatchdog(true,1);
            send(b,ComfortPolicy.evaluateWatchdog(config,cold,cabin(f,23).passenger,cabin(f,23).seatCaps,false,60f));
            check(f.drv==8&&f.wheel==1,"cold exact target");
            Map<String,String> read=b.readVehicleMap(cabin(f,23));
            check("3".equals(read.get("seat_heat.driver")),"readback heat");
            check("1".equals(read.get("wheel_heat")),"readback wheel");
            int n=f.writes;
            send(b,ComfortPolicy.evaluateWatchdog(config,read,cabin(f,23).passenger,cabin(f,23).seatCaps,false,23f));
            check(f.writes==n,"unchanged temperature does not command");
            f.drv=5; // owner manually changes heating to high ventilation
            Map<String,String> changedByDriver=b.readVehicleMap(cabin(f,23));
            send(b,ComfortPolicy.evaluateWatchdog(config,changedByDriver,cabin(f,23).passenger,cabin(f,23).seatCaps,false,23f));
            check(f.drv==5&&f.writes==n,"default respects manual mode change at same temperature");
            send(b,ComfortPolicy.evaluateWatchdog(config.withWatchdogOverride(true),changedByDriver,cabin(f,23).passenger,cabin(f,23).seatCaps,false,23f));
            check(f.drv==8&&f.writes==n+1,"opt-in restores exact heating target at same temperature");
            Map<String,String> warm=b.readVehicleMap(cabin(f,60));
            send(b,ComfortPolicy.evaluateWatchdog(config,warm,cabin(f,60).passenger,cabin(f,60).seatCaps,false,23f));
            check(f.drv==2&&f.wheel==0,"neutral off");
            Map<String,String> hot=b.readVehicleMap(cabin(f,96));
            send(b,ComfortPolicy.evaluateWatchdog(config,hot,cabin(f,96).passenger,cabin(f,96).seatCaps,false,60f));
            check(f.drv==5&&"3".equals(b.readVehicleMap(cabin(f,96)).get("seat_vent.driver")),"vent command/readback");
            n=f.writes;
            check(b.executeCommand("seat_heat","rear_left","medium").contains("two levels"),"rear two-step refusal");
            check(b.executeCommand("seat_vent","rear_left","high").startsWith("ERR:"),"no rear ventilation");
            check(b.executeCommand("startup_notice","dismiss","").startsWith("ERR:"),"startup notice not exposed");
            f.option=0;
            check(b.executeCommand("seat_heat","driver","high").startsWith("ERR:"),"unknown equipment refuses");
            check(n==f.writes,"refusals issue no commands");
            check(b.saveSettingsJson("{\"watchdog_enabled\":true}"),"save settings");
            check(new StandaloneVehicleBridge(f,settings).loadSettingsJson().contains("true"),"settings survive reopening");
            check(read.equals(StandaloneVehicleBridge.decodeVehicleMap(StandaloneVehicleBridge.encodeVehicleMap(read))),"wire roundtrip");
            System.out.println("Standalone bridge + shared watchdog integration PASS (simulated vehicle)");
        } finally {settings.delete();dir.delete();}
    }
}
