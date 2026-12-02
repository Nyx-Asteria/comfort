package dev.lemoyne.comfort;

import android.content.Context;
import android.content.Intent;

/** Production source set only. Simulator has a separate compile-time factory. */
final class ComfortUiBackendFactory {
    static boolean forceDark() { return false; }

    static ComfortUiBackend open(Context context) {
        context.startService(new Intent(context,ComfortService.class).setAction(ComfortService.ACTION_ENSURE_RUNNING));
        ComfortEngine engine=ComfortEngine.getInstance(context);
        engine.ensureStarted();
        return new ProductionAdapter(engine);
    }
    private static final class ProductionAdapter implements ComfortUiBackend {
        final ComfortEngine engine;
        private Listener listener;
        private ComfortEngine.Listener bridge;
        ProductionAdapter(ComfortEngine engine){this.engine=engine;}
        private Snapshot map(ComfortEngine.Snapshot s){
            return new Snapshot(s.config,s.readings,s.passengerPresence,s.cabinState,s.seatCaps,
                    s.lastClimateStatus,s.connected,s.metricUnits,s.configSeq,
                    s.watchdogState,s.watchdogLastCheck,s.watchdogResult);
        }
        public Snapshot snapshot(){return map(engine.snapshot());}
        public long getConfigSeq(){return engine.getConfigSeq();}
        public void applyUserConfig(ComfortConfig c){engine.applyUserConfig(c);}
        public void flushPendingSettingsSave(){engine.flushPendingSettingsSave();}
        public void setUiForeground(boolean f){engine.setUiForeground(f);}
        public void requestSettingsReload(){engine.requestSettingsReload();}
        public void triggerClimateNow(){engine.triggerClimateNow();}
        public void exportDiagnostics(ExportResult result){engine.exportDiagnostics(result);}
        public void addListener(final Listener next){
            if(bridge!=null)engine.removeListener(bridge);
            listener=next;
            bridge=new ComfortEngine.Listener(){public void onStateUpdated(ComfortEngine.Snapshot s){next.onStateUpdated(map(s));}};
            engine.addListener(bridge);
        }
        public void removeListener(Listener old){
            if(listener==old&&bridge!=null){engine.removeListener(bridge);bridge=null;listener=null;}
        }
    }
}
