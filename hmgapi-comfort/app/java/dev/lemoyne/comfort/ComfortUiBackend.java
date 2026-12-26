package dev.lemoyne.comfort;

import java.util.Map;

/** UI contract shared verbatim by the production adapter and standalone emulator backend. */
interface ComfortUiBackend {
    interface Listener { void onStateUpdated(Snapshot snapshot); }
    Snapshot snapshot();
    long getConfigSeq();
    void applyUserConfig(ComfortConfig config);
    void flushPendingSettingsSave();
    void setUiForeground(boolean foreground);
    void addListener(Listener listener);
    void removeListener(Listener listener);
    void requestSettingsReload();
    void triggerClimateNow();

    public static final class Snapshot {
        public final ComfortConfig config;
        public final Map<String, String> readings;
        public final OccupantSignalProbe.PassengerPresence passengerPresence;
        public final OccupantSignalProbe.CabinState cabinState;
        public final OccupantSignalProbe.SeatCapabilities seatCaps;
        public final String lastClimateStatus;
        public final boolean connected;
        public final boolean metricUnits;
        public final long configSeq;
        public final String watchdogState, watchdogLastCheck, watchdogResult;
        public final String backendName;

        Snapshot(
                ComfortConfig config,
                Map<String, String> readings,
                OccupantSignalProbe.PassengerPresence passengerPresence,
                OccupantSignalProbe.CabinState cabinState,
                OccupantSignalProbe.SeatCapabilities seatCaps,
                String lastClimateStatus,
                boolean connected) {
            this(config, readings, passengerPresence, cabinState, seatCaps,
                    lastClimateStatus, connected, false, 0L);
        }

        Snapshot(
                ComfortConfig config,
                Map<String, String> readings,
                OccupantSignalProbe.PassengerPresence passengerPresence,
                OccupantSignalProbe.CabinState cabinState,
                OccupantSignalProbe.SeatCapabilities seatCaps,
                String lastClimateStatus,
                boolean connected,
                boolean metricUnits) {
            this(config, readings, passengerPresence, cabinState, seatCaps,
                    lastClimateStatus, connected, metricUnits, 0L);
        }

        Snapshot(
                ComfortConfig config,
                Map<String, String> readings,
                OccupantSignalProbe.PassengerPresence passengerPresence,
                OccupantSignalProbe.CabinState cabinState,
                OccupantSignalProbe.SeatCapabilities seatCaps,
                String lastClimateStatus,
                boolean connected,
                boolean metricUnits,
                long configSeq) {
            this(config, readings, passengerPresence, cabinState, seatCaps, lastClimateStatus,
                    connected, metricUnits, configSeq, "Waiting for vehicle start", "Not yet", "No scheduled check yet");
        }

        Snapshot(ComfortConfig config, Map<String, String> readings,
                OccupantSignalProbe.PassengerPresence passengerPresence,
                OccupantSignalProbe.CabinState cabinState,
                OccupantSignalProbe.SeatCapabilities seatCaps, String lastClimateStatus,
                boolean connected, boolean metricUnits, long configSeq,
                String watchdogState, String watchdogLastCheck, String watchdogResult) {
            this(config, readings, passengerPresence, cabinState, seatCaps, lastClimateStatus,
                    connected, metricUnits, configSeq, watchdogState, watchdogLastCheck, watchdogResult, "HMG-API");
        }

        Snapshot(ComfortConfig config, Map<String, String> readings,
                OccupantSignalProbe.PassengerPresence passengerPresence,
                OccupantSignalProbe.CabinState cabinState,
                OccupantSignalProbe.SeatCapabilities seatCaps, String lastClimateStatus,
                boolean connected, boolean metricUnits, long configSeq,
                String watchdogState, String watchdogLastCheck, String watchdogResult, String backendName) {
            this.backendName = backendName;
            this.config = config;
            this.watchdogState = watchdogState;
            this.watchdogLastCheck = watchdogLastCheck;
            this.watchdogResult = watchdogResult;
            this.readings = readings;
            this.passengerPresence = passengerPresence == null
                    ? OccupantSignalProbe.PassengerPresence.UNAVAILABLE
                    : passengerPresence;
            this.cabinState = cabinState == null
                    ? OccupantSignalProbe.CabinState.UNAVAILABLE
                    : cabinState;
            this.seatCaps = seatCaps == null
                    ? OccupantSignalProbe.SeatCapabilities.UNKNOWN
                    : seatCaps;
            this.lastClimateStatus = lastClimateStatus;
            this.connected = connected;
            this.metricUnits = metricUnits;
            this.configSeq = configSeq;
        }
    }
}
