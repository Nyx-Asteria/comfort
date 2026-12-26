package dev.lemoyne.comfort;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Off-car unit tests for ComfortPolicy, ComfortConfig, and OccupantSignalProbe.
 */
public final class ComfortPolicyTest {
    private static int fail;

    private static void check(String what, Object want, Object got) {
        String w = String.valueOf(want), g = String.valueOf(got);
        if (w.equals(g)) {
            System.out.println("ok    " + what);
        } else {
            System.out.println("FAIL  " + what + ": wanted [" + w + "], got [" + g + "]");
            fail = 1;
        }
    }

    private static String actions(List<ComfortPolicy.Action> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(" | ");
            sb.append(list.get(i).toString());
        }
        return sb.toString();
    }

    private static Map<String, String> state(String... kv) {
        Map<String, String> m = new LinkedHashMap<String, String>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            m.put(kv[i], kv[i + 1]);
        }
        return m;
    }

    public static void main(String[] args) throws Exception {
        ComfortConfig def = ComfortConfig.defaults();
        check("theme default Kia", AppTheme.KIA, def.appTheme);
        check("invalid theme fallback", AppTheme.KIA, def.withAppTheme("bad").appTheme);
        check("Kia original dark accent", 0xffad9acb, AppTheme.resolve(AppTheme.KIA,true).accent);
        check("Kia original light accent", 0xff655181, AppTheme.resolve(AppTheme.KIA,false).accent);
        check("Hyundai light ignores system dark", false, AppTheme.resolve(AppTheme.HYUNDAI_LIGHT,true).night);
        check("Hyundai dark ignores system light", true, AppTheme.resolve(AppTheme.HYUNDAI_DARK,false).night);
        check("Hyundai light blue accent", 0xff006da3, AppTheme.resolve(AppTheme.HYUNDAI_LIGHT,true).accent);
        ComfortConfig themed=def.withAppTheme(AppTheme.HYUNDAI_DARK);
        check("theme retained by F threshold", AppTheme.HYUNDAI_DARK, themed.withAdjustedThreshold(0,1,false).appTheme);
        check("theme retained by C threshold", AppTheme.HYUNDAI_DARK, themed.withAdjustedThreshold(0,1,true).appTheme);
        check("theme retained by reset", AppTheme.HYUNDAI_DARK, themed.withDefaultThresholds().appTheme);
        check("theme retained by watchdog", AppTheme.HYUNDAI_DARK, themed.withWatchdog(true,3).appTheme);
        check("theme retained by diagnostics", AppTheme.HYUNDAI_DARK, themed.withDiagnostics(true).appTheme);
        check("theme retained by policy", AppTheme.HYUNDAI_DARK, themed.withPassengerPolicy(ComfortConfig.POLICY_MATCH).appTheme);
        check("theme does not change operational settings", true, def.sameOperationalSettings(themed));
        check("actual threshold change differs", false, def.sameOperationalSettings(themed.withAdjustedThreshold(0,1,false)));
        check("diagnostics default off", false, def.diagnosticsEnabled);
        check("diagnostics missing consent off", false, ComfortConfig.explicitDiagnosticConsent(null));
        check("diagnostics string true rejected", false, ComfortConfig.explicitDiagnosticConsent("true"));
        check("diagnostics numeric true rejected", false, ComfortConfig.explicitDiagnosticConsent(1));
        check("diagnostics explicit true", true, ComfortConfig.explicitDiagnosticConsent(Boolean.TRUE));
        check("diagnostics explicit false", false, ComfortConfig.explicitDiagnosticConsent(Boolean.FALSE));
        ComfortConfig diag = def.withDiagnostics(true);
        check("diagnostics retained by watchdog edit", true, diag.withWatchdog(true, 3).diagnosticsEnabled);
        check("diagnostics retained by climate edit", true, diag.withClimateEnabled(false).diagnosticsEnabled);
        check("diagnostics retained by F threshold edit", true, diag.withAdjustedThreshold(0, 1, false).diagnosticsEnabled);
        check("diagnostics retained by C threshold edit", true, diag.withAdjustedThreshold(0, 1, true).diagnosticsEnabled);
        check("diagnostics retained by threshold reset", true, diag.withDefaultThresholds().diagnosticsEnabled);
        check("diagnostics can be disabled", false, diag.withDiagnostics(false).diagnosticsEnabled);
        check("diagnostics edit preserves climate", def.climateEnabled, diag.climateEnabled);

        check("Genesis stays dark", true, AppTheme.resolve(AppTheme.GENESIS,false).night);
        check("Genesis palette persists", AppTheme.GENESIS, def.withAppTheme(AppTheme.GENESIS).withAdjustedThreshold(1,1).appTheme);
        check("override defaults off", false, def.watchdogOverride);
        ComfortConfig overrideCfg=def.withWatchdog(true,1).withWatchdogOverride(true).withAppTheme(AppTheme.GENESIS);
        check("override survives threshold F", true, overrideCfg.withAdjustedThreshold(1,1,false).watchdogOverride);
        check("override survives threshold C", true, overrideCfg.withAdjustedThreshold(1,1,true).watchdogOverride);
        check("override survives settings copies", true, overrideCfg.withWheelEnabled(false).withPassengerPolicy(ComfortConfig.POLICY_MATCH).withDefaultThresholds().withDiagnostics(true).withWatchdog(true,3).watchdogOverride);
        check("override changes operational settings", false, overrideCfg.sameOperationalSettings(overrideCfg.withWatchdogOverride(false)));
        check("Genesis remains appearance only", true, overrideCfg.sameOperationalSettings(overrideCfg.withAppTheme(AppTheme.KIA)));

        // 1. Sentinel filtering
        check("rejects -40.0 F DATC sentinel", true, Float.isNaN(ComfortPolicy.parseAmbientF("-40.0")));
        check("rejects - dash", true, Float.isNaN(ComfortPolicy.parseAmbientF("-")));
        check("accepts 24.5 F", "24.5", ComfortPolicy.parseAmbientF("24.5"));

        // 2. Multi-tier winter heating (driver + wheel)
        ComfortPolicy.Plan p20 = ComfortPolicy.evaluateClimate(def, 20.0f, state("seat_state.driver", "2", "wheel_heat", "0"));
        check("20 F -> driver high + wheel on", "seat_heat driver high | wheel_heat on", actions(p20.actions));

        ComfortPolicy.Plan p34 = ComfortPolicy.evaluateClimate(def, 34.0f, state("seat_state.driver", "2", "wheel_heat", "0"));
        check("34 F -> driver medium + wheel on", "seat_heat driver medium | wheel_heat on", actions(p34.actions));

        ComfortPolicy.Plan p48 = ComfortPolicy.evaluateClimate(def, 48.0f, state("seat_state.driver", "2", "wheel_heat", "0"));
        check("48 F -> driver low only (above 45 F wheel threshold)", "seat_heat driver low", actions(p48.actions));

        ComfortPolicy.Plan p62 = ComfortPolicy.evaluateClimate(def, 62.0f, state("seat_state.driver", "2", "wheel_heat", "0"));
        check("62 F mild -> no actions", "", actions(p62.actions));

        // 3. Follower seat policies (match vs 1 step lower) + 2-step rear fallback
        ComfortConfig fam = new ComfortConfig(
                true, 25, 38, 50, true, 45,
                ComfortConfig.POLICY_MATCH, false, ComfortConfig.POLICY_LOWER, ComfortConfig.POLICY_MATCH,
                true, 75, 85, 95, false);
        ComfortPolicy.Plan pfam = ComfortPolicy.evaluateClimate(fam, 22.0f, state());
        check("22 F family policies (match pass, -1 rear_left, match rear_right)",
                "seat_heat driver high | seat_heat passenger high | seat_heat rear_left medium | seat_heat rear_right high | wheel_heat on",
                actions(pfam.actions));
        check("2-step rear fallback maps medium -> low", "low", ComfortPolicy.fallbackTwoStep("medium"));
        check("2-step rear fallback preserves high", "high", ComfortPolicy.fallbackTwoStep("high"));

        // 4. Summer seat ventilation (front seats only, rear never ventilated)
        ComfortConfig passLower = new ComfortConfig(
                true, 25, 38, 50, true, 45,
                ComfortConfig.POLICY_LOWER, false, ComfortConfig.POLICY_MATCH, ComfortConfig.POLICY_MATCH,
                true, 75, 85, 95, false);
        ComfortPolicy.Plan p78 = ComfortPolicy.evaluateClimate(passLower, 78.0f, state());
        check("78 F -> driver vent low (passenger -1 = off)", "seat_vent driver low", actions(p78.actions));

        ComfortPolicy.Plan p88 = ComfortPolicy.evaluateClimate(fam, 88.0f, state());
        check("88 F -> driver + passenger vent medium", "seat_vent driver medium | seat_vent passenger medium", actions(p88.actions));

        ComfortPolicy.Plan p98 = ComfortPolicy.evaluateClimate(fam, 98.0f, state());
        check("98 F -> driver + passenger vent high", "seat_vent driver high | seat_vent passenger high", actions(p98.actions));

        // 5. Bluelink / manual climate preservation
        ComfortPolicy.Plan pBlue = ComfortPolicy.evaluateClimate(fam, 18.0f,
                state("seat_state.driver", "8", "seat_state.passenger", "2", "wheel_heat", "1"));
        check("Bluelink active driver & wheel preserved, passenger still warmed",
                "seat_heat passenger high | seat_heat rear_left medium | seat_heat rear_right high",
                actions(pBlue.actions));

        // 6. DriveTracker across cold boot, drive off, and QuickBoot STR resume
        ComfortPolicy.DriveTracker dt = new ComfortPolicy.DriveTracker();
        dt.onSuspendCheck(1000L);
        check("cold boot EV_RDY=1 triggers", true, dt.shouldTrigger("1"));
        dt.markCompleted();
        check("same drive EV_RDY=1 does not re-trigger", false, dt.shouldTrigger("1"));
        check("single EV_RDY=0 glitch does not reset", false, dt.shouldTrigger("0"));
        check("still completed after 1 glitch", false, dt.shouldTrigger("1"));
        dt.shouldTrigger("0");
        dt.shouldTrigger("0");
        check("sustained EV_RDY=0 resets for next drive", true, dt.shouldTrigger("1"));
        dt.markCompleted();
        dt.onSuspendCheck(601000L);   // 10 min QuickBoot STR sleep
        check("QuickBoot STR sleep gap re-arms drive trigger", true, dt.shouldTrigger("1"));

        // Gasoline K5: ignition is independent of EV readiness, gear and display-off.
        Map<String, String> iceDrive = state("hv.ready", "-", "gear.park", "0", "seat_state.driver", "2");
        Map<String, String> iceStale = state("hv.ready", "-", "gear.park", "1", "seat_state.driver", "8");
        check("gasoline ignition ON in Drive permits initial climate", true,
                ComfortPolicy.isActiveClimateSession(iceDrive, true, 1));
        check("gasoline ignition ON with unavailable gear permits initial climate", true,
                ComfortPolicy.isActiveClimateSession(state("hv.ready", "-"), true, 1));
        check("dark remote ignition ON cannot initiate gasoline climate", false,
                ComfortPolicy.isActiveClimateSession(iceDrive, false, 1));
        check("explicit ignition OFF rejects stale active BCM in Park", false,
                ComfortPolicy.isActiveClimateSession(iceStale, true, 0));
        check("unknown ignition retains legacy Park/seat-ready fallback", true,
                ComfortPolicy.isActiveClimateSession(iceStale, true, -1));
        check("unknown ignition outside Park remains gated", false,
                ComfortPolicy.isActiveClimateSession(iceDrive, true, -1));
        check("EV ready remains authoritative despite ignition mismatch", true,
                ComfortPolicy.isActiveClimateSession(state("hv.ready", "1"), false, 0));
        ComfortPolicy.DriveTracker ice = new ComfortPolicy.DriveTracker();
        check("gasoline startup can be caught after shifting out of Park", true,
                ice.shouldTrigger(iceDrive, true, 1));
        ice.markCompleted();
        check("display off cannot retrigger gasoline drive", false,
                ice.shouldTrigger(iceDrive, false, 1));
        check("screen on in same gasoline drive remains completed", false,
                ice.shouldTrigger(iceDrive, true, 1));
        ice.shouldTrigger(iceStale, false, 0);
        ice.shouldTrigger(state(), false, -1);
        ice.shouldTrigger(iceStale, false, 0);
        check("interrupted OFF samples cannot rearm gasoline drive", false,
                ice.shouldTrigger(iceDrive, true, 1));
        ice.shouldTrigger(iceStale, false, 0);
        ice.shouldTrigger(iceStale, false, 0);
        check("two explicit OFF samples rearm despite stale seat values", true,
                ice.shouldTrigger(iceDrive, true, 1));

        // 8. Plugged-in / Utility cabin sessions vs unoccupied charging, ACC-only, and remote Bluelink
        ComfortPolicy.DriveTracker pdt = new ComfortPolicy.DriveTracker();
        check("unoccupied overnight charging (IG2 off, screen off) ignored", false,
                pdt.shouldTrigger(state("hv.ready", "0", "charging", "1", "gear.park", "1", "seat_state.driver", "0"), false));
        check("ACC-only / IG2 off (seat_state=0) with screen on ignored", false,
                pdt.shouldTrigger(state("hv.ready", "0", "charging", "0", "gear.park", "1", "seat_state.driver", "0"), true));
        check("cold-boot uninitialized BCM (seat_state=15) ignored", false,
                pdt.shouldTrigger(state("hv.ready", "0", "charging", "1", "gear.park", "1", "seat_state.driver", "15"), true));
        check("remote Bluelink while locked/dark screen ignored until owner wakes screen", false,
                pdt.shouldTrigger(state("hv.ready", "0", "charging", "1", "gear.park", "1", "seat_state.driver", "8"), false));
        check("plugged-in active charging cabin session triggers once screen wakes", true,
                pdt.shouldTrigger(state("hv.ready", "0", "charging", "1", "gear.park", "1", "seat_state.driver", "2"), true));
        pdt.markCompleted();
        check("pressing Display Off mid-session does not reset completed cabin session", false,
                pdt.shouldTrigger(state("hv.ready", "0", "charging", "1", "gear.park", "1", "seat_state.driver", "8"), false));
        check("waking display in same plugged-in session does not double-fire", false,
                pdt.shouldTrigger(state("hv.ready", "0", "charging", "1", "gear.park", "1", "seat_state.driver", "8"), true));
        check("unplugging directly into EV_RDY=1 in same session does not double-fire", false,
                pdt.shouldTrigger(state("hv.ready", "1", "charging", "0", "gear.park", "1", "seat_state.driver", "8"), true));
        pdt.onPowerOff();
        check("plugged-in session after target SOC reached (charging=0, IG2 on) triggers", true,
                pdt.shouldTrigger(state("hv.ready", "0", "charging", "0", "gear.park", "1", "seat_state.driver", "2"), true));

        // 9. Closed-loop command verification rejects cold-boot "-", "0", "15", and "2"
        ComfortPolicy.Action wheelOn = new ComfortPolicy.Action("wheel_heat", "on", "");
        check("wheel_heat unconfirmed on cold-boot '-'", false, ComfortPolicy.isActionConfirmed(wheelOn, state("wheel_heat", "-")));
        check("wheel_heat unconfirmed on '0'", false, ComfortPolicy.isActionConfirmed(wheelOn, state("wheel_heat", "0")));
        check("wheel_heat confirmed on '1'", true, ComfortPolicy.isActionConfirmed(wheelOn, state("wheel_heat", "1")));

        ComfortPolicy.Action driverHigh = new ComfortPolicy.Action("seat_heat", "driver", "high");
        check("seat_heat unconfirmed on cold-boot '-'", false, ComfortPolicy.isActionConfirmed(driverHigh, state("seat_state.driver", "-")));
        check("seat_heat unconfirmed on cold-boot '0'", false, ComfortPolicy.isActionConfirmed(driverHigh, state("seat_state.driver", "0")));
        check("seat_heat unconfirmed on cold-boot '15'", false, ComfortPolicy.isActionConfirmed(driverHigh, state("seat_state.driver", "15")));
        check("seat_heat unconfirmed when still off ('2')", false, ComfortPolicy.isActionConfirmed(driverHigh, state("seat_state.driver", "2")));
        check("seat_heat unconfirmed when ventilating ('4')", false, ComfortPolicy.isActionConfirmed(driverHigh, state("seat_state.driver", "4")));
        check("seat_heat confirmed on BCM heat state ('8')", true, ComfortPolicy.isActionConfirmed(driverHigh, state("seat_state.driver", "8")));

        ComfortPolicy.Action driverVent = new ComfortPolicy.Action("seat_vent", "driver", "medium");
        check("seat_vent unconfirmed on '2'", false, ComfortPolicy.isActionConfirmed(driverVent, state("seat_state.driver", "2")));
        check("seat_vent confirmed on BCM vent state ('4')", true, ComfortPolicy.isActionConfirmed(driverVent, state("seat_state.driver", "4")));

        // Positive command preflight preserves other controllers and requires known off.
        check("preflight active heat at any level is satisfied", ComfortPolicy.CommandDisposition.SATISFIED,
                ComfortPolicy.commandDisposition(driverHigh, state("seat_state.driver", "6"), def, null, null));
        check("preflight conflicting ventilation is preserved even with stale heat level", ComfortPolicy.CommandDisposition.PRESERVE,
                ComfortPolicy.commandDisposition(driverHigh, state("seat_state.driver", "4", "seat_heat.driver", "3"), def, null, null));
        check("preflight conflicting heat is preserved", ComfortPolicy.CommandDisposition.PRESERVE,
                ComfortPolicy.commandDisposition(driverVent, state("seat_state.driver", "8"), def, null, null));
        check("preflight combined off permits heat", ComfortPolicy.CommandDisposition.SEND,
                ComfortPolicy.commandDisposition(driverHigh, state("seat_state.driver", "2"), def, null, null));
        check("preflight unknown seat defers", ComfortPolicy.CommandDisposition.DEFER,
                ComfortPolicy.commandDisposition(driverHigh, state("seat_state.driver", "15"), def, null, null));
        check("preflight separate zero readings permit heat", ComfortPolicy.CommandDisposition.SEND,
                ComfortPolicy.commandDisposition(driverHigh, state("seat_heat.driver", "0", "seat_vent.driver", "0"), def, null, null));
        check("preflight heating-only zero reading permits heat", ComfortPolicy.CommandDisposition.SEND,
                ComfortPolicy.commandDisposition(driverHigh, state("seat_heat.driver", "0"), def, null,
                        new OccupantSignalProbe.SeatCapabilities(0, 0, 0)));
        check("preflight binary wheel off permits on", ComfortPolicy.CommandDisposition.SEND,
                ComfortPolicy.commandDisposition(wheelOn, state("wheel_heat", "0"), def, null, null));
        check("preflight binary wheel on needs no write", ComfortPolicy.CommandDisposition.SATISFIED,
                ComfortPolicy.commandDisposition(wheelOn, state("wheel_heat", "1"), def, null, null));
        check("preflight unknown wheel defers", ComfortPolicy.CommandDisposition.DEFER,
                ComfortPolicy.commandDisposition(wheelOn, state("wheel_heat", "-"), def, null, null));
        ComfortPolicy.Action passengerHigh = new ComfortPolicy.Action("seat_heat", "passenger", "high");
        ComfortConfig occupancyRequired = new ComfortConfig(
                true, 25, 38, 50, true, 45, ComfortConfig.POLICY_MATCH, true,
                ComfortConfig.POLICY_OFF, ComfortConfig.POLICY_OFF, true, 75, 85, 95, false);
        check("preflight passenger sensor lost defers", ComfortPolicy.CommandDisposition.DEFER,
                ComfortPolicy.commandDisposition(passengerHigh, state("seat_state.passenger", "2"), occupancyRequired, null, null));
        check("preflight passenger leaves cancels pending action", ComfortPolicy.CommandDisposition.PRESERVE,
                ComfortPolicy.commandDisposition(passengerHigh, state("seat_state.passenger", "2"), occupancyRequired,
                        OccupantSignalProbe.PassengerPresence.fromRaw(1, 1, 0, 0), null));
        check("preflight confirmed passenger permits pending action", ComfortPolicy.CommandDisposition.SEND,
                ComfortPolicy.commandDisposition(passengerHigh, state("seat_state.passenger", "2"), occupancyRequired,
                        OccupantSignalProbe.PassengerPresence.fromRaw(2, 2, 0, 0), null));

        // Observed adjustment holds survive unknown telemetry and are isolated per device.
        ComfortPolicy.ClimateAdjustmentTracker adjustments = new ComfortPolicy.ClimateAdjustmentTracker();
        adjustments.observe(state("wheel_heat", "0", "seat_state.driver", "2", "seat_state.passenger", "2"), true, 1);
        check("initial off does not imply manual hold", false, adjustments.isHeld(wheelOn));
        adjustments.observe(state("wheel_heat", "1", "seat_state.driver", "8", "seat_state.passenger", "6"), true, 1);
        check("off-to-on command feedback does not imply hold", false, adjustments.isHeld(driverHigh));
        check("wheel activation alone does not imply hold", false, adjustments.isHeld(wheelOn));
        adjustments.observe(state("wheel_heat", "-", "seat_state.driver", "15"), true, 1);
        check("unknown telemetry does not hold", false, adjustments.isHeld(wheelOn));
        adjustments.observe(state("wheel_heat", "0", "seat_state.driver", "4", "seat_state.passenger", "6"), true, 1);
        check("observed wheel off creates hold", true, adjustments.isHeld(wheelOn));
        check("observed driver mode change creates heat hold", true, adjustments.isHeld(driverHigh));
        check("same driver hold also covers ventilation", true, adjustments.isHeld(driverVent));
        check("driver/wheel holds do not affect passenger", false, adjustments.isHeld(passengerHigh));
        adjustments.observe(state("seat_state.passenger", "7"), true, 1);
        check("observed level change creates passenger hold", true, adjustments.isHeld(passengerHigh));
        adjustments.observe(state("wheel_heat", "1"), true, 1);
        check("later activation does not clear drive hold", true, adjustments.isHeld(wheelOn));
        adjustments.observe(state("hv.ready", "-"), false, 0);
        adjustments.observe(state("hv.ready", "-"), false, -1);
        adjustments.observe(state("hv.ready", "-"), false, 0);
        check("interrupted power loss does not clear hold", true, adjustments.isHeld(wheelOn));
        adjustments.observe(state("hv.ready", "-"), false, 0);
        check("two confirmed off samples clear hold", false, adjustments.isHeld(wheelOn));
        check("new drive clears other device holds", false, adjustments.isHeld(driverVent));
        adjustments.observe(state("wheel_heat", "1"), true, 1);
        adjustments.observe(state("wheel_heat", "0"), true, 1);
        adjustments.reset();
        check("explicit poweroff clears hold", false, adjustments.isHeld(wheelOn));
        adjustments.observe(state("seat_heat.driver", "3"), true, 1);
        adjustments.observe(state("seat_heat.driver", "0"), true, 1);
        check("separate uncorrelated level fallback does not infer change", false, adjustments.isHeld(driverHigh));

        // Backoff applies to missing, failed and live-but-silent listeners alike.
        check("first listener registration immediately eligible", true,
                ComfortPolicy.shouldAttemptListenerRegistration(false, false, 0L, -1L, 2500L));
        check("failed registration cannot repeat next poll", false,
                ComfortPolicy.shouldAttemptListenerRegistration(false, false, 200L, 0L, 2500L));
        check("failed registration eligible at retry deadline", true,
                ComfortPolicy.shouldAttemptListenerRegistration(false, false, 2500L, 0L, 2500L));
        check("healthy listener never rotates just because interval elapsed", false,
                ComfortPolicy.shouldAttemptListenerRegistration(true, true, 90000L, 0L, 2500L));
        check("silent listener obeys ACC backoff", false,
                ComfortPolicy.shouldAttemptListenerRegistration(true, false, 2500L, 0L, 12000L));
        check("silent listener may retry at ACC deadline", true,
                ComfortPolicy.shouldAttemptListenerRegistration(true, false, 12000L, 0L, 12000L));
        check("missing listener ignores stale reading once backoff elapsed", true,
                ComfortPolicy.shouldAttemptListenerRegistration(false, true, 3000L, 0L, 2500L));

        // 10. Cold-boot transient vs permanent refusals
        check("transient: vehicle service isn't running", false,
                ComfortPolicy.isPermanentCommandRefusal("the vehicle service isn't running (yet)"));
        check("transient: car's service failed on boot", false,
                ComfortPolicy.isPermanentCommandRefusal("refused: the car's service failed (java.lang.IllegalStateException: no vrm service)"));
        check("transient: hmgapid busy code 75", false,
                ComfortPolicy.isPermanentCommandRefusal("hmgapid: code 75"));
        check("permanent: owner denied command", true,
                ComfortPolicy.isPermanentCommandRefusal("refused: the owner didn't allow wheel_heat for hmgapi-comfort"));
        check("permanent: rear seat lacks ventilation", true,
                ComfortPolicy.isPermanentCommandRefusal("refused: the rear seats have no ventilation"));

        // 11. LoopbackServer + LoopbackClient round-trip for OCCUPANCY, CABIN_STATE, SeatCapabilities & WAKE
        final Map<String, String> liveSignals = new LinkedHashMap<String, String>();
        liveSignals.put("HSCAN.getOccupancy", "2");
        liveSignals.put("SYS.getClassStatus", "2");
        liveSignals.put("HSCAN.getAsstStBltSwSta", "1");
        liveSignals.put("BCM.getIGNStatus", "true");
        liveSignals.put("DATC.isIGN3Status", "true");
        liveSignals.put("BLACKSCREEN.isBlackScreenShown", "false");
        liveSignals.put("POWER.isAvPowerOff", "false");
        liveSignals.put("POWER.isDisplayOffMode", "false");
        liveSignals.put("BCM.getDrvSeatHeatOption", "2");
        liveSignals.put("BCM.getAstSeatHeatOption", "2");
        liveSignals.put("BCM.getRLSeatHeatOption", "0");
        liveSignals.put("BCM.getRRSeatHeatOption", "0");
        liveSignals.put("PUSH.outside_temp_f", "33.5");
        liveSignals.put("PUSH.outside_temp", "0.8");
        liveSignals.put("PUSH.wheel_heat", "0");
        liveSignals.put("PUSH.datc_sentinel", "0");

        final int[] wakeCount = new int[] { 0 };
        OccupantSignalProbe.SignalSource mockSrc = new OccupantSignalProbe.SignalSource() {
            @Override
            public OccupantSignalProbe.PassengerPresence readPassengerPresence() {
                return OccupantSignalProbe.PassengerPresence.fromSignalMap(liveSignals);
            }

            @Override
            public OccupantSignalProbe.CabinState readCabinState() {
                return OccupantSignalProbe.CabinState.fromSignalMap(liveSignals);
            }

            @Override
            public int readMobisSleepingFast() {
                return OccupantSignalProbe.CabinState.fromSignalMap(liveSignals).mobisSleeping;
            }

            @Override
            public void onWake() {
                wakeCount[0]++;
            }
        };

        OccupantSignalProbe probe = new OccupantSignalProbe(mockSrc);
        OccupantSignalProbe.LoopbackServer srv = new OccupantSignalProbe.LoopbackServer(probe, 0);
        srv.start();
        try {
            int port = srv.getLocalPort();
            OccupantSignalProbe.LoopbackClient cli = new OccupantSignalProbe.LoopbackClient(
                    port, new OccupantSignalProbe(mockSrc));
            check("loopback pingDaemon succeeds", true, cli.pingDaemon());
            OccupantSignalProbe.PassengerPresence loopOcc = cli.queryPassengerPresence();
            check("loopback OCCUPANCY query reports available & occupied",
                    "true/true/2/2/1",
                    loopOcc.available + "/" + loopOcc.occupied + "/"
                            + loopOcc.hscanOccupancy + "/" + loopOcc.sysClassStatus + "/" + loopOcc.asstBelt);
            OccupantSignalProbe.CabinState loopCabin = cli.queryCabinState();
            check("loopback CABIN_STATE query reports push temp, wheel, ign, avAwake, mobisSleeping & seatCaps",
                    "33.5/0.8/0/1/1/1/0/false/vent=0,rl=0,rr=0",
                    loopCabin.outsideTempF + "/" + loopCabin.outsideTempC + "/" + loopCabin.wheelHeat
                            + "/" + loopCabin.ignOn + "/" + loopCabin.ign3On
                            + "/" + loopCabin.avAwake + "/" + loopCabin.mobisSleeping
                            + "/" + loopCabin.datcSentinel + "/" + loopCabin.seatCaps.summary());
            cli.notifyWake();
            check("loopback WAKE triggers source.onWake()", 1, wakeCount[0]);
        } finally {
            srv.stop();
        }

        // 15. hmgapid MAX_ARGS (16) vehicle batch chunking invariant
        String[] sixteenKeys = {
            "hv.ready", "gear.park", "charging", "outside_temp_f", "outside_temp", "wheel_heat",
            "seat_heat.driver", "seat_heat.passenger", "seat_heat.rear_left", "seat_heat.rear_right",
            "seat_vent.driver", "seat_vent.passenger",
            "seat_state.driver", "seat_state.passenger", "seat_state.rear_left", "seat_state.rear_right"
        };
        List<String[]> batches = ComfortPolicy.chunkVehicleKeys(sixteenKeys, ComfortPolicy.MAX_VEHICLE_BATCH_KEYS);
        check("16 vehicle keys split into 2 batches of 8", 2, batches.size());
        check("batch 0 has 8 keys (argc=9 <= 16)", 8, batches.get(0).length);
        check("batch 1 has 8 keys (argc=9 <= 16)", 8, batches.get(1).length);
        boolean allUnderMaxArgs = true;
        int totalChunked = 0;
        for (int i = 0; i < batches.size(); i++) {
            totalChunked += batches.get(i).length;
            if (1 + batches.get(i).length > 16) allUnderMaxArgs = false;
        }
        check("all vehicle IPC batches satisfy argc <= 16", true, allUnderMaxArgs && totalChunked == 16);

        // 16. PassengerPresence classification across Ioniq 5 empirical states & wire codec
        OccupantSignalProbe.PassengerPresence preCan = OccupantSignalProbe.PassengerPresence.fromRaw(0, 0, 0, 0);
        check("pre-CAN (0,0,0,0) unavailable & unoccupied", "false/false", preCan.available + "/" + preCan.occupied);
        OccupantSignalProbe.PassengerPresence invalidCan = OccupantSignalProbe.PassengerPresence.fromRaw(15, 255, -1, 0);
        check("invalid CAN (15,255,-1,0) unavailable & unoccupied", "false/false",
                invalidCan.available + "/" + invalidCan.occupied);
        OccupantSignalProbe.PassengerPresence soloEmpty = OccupantSignalProbe.PassengerPresence.fromRaw(1, 1, 0, 0);
        check("solo empty (1,1,0,0) available & unoccupied", "true/false",
                soloEmpty.available + "/" + soloEmpty.occupied);
        OccupantSignalProbe.PassengerPresence childCrs = OccupantSignalProbe.PassengerPresence.fromRaw(1, 3, 0, 0);
        check("ODS child CRS (1,3,0,0) available & unoccupied (never heats CRS)", "true/false",
                childCrs.available + "/" + childCrs.occupied);
        OccupantSignalProbe.PassengerPresence seatedUnbuckled = OccupantSignalProbe.PassengerPresence.fromRaw(2, 2, 0, 0);
        check("adult seated unbuckled (2,2,0,0) available & occupied", "true/true",
                seatedUnbuckled.available + "/" + seatedUnbuckled.occupied);
        OccupantSignalProbe.PassengerPresence seatedBuckled = OccupantSignalProbe.PassengerPresence.fromRaw(2, 2, 1, 0);
        check("adult seated buckled (2,2,1,0) available & occupied", "true/true",
                seatedBuckled.available + "/" + seatedBuckled.occupied);
        OccupantSignalProbe.PassengerPresence beltOnly = OccupantSignalProbe.PassengerPresence.fromRaw(1, 1, 1, 0);
        check("passenger belt buckled (1,1,1,0) available & occupied", "true/true",
                beltOnly.available + "/" + beltOnly.occupied);
        OccupantSignalProbe.PassengerPresence decoded =
                OccupantSignalProbe.PassengerPresence.decode(seatedBuckled.encode());
        check("PassengerPresence encode/decode round-trip", seatedBuckled.encode(), decoded.encode());

        // 17. Automatic passenger occupancy gating on startup climate (heat & vent)
        ComfortConfig autoPass = new ComfortConfig(
                true, 25, 38, 50, true, 45,
                ComfortConfig.POLICY_MATCH, true, ComfortConfig.POLICY_OFF, ComfortConfig.POLICY_OFF,
                true, 75, 85, 95, false);
        ComfortConfig alwaysPass = new ComfortConfig(
                true, 25, 38, 50, true, 45,
                ComfortConfig.POLICY_MATCH, false, ComfortConfig.POLICY_OFF, ComfortConfig.POLICY_OFF,
                true, 75, 85, 95, false);

        ComfortPolicy.Plan soloHeat = ComfortPolicy.evaluateClimate(
                autoPass, 22.0f, state("seat_state.driver", "2", "seat_state.passenger", "2", "wheel_heat", "0"), soloEmpty);
        check("auto-detect skips empty passenger seat at 22 F",
                "seat_heat driver high | wheel_heat on", actions(soloHeat.actions));
        check("auto-detect summary notes passenger empty", true, soloHeat.summary.contains("passenger empty"));

        ComfortPolicy.Plan occHeat = ComfortPolicy.evaluateClimate(
                autoPass, 22.0f, state("seat_state.driver", "2", "seat_state.passenger", "2", "wheel_heat", "0"), seatedUnbuckled);
        check("auto-detect warms occupied passenger seat at 22 F",
                "seat_heat driver high | seat_heat passenger high | wheel_heat on", actions(occHeat.actions));

        ComfortPolicy.Plan soloVent = ComfortPolicy.evaluateClimate(
                autoPass, 90.0f, state("seat_state.driver", "2", "seat_state.passenger", "2"), soloEmpty);
        check("auto-detect skips empty passenger ventilation at 90 F",
                "seat_vent driver medium", actions(soloVent.actions));

        ComfortPolicy.Plan occVent = ComfortPolicy.evaluateClimate(
                autoPass, 90.0f, state("seat_state.driver", "2", "seat_state.passenger", "2"), seatedBuckled);
        check("auto-detect cools occupied passenger seat at 90 F",
                "seat_vent driver medium | seat_vent passenger medium", actions(occVent.actions));

        ComfortPolicy.Plan fallbackHeat = ComfortPolicy.evaluateClimate(
                autoPass, 22.0f, state("seat_state.driver", "2", "seat_state.passenger", "2", "wheel_heat", "0"),
                OccupantSignalProbe.PassengerPresence.UNAVAILABLE);
        check("unavailable occupancy defers passenger heat but preserves driver and wheel",
                "seat_heat driver high | wheel_heat on", actions(fallbackHeat.actions));
        check("unknown occupancy is reported distinctly", true,
                fallbackHeat.summary.contains("passenger occupancy unavailable"));
        check("unavailable occupancy defers passenger ventilation",
                "seat_vent driver medium", actions(ComfortPolicy.evaluateClimate(
                        autoPass, 90.0f, state(), OccupantSignalProbe.PassengerPresence.UNAVAILABLE).actions));
        check("null occupancy also defers passenger heat",
                "seat_heat driver high | wheel_heat on", actions(ComfortPolicy.evaluateClimate(
                        autoPass, 22.0f, state("wheel_heat", "0"),
                        (OccupantSignalProbe.PassengerPresence) null).actions));
        check("metric unknown occupancy defers passenger ventilation",
                "seat_vent driver medium", actions(ComfortPolicy.evaluateClimate(
                        autoPass, state("outside_temp", "30.0"),
                        OccupantSignalProbe.PassengerPresence.UNAVAILABLE,
                        OccupantSignalProbe.SeatCapabilities.ALL_EQUIPPED, true).actions));
        check("occupancy disabled preserves unconditional passenger policy even if sensor unknown",
                "seat_heat driver high | seat_heat passenger high | wheel_heat on",
                actions(ComfortPolicy.evaluateClimate(alwaysPass, 22.0f, state("wheel_heat", "0"),
                        OccupantSignalProbe.PassengerPresence.UNAVAILABLE).actions));

        ComfortPolicy.Plan forcedHeat = ComfortPolicy.evaluateClimate(
                alwaysPass, 22.0f, state("seat_state.driver", "2", "seat_state.passenger", "2", "wheel_heat", "0"), soloEmpty);
        check("passengerAutoDetect=false warms passenger even when empty",
                "seat_heat driver high | seat_heat passenger high | wheel_heat on", actions(forcedHeat.actions));

        // 18. Mid-session late passenger boarding tracker
        ComfortPolicy.PassengerBoardingTracker bt = new ComfortPolicy.PassengerBoardingTracker();
        Map<String, String> drvSession = state(
                "hv.ready", "1", "gear.park", "0", "seat_state.driver", "8", "seat_state.passenger", "2");
        bt.onSessionClimateEvaluated(autoPass, soloEmpty);
        check("brief 1-tick seat lean ignored", false,
                bt.shouldTriggerLateBoarding(autoPass, drvSession, true, seatedUnbuckled));
        check("sustained 2-tick seated passenger triggers late boarding", true,
                bt.shouldTriggerLateBoarding(autoPass, drvSession, true, seatedUnbuckled));
        ComfortPolicy.Plan boardPlan = ComfortPolicy.evaluatePassengerBoarding(
                autoPass, 24.0f, drvSession, seatedUnbuckled);
        check("late boarding plan warms passenger seat only",
                "seat_heat passenger high", actions(boardPlan.actions));
        bt.markBoardingHandled();
        check("does not re-fire while same passenger remains seated (respects manual Off)", false,
                bt.shouldTriggerLateBoarding(autoPass, drvSession, true, seatedBuckled));
        for (int i = 0; i < 5; i++) {
            check("short unseat <6 polls does not re-arm", false,
                    bt.shouldTriggerLateBoarding(autoPass, drvSession, true, soloEmpty));
        }
        check("6th empty poll re-arms tracker for next passenger", false,
                bt.shouldTriggerLateBoarding(autoPass, drvSession, true, soloEmpty));
        check("buckling belt triggers immediately on 1st tick after re-arm", true,
                bt.shouldTriggerLateBoarding(autoPass, drvSession, true, seatedBuckled));

        ComfortPolicy.PassengerBoardingTracker btSeatedStart = new ComfortPolicy.PassengerBoardingTracker();
        btSeatedStart.onSessionClimateEvaluated(autoPass, seatedUnbuckled);
        check("passenger already seated at startup does not double-fire mid-session", false,
                btSeatedStart.shouldTriggerLateBoarding(autoPass, drvSession, true, seatedBuckled));

        // An unknown initial sensor state is pending, and only consecutive reliable samples count.
        ComfortPolicy.PassengerBoardingTracker delayed = new ComfortPolicy.PassengerBoardingTracker();
        delayed.onSessionClimateEvaluated(autoPass, OccupantSignalProbe.PassengerPresence.UNAVAILABLE);
        check("unknown initial occupancy does not trigger", false,
                delayed.shouldTriggerLateBoarding(autoPass, drvSession, true,
                        OccupantSignalProbe.PassengerPresence.UNAVAILABLE));
        check("first recovered occupied sample waits", false,
                delayed.shouldTriggerLateBoarding(autoPass, drvSession, true, seatedUnbuckled));
        check("unknown sample breaks boarding debounce", false,
                delayed.shouldTriggerLateBoarding(autoPass, drvSession, true,
                        OccupantSignalProbe.PassengerPresence.UNAVAILABLE));
        check("recovered occupancy must begin consecutive count again", false,
                delayed.shouldTriggerLateBoarding(autoPass, drvSession, true, seatedUnbuckled));
        check("two confirmed occupied samples recover deferred passenger action", true,
                delayed.shouldTriggerLateBoarding(autoPass, drvSession, true, seatedUnbuckled));
        delayed.markBoardingHandled();
        for (int i = 0; i < 5; i++) {
            delayed.shouldTriggerLateBoarding(autoPass, drvSession, true, soloEmpty);
        }
        delayed.shouldTriggerLateBoarding(autoPass, drvSession, true,
                OccupantSignalProbe.PassengerPresence.UNAVAILABLE);
        delayed.shouldTriggerLateBoarding(autoPass, drvSession, true, soloEmpty);
        check("interrupted vacancy cannot re-arm an already handled passenger", false,
                delayed.shouldTriggerLateBoarding(autoPass, drvSession, true, seatedBuckled));
        ComfortPolicy.PassengerBoardingTracker activeUnknown = new ComfortPolicy.PassengerBoardingTracker();
        activeUnknown.onSessionClimateEvaluated(autoPass,
                OccupantSignalProbe.PassengerPresence.UNAVAILABLE, true);
        check("already active passenger seat with unknown sensor is preserved", false,
                activeUnknown.shouldTriggerLateBoarding(autoPass, drvSession, true, seatedBuckled));

        // 20. QuickBoot plugged-in charging: CabinState push fallback, DisplayOff vs BlackScreen, and ACC -> Ignition ON
        check("DisplayOff sets avAwake=0 without mobisSleeping=1", "0/0",
                OccupantSignalProbe.CabinState.computeAvAwake(0, 0, 1)
                        + "/" + OccupantSignalProbe.CabinState.computeMobisSleeping(0, 0));
        check("BlackScreen sets both avAwake=0 and mobisSleeping=1", "0/1",
                OccupantSignalProbe.CabinState.computeAvAwake(1, 0, 0)
                        + "/" + OccupantSignalProbe.CabinState.computeMobisSleeping(1, 0));
        check("AV awake sets avAwake=1 and mobisSleeping=0", "1/0",
                OccupantSignalProbe.CabinState.computeAvAwake(0, 0, 0)
                        + "/" + OccupantSignalProbe.CabinState.computeMobisSleeping(0, 0));

        OccupantSignalProbe.CabinState pushOn = new OccupantSignalProbe.CabinState(
                soloEmpty, "31.5", "-0.3", "1", 1, 1, 1, 0, false);
        OccupantSignalProbe.CabinState pushDecoded =
                OccupantSignalProbe.CabinState.decode(pushOn.encode());
        check("CabinState encode/decode round-trip", pushOn.encode(), pushDecoded.encode());

        Map<String, String> staleWakeHub = state(
                "hv.ready", "0", "charging", "1", "gear.park", "1",
                "outside_temp_f", "-", "outside_temp", "-", "wheel_heat", "-",
                "seat_state.driver", "2");
        Map<String, String> mergedWake = ComfortPolicy.mergeCabinFallback(staleWakeHub, pushOn);
        check("mergeCabinFallback fills missing outside_temp_f from CabinPushBridge",
                "31.5", mergedWake.get("outside_temp_f"));
        check("mergeCabinFallback fills missing outside_temp C from CabinPushBridge",
                "-0.3", mergedWake.get("outside_temp"));
        check("mergeCabinFallback fills missing wheel_heat from CabinPushBridge",
                "1", mergedWake.get("wheel_heat"));

        Map<String, String> liveHub = state(
                "outside_temp_f", "29.0", "outside_temp", "-1.7", "wheel_heat", "0");
        Map<String, String> preservedHub = ComfortPolicy.mergeCabinFallback(liveHub, pushOn);
        check("mergeCabinFallback preserves non-empty HMG-API hub readings",
                "29.0/-1.7/0",
                preservedHub.get("outside_temp_f") + "/"
                        + preservedHub.get("outside_temp") + "/"
                        + preservedHub.get("wheel_heat"));

        OccupantSignalProbe.CabinState accSentinelCabin = new OccupantSignalProbe.CabinState(
                soloEmpty, "-40.0", "-40.0", "0", 0, 1, 1, 0, true);
        Map<String, String> mergedAcc = ComfortPolicy.mergeCabinFallback(staleWakeHub, accSentinelCabin);
        check("mergeCabinFallback rejects -40.0 F DATC sentinel while still filling wheel_heat",
                "-/0", mergedAcc.get("outside_temp_f") + "/" + mergedAcc.get("wheel_heat"));

        ComfortPolicy.DriveTracker qbChargeDt = new ComfortPolicy.DriveTracker();
        Map<String, String> pluggedAcc = state(
                "hv.ready", "0", "charging", "1", "gear.park", "1", "seat_state.driver", "0");
        check("plugged-in ACC standby detected when charging in Park with ignOn=0", true,
                ComfortPolicy.isPluggedInAccStandby(pluggedAcc, true, 0));
        check("plugged-in ACC standby does NOT trigger heaters while IG2 off", false,
                qbChargeDt.shouldTrigger(pluggedAcc, true, 0));
        check("pressing Start -> Ignition ON (ignOn=1) while charging immediately triggers climate", true,
                qbChargeDt.shouldTrigger(pluggedAcc, true, 1));
        check("isPluggedInAccStandby clears as soon as ignOn=1", false,
                ComfortPolicy.isPluggedInAccStandby(pluggedAcc, true, 1));
        qbChargeDt.markCompleted();
        check("same plugged-in Ignition ON session does not re-fire", false,
                qbChargeDt.shouldTrigger(state(
                        "hv.ready", "0", "charging", "1", "gear.park", "1", "seat_state.driver", "8"), true, 1));
        qbChargeDt.shouldTrigger(pluggedAcc, false, 0);
        qbChargeDt.shouldTrigger(pluggedAcc, false, 0);
        check("turning off Ignition while remaining plugged in re-arms for next wake", true,
                qbChargeDt.shouldTrigger(pluggedAcc, true, 1));

        // 21. Optional seat hardware auto-detection (BCM/USM SeatCapabilities) & policy gating
        OccupantSignalProbe.SeatCapabilities preCanCaps =
                OccupantSignalProbe.SeatCapabilities.fromRawOptions(0, 0, 0, 0);
        check("pre-CAN (0,0,0,0) remains UNKNOWN so controls never hide prematurely",
                "vent=-,rl=-,rr=-/true/true",
                preCanCaps.summary() + "/" + preCanCaps.isFrontVentSupported() + "/"
                        + preCanCaps.hasAnyRearHeatSupported());

        OccupantSignalProbe.SeatCapabilities sentinelCaps =
                OccupantSignalProbe.SeatCapabilities.fromRawOptions(255, -1, 0, 0);
        check("sentinel (255,-1,0,0) remains UNKNOWN",
                OccupantSignalProbe.SeatCapabilities.UNKNOWN, sentinelCaps);

        OccupantSignalProbe.SeatCapabilities ioniq5SelCaps =
                OccupantSignalProbe.SeatCapabilities.fromRawOptions(2, 2, 0, 0);
        check("Ioniq 5 SEL (2,2,0,0) detects no front vent & no rear heaters",
                "vent=0,rl=0,rr=0/false/false",
                ioniq5SelCaps.summary() + "/" + ioniq5SelCaps.isFrontVentSupported() + "/"
                        + ioniq5SelCaps.hasAnyRearHeatSupported());

        OccupantSignalProbe.SeatCapabilities ev6GtLineCaps =
                OccupantSignalProbe.SeatCapabilities.fromRawOptions(6, 6, 1, 1);
        check("EV6 GT-Line / Ioniq 5 Limited (6,6,1,1) detects front vent & 2-step rear heaters",
                "vent=1,rl=1,rr=1/true/true",
                ev6GtLineCaps.summary() + "/" + ev6GtLineCaps.isFrontVentSupported() + "/"
                        + ev6GtLineCaps.hasAnyRearHeatSupported());

        OccupantSignalProbe.SeatCapabilities usmFallbackCaps =
                OccupantSignalProbe.SeatCapabilities.fromSignalMap(state(
                        "BCM.getDrvSeatHeatOption", "-1",
                        "USM.getFrontSeatHeat_DrvOption", "2",
                        "BCM.getAstSeatHeatOption", "0",
                        "USM.getFrontSeatHeat_AstOption", "2",
                        "BCM.getRLSeatHeatOption", "0",
                        "BCM.getRRSeatHeatOption", "0"));
        check("USM option fallback resolves front heater-only & absent rear heaters",
                ioniq5SelCaps, usmFallbackCaps);

        check("mergeKnown preserves cached capabilities across pre-CAN UNKNOWN reads",
                ioniq5SelCaps, ioniq5SelCaps.mergeKnown(OccupantSignalProbe.SeatCapabilities.UNKNOWN));

        OccupantSignalProbe.CabinState cabinWithCaps = new OccupantSignalProbe.CabinState(
                soloEmpty, "34.0", "1.1", "0", 1, 1, 1, 0, false, ioniq5SelCaps);
        OccupantSignalProbe.CabinState cabinCapsDecoded =
                OccupantSignalProbe.CabinState.decode(cabinWithCaps.encode());
        check("CabinState 10-field encode/decode preserves SeatCapabilities",
                ioniq5SelCaps, cabinCapsDecoded.seatCaps);

        String legacy9Field = soloEmpty.encode() + "\t34.0\t1.1\t0\t1\t1\t1\t0\t0";
        check("CabinState 9-field legacy decode defaults seatCaps to UNKNOWN",
                OccupantSignalProbe.SeatCapabilities.UNKNOWN,
                OccupantSignalProbe.CabinState.decode(legacy9Field).seatCaps);

        ComfortPolicy.Plan noVentSummer = ComfortPolicy.evaluateClimate(
                fam, 88.0f, state("seat_state.driver", "2", "seat_state.passenger", "2"),
                seatedBuckled, ioniq5SelCaps);
        check("evaluateClimate skips seat_vent at 88 F when frontVent is absent",
                "", actions(noVentSummer.actions));

        ComfortPolicy.Plan noRearWinter = ComfortPolicy.evaluateClimate(
                fam, 20.0f, state("seat_state.driver", "2", "seat_state.passenger", "2", "wheel_heat", "0"),
                seatedBuckled, ioniq5SelCaps);
        check("evaluateClimate skips rear_left & rear_right seat_heat when rear heaters are absent",
                "seat_heat driver high | seat_heat passenger high | wheel_heat on",
                actions(noRearWinter.actions));

        ComfortPolicy.Plan noVentBoarding = ComfortPolicy.evaluatePassengerBoarding(
                autoPass, 88.0f, state("seat_state.passenger", "2"), seatedBuckled, ioniq5SelCaps);
        check("evaluatePassengerBoarding skips seat_vent when frontVent is absent",
                "", actions(noVentBoarding.actions));

        ComfortPolicy.Plan okHeatBoarding = ComfortPolicy.evaluatePassengerBoarding(
                autoPass, 24.0f, state("seat_state.passenger", "2"), seatedBuckled, ioniq5SelCaps);
        check("evaluatePassengerBoarding still warms front passenger in winter when frontVent is absent",
                "seat_heat passenger high", actions(okHeatBoarding.actions));

        // 22. 1 F temperature threshold steppers & bidirectional tier cascading
        check("threshold +1 F increments heatHighF by 1", 26, def.withAdjustedThreshold(0, 1).heatHighF);
        check("threshold -1 F decrements heatHighF by 1", 24, def.withAdjustedThreshold(0, -1).heatHighF);
        check("threshold +1 F increments wheelF by 1", 46, def.withAdjustedThreshold(3, 1).wheelF);
        check("threshold -1 F decrements ventLowF by 1", 74, def.withAdjustedThreshold(4, -1).ventLowF);

        ComfortConfig tiedCold = new ComfortConfig(
                true, 38, 38, 50, true, 45,
                ComfortConfig.POLICY_OFF, true, ComfortConfig.POLICY_OFF, ComfortConfig.POLICY_OFF,
                true, 75, 85, 95, false);
        ComfortConfig pushedUp = tiedCold.withAdjustedThreshold(0, 1);
        check("raising heatHighF past heatMedF cascades heatMedF up by 1 F",
                "39/39", pushedUp.heatHighF + "/" + pushedUp.heatMedF);
        ComfortConfig pushedDown = tiedCold.withAdjustedThreshold(1, -1);
        check("lowering heatMedF below heatHighF cascades heatHighF down by 1 F",
                "37/37", pushedDown.heatHighF + "/" + pushedDown.heatMedF);

        ComfortConfig tightGap = new ComfortConfig(
                true, 25, 38, 70, true, 45,
                ComfortConfig.POLICY_OFF, true, ComfortConfig.POLICY_OFF, ComfortConfig.POLICY_OFF,
                true, 75, 85, 95, false);
        ComfortConfig gapUp = tightGap.withAdjustedThreshold(2, 1);
        check("raising heatLowF into 5 F comfort buffer cascades ventLowF up by 1 F",
                "71/76", gapUp.heatLowF + "/" + gapUp.ventLowF);
        ComfortConfig gapDown = tightGap.withAdjustedThreshold(4, -1);
        check("lowering ventLowF into 5 F comfort buffer cascades heatLowF down by 1 F",
                "69/74", gapDown.heatLowF + "/" + gapDown.ventLowF);

        // 23. Metric (C) temperature reading, vehicle unit detection, steppers & direct C evaluation
        check("validAmbientC rejects -40.0 C pre-CAN wake sentinel",
                false, ComfortPolicy.validAmbientC(-40.0f));
        check("validAmbientC rejects 87.5 / 123.9 / 255 CAN sentinels",
                false, ComfortPolicy.validAmbientC(87.5f)
                        || ComfortPolicy.validAmbientC(123.9f)
                        || ComfortPolicy.validAmbientC(255.0f));
        check("validAmbientC accepts 0.0 C, -18.5 C, and 24.5 C",
                true, ComfortPolicy.validAmbientC(0.0f)
                        && ComfortPolicy.validAmbientC(-18.5f)
                        && ComfortPolicy.validAmbientC(24.5f));
        check("parseAmbientC rejects '-' and '-40' and parses '4.5'",
                "true/true/4.5",
                Float.isNaN(ComfortPolicy.parseAmbientC("-")) + "/"
                        + Float.isNaN(ComfortPolicy.parseAmbientC("-40")) + "/"
                        + ComfortPolicy.formatTenths(ComfortPolicy.parseAmbientC("4.5")));

        // Metric car where HMG-API outside_temp_f holds sentinel 255 while outside_temp is valid 4.0 C
        Map<String, String> metricHubOnly = ComfortPolicy.mergeCabinFallback(
                state("outside_temp_f", "255", "outside_temp", "4.0", "wheel_heat", "0"),
                OccupantSignalProbe.CabinState.UNAVAILABLE);
        check("mergeCabinFallback converts valid outside_temp (4.0 C) when outside_temp_f is 255",
                "39.2/4.0",
                metricHubOnly.get("outside_temp_f") + "/" + metricHubOnly.get("outside_temp"));

        // Metric car on unpatched HMG-API where both hub keys are stuck at '-' and CabinPushBridge provides C+F
        OccupantSignalProbe.CabinState metricPushCabin = new OccupantSignalProbe.CabinState(
                soloEmpty, "39.2", "4.0", "0", 1, 1, 1, 0, false,
                OccupantSignalProbe.SeatCapabilities.ALL_EQUIPPED,
                OccupantSignalProbe.TEMP_UNIT_C);
        Map<String, String> metricBridgeFallback = ComfortPolicy.mergeCabinFallback(
                state("outside_temp_f", "-", "outside_temp", "-", "wheel_heat", "-"),
                metricPushCabin);
        check("mergeCabinFallback populates both C and F from CabinPushBridge when hub is '-'",
                "39.2/4.0/0",
                metricBridgeFallback.get("outside_temp_f") + "/"
                        + metricBridgeFallback.get("outside_temp") + "/"
                        + metricBridgeFallback.get("wheel_heat"));

        // Mismatched unpopulated 0.0 F alongside 20.0 C on a Metric vehicle
        OccupantSignalProbe.CabinState metricUnitOnly = new OccupantSignalProbe.CabinState(
                soloEmpty, "-", "-", "0", 1, 1, 1, 0, false,
                OccupantSignalProbe.SeatCapabilities.ALL_EQUIPPED,
                OccupantSignalProbe.TEMP_UNIT_C);
        Map<String, String> fixedMismatch = ComfortPolicy.mergeCabinFallback(
                state("outside_temp_f", "0.0", "outside_temp", "20.0"),
                metricUnitOnly);
        check("mergeCabinFallback resolves mismatched 0.0 F vs 20.0 C using vehicle Metric unit",
                "68/20.0",
                fixedMismatch.get("outside_temp_f") + "/" + fixedMismatch.get("outside_temp"));

        check("formatAmbientDisplay formats tenths in Metric and whole degrees in Imperial",
                "18.5°C / 65°F",
                ComfortPolicy.formatAmbientDisplay(state("outside_temp", "18.5"), true)
                        + " / "
                        + ComfortPolicy.formatAmbientDisplay(state("outside_temp", "18.5"), false));

        // CabinState.resolveTempUnit & 11-field wire compatibility
        check("resolveTempUnit detects Metric (USM=0, km=0, DATC=1)",
                OccupantSignalProbe.TEMP_UNIT_C,
                OccupantSignalProbe.CabinState.resolveTempUnit(0, 0, 1, 0, 0, 0));
        check("resolveTempUnit detects Imperial (USM=1, mi=1, DATC=2)",
                OccupantSignalProbe.TEMP_UNIT_F,
                OccupantSignalProbe.CabinState.resolveTempUnit(1, 1, 2, 1, 1, 1));
        check("resolveTempUnit supports Metric C paired with miles (UK/Canada)",
                OccupantSignalProbe.TEMP_UNIT_C,
                OccupantSignalProbe.CabinState.resolveTempUnit(0, 1, 0, -1, -1, -1));
        check("resolveTempUnit falls back to DATC=1 (C) when USM returns 250 unsupported",
                OccupantSignalProbe.TEMP_UNIT_C,
                OccupantSignalProbe.CabinState.resolveTempUnit(250, 0, 1, -1, -1, -1));
        check("resolveTempUnit guards pre-CAN USM=0 when DATC=2 confirms Fahrenheit",
                OccupantSignalProbe.TEMP_UNIT_F,
                OccupantSignalProbe.CabinState.resolveTempUnit(0, -1, 2, -1, -1, -1));

        OccupantSignalProbe.CabinState decoded11 =
                OccupantSignalProbe.CabinState.decode(metricPushCabin.encode());
        check("CabinState 11-field encode/decode preserves TEMP_UNIT_C",
                OccupantSignalProbe.TEMP_UNIT_C, decoded11.tempUnit);
        String legacy10Field = soloEmpty.encode() + "\t34.0\t1.1\t0\t1\t1\t1\t0\t0\t1,1,1";
        check("CabinState 10-field legacy decode defaults tempUnit to TEMP_UNIT_UNKNOWN",
                OccupantSignalProbe.TEMP_UNIT_UNKNOWN,
                OccupantSignalProbe.CabinState.decode(legacy10Field).tempUnit);

        // ComfortConfig Metric defaults, 1 C steppers, 3 C comfort buffer, and custom C preservation
        check("ComfortConfig defaults derive clean Metric C tiers (-4/3/10, wheel 7, vent 24/29/35)",
                "-4/3/10/7/24/29/35",
                def.heatHighC + "/" + def.heatMedC + "/" + def.heatLowC + "/" + def.wheelC + "/"
                        + def.ventLowC + "/" + def.ventMedC + "/" + def.ventHighC);
        ComfortConfig metricStepUp = def.withAdjustedThreshold(1, 1, true);
        check("Metric threshold +1 C increments heatMedC to 4 C",
                4, metricStepUp.heatMedC);
        check("withClimateEnabled preserves custom Metric heatMedC=4 C",
                4, metricStepUp.withClimateEnabled(true).heatMedC);

        ComfortConfig metricTightGap = def
                .withAdjustedThreshold(2, 11, true); // 10 + 11 = 21 C vs ventLowC = 24 C (3 C gap)
        ComfortConfig metricGapPush = metricTightGap.withAdjustedThreshold(2, 1, true);
        check("Metric raising heatLowC into 3 C comfort buffer cascades ventLowC up by 1 C",
                "22/25", metricGapPush.heatLowC + "/" + metricGapPush.ventLowC);

        // Direct Metric (C) evaluation in ComfortPolicy (no F-rounding drift)
        ComfortPolicy.Plan metricWinter = ComfortPolicy.evaluateClimate(
                metricStepUp,
                state("outside_temp", "4.0", "outside_temp_f", "39.2",
                        "seat_state.driver", "2", "wheel_heat", "0"),
                soloEmpty,
                OccupantSignalProbe.SeatCapabilities.ALL_EQUIPPED,
                true);
        check("Metric evaluateClimate at 4.0 C with heatMedC=4 triggers medium heat + wheel without F drift",
                "seat_heat driver medium | wheel_heat on",
                actions(metricWinter.actions));
        check("Metric evaluateClimate formats summary in °C",
                true, metricWinter.summary.startsWith("4°C:"));

        ComfortPolicy.Plan metricDeepFreeze = ComfortPolicy.evaluateClimate(
                def,
                state("outside_temp", "-4.5", "seat_state.driver", "2", "wheel_heat", "0"),
                soloEmpty,
                OccupantSignalProbe.SeatCapabilities.ALL_EQUIPPED,
                true);
        check("Metric evaluateClimate at -4.5 C triggers high heat + wheel and formats tenths",
                "true:seat_heat driver high | wheel_heat on",
                metricDeepFreeze.summary.startsWith("-4.5°C:") + ":" + actions(metricDeepFreeze.actions));

        ComfortPolicy.Plan metricSummer = ComfortPolicy.evaluateClimate(
                autoPass,
                state("outside_temp", "30.0", "seat_state.driver", "2", "seat_state.passenger", "2"),
                soloEmpty,
                OccupantSignalProbe.SeatCapabilities.ALL_EQUIPPED,
                true);
        check("Metric evaluateClimate at 30.0 C triggers driver vent medium while solo",
                "seat_vent driver medium", actions(metricSummer.actions));

        ComfortPolicy.Plan metricBoarding = ComfortPolicy.evaluatePassengerBoarding(
                autoPass,
                state("outside_temp", "30.0", "seat_state.passenger", "2"),
                seatedBuckled,
                OccupantSignalProbe.SeatCapabilities.ALL_EQUIPPED,
                true);
        check("Metric evaluatePassengerBoarding at 30.0 C cools late-boarding passenger with °C summary",
                "Passenger detected (30°C): passenger vent medium -> seat_vent passenger medium",
                metricBoarding.summary + " -> " + actions(metricBoarding.actions));

        // 24. Cold-boot projection runway, silent dark-standby gating, /proc/net/tcp & public state.json
        check("Silent standby: Bluelink Remote Climate (pwrSt=6, mobisSleeping=1, ignOn=1) stays silent during unattended remote climate",
                true, ComfortPolicy.isSilentParkedStandby(6, 1, 1));
        check("Silent standby: Micom OFF with sleeping screen stays silent",
                true, ComfortPolicy.isSilentParkedStandby(2, 1, 0));
        check("Silent standby: Micom PREPARING_OFF with sleeping screen stays silent",
                true, ComfortPolicy.isSilentParkedStandby(7, 1, 0));
        check("Silent standby: pressing Start after Remote Climate (pwrSt=0, mobisSleeping=0, ignOn=1) wakes immediately",
                false, ComfortPolicy.isSilentParkedStandby(0, 0, 1));
        check("Silent standby: active drive with Radio/AV-Off (pwrSt=0, mobisSleeping=1, ignOn=1) stays active",
                false, ComfortPolicy.isSilentParkedStandby(0, 1, 1));
        check("Silent standby: active gasoline drive (ignOn=1) with unknown Micom status and dark screen stays active",
                false, ComfortPolicy.isSilentParkedStandby(-1, 1, 1));
        check("Silent standby: awake screen with unknown Micom status allows telemetry, not unconditional climate commands",
                false, ComfortPolicy.isSilentParkedStandby(-1, 0, 0));
        check("Silent standby: Mobis BlackScreen/AV-Off (mobisSleeping=1, ignOn=0) is silent",
                true, ComfortPolicy.isSilentParkedStandby(1, 1, 0));
        check("Silent standby: Micom DELAY_MODE (6) with unknown screen (-1) is silent",
                true, ComfortPolicy.isSilentParkedStandby(6, -1, 0));
        check("Silent standby: Micom DELAY_MODE (6) with confirmed awake screen (0) allows cabin polling",
                false, ComfortPolicy.isSilentParkedStandby(6, 0, 0));
        check("Silent standby: normal driver entry (power=1, mobisSleeping=0, ignOn=0) is active",
                false, ComfortPolicy.isSilentParkedStandby(1, 0, 0));

        check("Cold-boot runway: waits while < 12 s and no projection/UI",
                false, ComfortPolicy.isColdBootRunwayReady(15_000L, 10_000L, ComfortPolicy.COLD_BOOT_RUNWAY_MS, false, false));
        check("Cold-boot runway: ready at >= 12 s even without phone",
                true, ComfortPolicy.isColdBootRunwayReady(22_000L, 10_000L, ComfortPolicy.COLD_BOOT_RUNWAY_MS, false, false));
        check("Cold-boot runway: ready immediately when AA/CarPlay TCP is connected",
                true, ComfortPolicy.isColdBootRunwayReady(12_000L, 10_000L, ComfortPolicy.COLD_BOOT_RUNWAY_MS, true, false));
        check("Cold-boot runway: ready immediately when Comfort UI is opened",
                true, ComfortPolicy.isColdBootRunwayReady(11_000L, 10_000L, ComfortPolicy.COLD_BOOT_RUNWAY_MS, false, true));

        String tcpListenAndLoopback =
                "  sl  local_address rem_address   st tx_queue rx_queue tr tm->when retrnsmt\n"
                + "   0: 0100007F:8BE5 0100007F:C350 01 00000000:00000000 00:00000000 00000000\n"
                + "   1: 012BA8C0:149D 00000000:0000 0A 00000000:00000000 00:00000000 00000000\n";
        check("/proc/net/tcp: loopback ESTABLISHED and 192.168.43.1 LISTEN (0A) do not count as projection",
                false, ComfortPolicy.isProjectionTcpEstablished(tcpListenAndLoopback));
        String tcpAaEst = tcpListenAndLoopback
                + "   2: 012BA8C0:149D 142BA8C0:D431 01 00000000:00000000 00:00000000 00000000\n";
        check("/proc/net/tcp: 192.168.43.1 ESTABLISHED (01) detects Wireless AA session",
                true, ComfortPolicy.isProjectionTcpEstablished(tcpAaEst));
        String tcpCpIpv6 =
                "  sl  local_address                         remote_address                        st\n"
                + "   0: 0000000000000000FFFF00000131A8C0:1B58 0000000000000000FFFF00000A31A8C0:C001 01\n";
        check("/proc/net/tcp6: IPv4-mapped 192.168.49.1 ESTABLISHED detects Wireless CarPlay session",
                true, ComfortPolicy.isProjectionTcpEstablished(tcpCpIpv6));

        String pubEnabled = "{\"mods\":{\"other\":{\"enabled\":false},\"hmgapi-comfort\":{\"enabled\":true,\"settings\":{\"note\":\"a}b\"}}}}";
        String pubDisabled = "{\"mods\":{\"other\":{\"enabled\":true},\"hmgapi-comfort\":{\"settings\":{\"note\":\"{x}\"},\"enabled\": false}}}";
        check("Public state.json: enabled=true is not disabled",
                false, ComfortPolicy.isModDisabledInPublicState(pubEnabled, "hmgapi-comfort"));
        check("Public state.json: enabled=false after nested settings braces is detected",
                true, ComfortPolicy.isModDisabledInPublicState(pubDisabled, "hmgapi-comfort"));

        OccupantSignalProbe plainProbe = new OccupantSignalProbe(new OccupantSignalProbe.SignalSource() {
            @Override public OccupantSignalProbe.PassengerPresence readPassengerPresence() { return soloEmpty; }
            @Override public OccupantSignalProbe.CabinState readCabinState() { return OccupantSignalProbe.CabinState.UNAVAILABLE; }
            @Override public int readMobisSleepingFast() { return 0; }
            @Override public void onWake() {}
        });
        check("Plain SignalSource defaults readPowerStatusFast/readIgnStatusFast to -1",
                "-1/-1", plainProbe.readPowerStatusFast() + "/" + plainProbe.readIgnStatusFast());

        OccupantSignalProbe standbyProbe = new OccupantSignalProbe(new OccupantSignalProbe.StandbySignalSource() {
            @Override public OccupantSignalProbe.PassengerPresence readPassengerPresence() { return soloEmpty; }
            @Override public OccupantSignalProbe.CabinState readCabinState() { return OccupantSignalProbe.CabinState.UNAVAILABLE; }
            @Override public int readMobisSleepingFast() { return 1; }
            @Override public int readPowerStatusFast() { return 6; }
            @Override public int readIgnStatusFast() { return 0; }
            @Override public void onWake() {}
        });
        check("StandbySignalSource exposes power=6 and ign=0",
                "6/0/1",
                standbyProbe.readPowerStatusFast() + "/"
                        + standbyProbe.readIgnStatusFast() + "/"
                        + standbyProbe.readMobisSleepingFast());
        try {
            OccupantSignalProbe.LoopbackServer hbSrv = new OccupantSignalProbe.LoopbackServer(standbyProbe, 0);
            hbSrv.start();
            try {
                check("LoopbackServer.msSinceLastClient starts at Long.MAX_VALUE",
                        Long.MAX_VALUE, hbSrv.msSinceLastClient());
                OccupantSignalProbe.LoopbackClient hbCli =
                        new OccupantSignalProbe.LoopbackClient(hbSrv.getLocalPort(), plainProbe);
                hbCli.queryCabinState();
                check("LoopbackServer.msSinceLastClient updates on client query",
                        true, hbSrv.msSinceLastClient() < 5000L);
            } finally {
                hbSrv.stop();
            }
        } catch (Exception e) {
            check("LoopbackServer msSinceLastClient test threw no exception", "none", e.toString());
        }

        // 25. SettingsSyncGuard: rapid +/- stepper debouncing & stale public/state.json race protection
        ComfortPolicy.SettingsSyncGuard guard = new ComfortPolicy.SettingsSyncGuard();
        check("SettingsSyncGuard: initial mtime=1000 is detected as changed",
                true, guard.hasPublicStateMtimeChanged(1000L));
        guard.recordPublicStateMtime(1000L);
        check("SettingsSyncGuard: unchanged mtime=1000 is not re-read",
                false, guard.hasPublicStateMtimeChanged(1000L));

        ComfortConfig step1 = def.withAdjustedThreshold(1, 1, false);  // 38 -> 39 F
        ComfortConfig step2 = step1.withAdjustedThreshold(1, 1, false); // 39 -> 40 F
        ComfortConfig step3 = step2.withAdjustedThreshold(1, 1, false); // 40 -> 41 F
        long s1 = guard.onLocalEdit(step1, 1_000L);
        long s2 = guard.onLocalEdit(step2, 1_100L);
        long s3 = guard.onLocalEdit(step3, 1_200L);
        check("SettingsSyncGuard: rapid taps increment monotonic configSeq (1,2,3)",
                "1/2/3", s1 + "/" + s2 + "/" + s3);
        check("SettingsSyncGuard: debounce holds save until 250 ms after final tap",
                null, guard.takeDueSave(1_350L));
        check("SettingsSyncGuard: blocks stale public/state.json and direct reads while debounce pending",
                "false/false/true",
                guard.canApplyPublicStateSettings(1_350L, s3)
                        + "/" + guard.canApplyDirectSettings(s3)
                        + "/" + guard.isSettlingLocalSave(1_350L));

        ComfortConfig due = guard.takeDueSave(1_450L);
        check("SettingsSyncGuard: coalesces 3 rapid taps into single 41 F save",
                41, due == null ? -1 : due.heatMedF);
        check("SettingsSyncGuard: blocks reads while save RPC is in flight",
                "false/false",
                guard.canApplyPublicStateSettings(1_460L, s3) + "/" + guard.canApplyDirectSettings(s3));

        guard.onSaveFinished(1_480L);
        check("SettingsSyncGuard: blocks lagging publish-state state.json during 4 s settle window",
                "false/true",
                guard.canApplyPublicStateSettings(2_500L, s3) + "/" + guard.isSettlingLocalSave(2_500L));
        check("SettingsSyncGuard: rejects direct settings RPC that started before a newer tap",
                false, guard.canApplyDirectSettings(s2));
        check("SettingsSyncGuard: allows direct settings RPC matching latest seq after save finishes",
                true, guard.canApplyDirectSettings(s3));
        check("SettingsSyncGuard: accepts external public/state.json once 4 s settle window expires",
                "true/false",
                guard.canApplyPublicStateSettings(5_500L, s3) + "/" + guard.isSettlingLocalSave(5_500L));

        guard.onLocalEdit(step1, 6_000L);
        guard.requestImmediateFlush(6_020L);
        check("SettingsSyncGuard: onPause immediate flush makes pending save due immediately",
                0L, guard.msUntilNextSave(6_020L));

        // Watchdog configuration and scheduling.
        ComfortConfig wc = def.withWatchdog(true, 5);
        check("watchdog defaults off at five minutes", "false/5", def.watchdogEnabled + "/" + def.watchdogMinutes);
        check("watchdog min clamp", 1, wc.withWatchdog(true, -1).watchdogMinutes);
        check("watchdog max clamp", 10, wc.withWatchdog(true, 99).watchdogMinutes);
        ComfortConfig copied = wc.withWatchdog(true, 7).withWheelEnabled(false)
                .withAdjustedThreshold(0, 1, true).withAdjustedThreshold(4, 1, false).withDefaultThresholds();
        check("watchdog survives UI copies", "true/7", copied.watchdogEnabled + "/" + copied.watchdogMinutes);
        ComfortPolicy.TemperatureWatchdog tw = new ComfortPolicy.TemperatureWatchdog();
        Map<String,String> t60 = state("outside_temp_f", "60");
        Map<String,String> t49 = state("outside_temp_f", "49");
        tw.seed(1000L, wc, false, t60);
        check("watchdog not due before five minutes", null, tw.check(300999L, wc, false, t49, true));
        check("inactive cabin does not check", null, tw.check(301000L, wc, false, t49, false));
        ComfortPolicy.TemperatureWatchdog.Check firstCheck = tw.check(301000L, wc, false, t49, true);
        check("changed temperature due", true, firstCheck != null && firstCheck.changed && firstCheck.previousTemp == 60f);
        check("invalid temperature does not evaluate", null, tw.check(601000L, wc, false, state(), true));
        ComfortPolicy.TemperatureWatchdog.Check sameCheck = tw.check(901000L, wc, false, t49, true);
        check("unchanged after invalid skips", true, sameCheck != null && !sameCheck.changed);
        check("disabled watchdog never checks", null, tw.check(1201000L, def, false, t60, true));
        check("re-enabled watchdog arms", null, tw.check(1201000L, wc, false, t60, true));
        check("interval adjustment rearms", null, tw.check(1261000L, wc.withWatchdog(true, 1), false, t49, true));
        ComfortPolicy.TemperatureWatchdog.Check dueCheck = tw.check(1321000L, wc.withWatchdog(true, 1), false, t49, true);
        check("one minute interval works", true, dueCheck != null && dueCheck.changed);
        ComfortPolicy.TemperatureWatchdog.Check unitCheck = tw.check(1381000L, wc.withWatchdog(true, 1), true, state("outside_temp", "9"), true);
        check("unit change invalidates prior temperature", true, unitCheck != null && unitCheck.changed && Float.isNaN(unitCheck.previousTemp));
        Map<String,String> coldActive=state("outside_temp_f","23","seat_state.driver","8","wheel_heat","1");
        check("changed temperature matching targets no writes","",actions(ComfortPolicy.evaluateWatchdog(wc,coldActive,soloEmpty,null,false,24f).actions));
        check("unchanged temperature skips even mismatched state","",actions(ComfortPolicy.evaluateWatchdog(wc,state("outside_temp_f","23","seat_state.driver","2","wheel_heat","0"),soloEmpty,null,false,23f).actions));
        check("crossing threshold activates low heat","seat_heat driver low",actions(ComfortPolicy.evaluateWatchdog(wc,state("outside_temp_f","49","seat_state.driver","2","wheel_heat","0"),soloEmpty,null,false,60f).actions));
        check("wheel threshold only if seat matches","wheel_heat on",actions(ComfortPolicy.evaluateWatchdog(wc,state("outside_temp_f","44","seat_state.driver","6","wheel_heat","0"),soloEmpty,null,false,46f).actions));
        check("neutral turns active heat and wheel off","seat_heat driver off | wheel_heat off",actions(ComfortPolicy.evaluateWatchdog(wc,state("outside_temp_f","60","seat_state.driver","8","wheel_heat","1"),soloEmpty,null,false,20f).actions));
        check("active opposite mode changes to target","seat_heat driver low",actions(ComfortPolicy.evaluateWatchdog(wc,state("outside_temp_f","49","seat_state.driver","4","wheel_heat","0"),soloEmpty,null,false,60f).actions));
        check("changed heat level exact","seat_heat driver medium",actions(ComfortPolicy.evaluateWatchdog(wc,state("outside_temp_f","30","seat_state.driver","8","wheel_heat","1"),soloEmpty,null,false,20f).actions));
        check("changed temp same band restores target","seat_heat driver low",actions(ComfortPolicy.evaluateWatchdog(wc,state("outside_temp_f","48","seat_state.driver","2","wheel_heat","0"),soloEmpty,null,false,49f).actions));
        check("disabled watchdog sends no writes","",actions(ComfortPolicy.evaluateWatchdog(def,coldActive,soloEmpty,null,false,60f).actions));
        check("watchdog exact off verification",ComfortPolicy.CommandDisposition.SATISFIED,ComfortPolicy.watchdogDisposition(new ComfortPolicy.Action("seat_heat","driver","off"),state("outside_temp_f","60","seat_state.driver","2"),wc,soloEmpty,null,false));
        check("watchdog refuses stale off target",ComfortPolicy.CommandDisposition.PRESERVE,ComfortPolicy.watchdogDisposition(new ComfortPolicy.Action("seat_heat","driver","off"),state("outside_temp_f","20","seat_state.driver","2"),wc,soloEmpty,null,false));
        check("watchdog unknown state defers",ComfortPolicy.CommandDisposition.DEFER,ComfortPolicy.watchdogDisposition(new ComfortPolicy.Action("seat_heat","driver","low"),state("outside_temp_f","49","seat_state.driver","15"),wc,soloEmpty,null,false));
        Map<String,String> manuallyVented=state("outside_temp_f","38","seat_state.driver","5","wheel_heat","1","seat_state.passenger","2");
        ComfortConfig regular=def.withWatchdog(true,1);
        ComfortConfig enforce=regular.withWatchdogOverride(true);
        ComfortPolicy.TemperatureWatchdog enforcement=new ComfortPolicy.TemperatureWatchdog();
        enforcement.seed(1000L,enforce,false,manuallyVented);
        check("override not due early", null, enforcement.check(60999L,enforce,false,manuallyVented,true));
        ComfortPolicy.TemperatureWatchdog.Check forced=enforcement.check(61000L,enforce,false,manuallyVented,true);
        check("override evaluates at unchanged 38F", true, forced!=null&&!forced.changed&&forced.evaluate);
        check("override restores medium heat from manual vent", "seat_heat driver medium", actions(ComfortPolicy.evaluateWatchdog(enforce,manuallyVented,soloEmpty,null,false,38f).actions));
        check("normal mode leaves manual vent alone", "", actions(ComfortPolicy.evaluateWatchdog(regular,manuallyVented,soloEmpty,null,false,38f).actions));
        check("override still requires watchdog enabled", "", actions(ComfortPolicy.evaluateWatchdog(enforce.withWatchdog(false,1),manuallyVented,soloEmpty,null,false,38f).actions));
        check("override still requires master climate enabled", "", actions(ComfortPolicy.evaluateWatchdog(enforce.withClimateEnabled(false),manuallyVented,soloEmpty,null,false,38f).actions));
        check("override requires valid ambient", "", actions(ComfortPolicy.evaluateWatchdog(enforce,state("outside_temp_f","-40","seat_state.driver","5"),soloEmpty,null,false,38f).actions));
        check("override still respects inactive session", null, enforcement.check(121000L,enforce,false,manuallyVented,false));
        check("matched targets never resend", "", actions(ComfortPolicy.evaluateWatchdog(enforce,state("outside_temp_f","38","seat_state.driver","7","wheel_heat","1"),soloEmpty,null,false,38f).actions));
        check("override respects disabled passenger and wheel", "seat_heat driver medium", actions(ComfortPolicy.evaluateWatchdog(enforce.withWheelEnabled(false),state("outside_temp_f","38","seat_state.driver","5","seat_state.passenger","8","wheel_heat","0"),soloEmpty,null,false,38f).actions));
        ComfortPolicy.TemperatureWatchdog.Check backToNormal=enforcement.check(121000L,regular,false,manuallyVented,true);
        check("turning override off does not trigger unchanged reading", true, backToNormal!=null&&!backToNormal.evaluate);
        // Initial command recovery is independent of the optional temperature watchdog.
        ComfortPolicy.InitialRecovery recovery = new ComfortPolicy.InitialRecovery();
        long recoveryGeneration = recovery.begin(1000L, def, false);
        List<ComfortPolicy.Action> unresolved = java.util.Collections.singletonList(driverHigh);
        recovery.update(recoveryGeneration, unresolved);
        check("startup recovery queues only unresolved actions", true, recovery.isPending());
        check("startup recovery does not run before interval", 0, recovery.take(15999L, def, false, true).size());
        check("startup recovery works with watchdog disabled", 1, recovery.take(16000L, def, false, true).size());
        check("recovery dequeue prevents duplicate dispatch", 0, recovery.take(16000L, def, false, true).size());
        for (int n = 2; n <= 5; n++) {
            recovery.update(recoveryGeneration, unresolved);
            check("recovery round " + n, 1, recovery.take(1000L + n * 15000L, def, false, true).size());
        }
        recovery.update(recoveryGeneration, unresolved);
        check("sixth recovery round is not allowed", 0, recovery.take(91000L, def, false, true).size());
        long expired = recovery.begin(1000L, def, false);
        recovery.update(expired, unresolved);
        check("recovery expires at two minutes", 0, recovery.take(121000L, def, false, true).size());
        long cancelled = recovery.begin(1000L, def, false);
        recovery.update(cancelled, unresolved);
        check("inactive cabin cancels recovery", 0, recovery.take(16000L, def, false, false).size());
        recovery.update(cancelled, unresolved);
        check("old generation cannot resurrect cancelled recovery", false, recovery.isPending());
        long changedCfg = recovery.begin(1000L, def, false);
        recovery.update(changedCfg, unresolved);
        check("settings replacement cancels recovery", 0, recovery.take(16000L, def.withWheelEnabled(false), false, true).size());
        long changedUnit = recovery.begin(1000L, def, false);
        recovery.update(changedUnit, unresolved);
        check("unit change cancels recovery", 0, recovery.take(16000L, def, true, true).size());
        // A display-only sleep is not a new drive; dark activation still requires an established session.
        Map<String, String> darkIce = state("hv.ready", "-", "gear.park", "0");
        check("dark ignition alone cannot initiate climate", false,
                ComfortPolicy.isContinuingClimateSession(darkIce, false, 1, false));
        check("completed gasoline drive continues with display off", true,
                ComfortPolicy.isContinuingClimateSession(darkIce, false, 1, true));
        check("unknown ignition cannot continue dark gasoline drive", false,
                ComfortPolicy.isContinuingClimateSession(darkIce, false, -1, true));
        check("off ignition cannot continue dark gasoline drive", false,
                ComfortPolicy.isContinuingClimateSession(darkIce, false, 0, true));
        ComfortPolicy.DriveTracker sessionGuard = new ComfortPolicy.DriveTracker();
        long staleSession = sessionGuard.generation();
        sessionGuard.onPowerOff();
        check("poweroff invalidates in-flight session", false, sessionGuard.isCurrent(staleSession));
        check("cancelled startup cannot mark new drive complete", false, sessionGuard.markCompleted(staleSession));
        check("cancelled startup leaves drive incomplete", false, sessionGuard.isCompleted());
        long liveSession = sessionGuard.generation();
        check("current startup can complete", true, sessionGuard.markCompleted(liveSession));
        sessionGuard.onSuspendCheck(100L);
        sessionGuard.onSuspendCheck(3200L);
        check("suspend invalidates old session", false, sessionGuard.isCurrent(liveSession));
        long wokeSession = sessionGuard.generation();
        sessionGuard.onWakeSeqCheck(1L);
        sessionGuard.onWakeSeqCheck(2L);
        check("wake sequence invalidates old session", false, sessionGuard.isCurrent(wokeSession));
        // Native UI presentation: unknown is distinct from off, combined BCM wins,
        // wheel has one binary state, no contradictory fallback levels.
        check("UI missing seat is unknown", "Unknown", CabinDisplay.seat(state(),"driver",true).label(false));
        check("UI combined off wins over stale heat", "Off", CabinDisplay.seat(state("seat_state.driver","2","seat_heat.driver","3"),"driver",true).label(false));
        check("UI combined high heat", "Heating 3", CabinDisplay.seat(state("seat_state.driver","8"),"driver",true).label(false));
        check("UI combined low ventilation", "Ventilation 1", CabinDisplay.seat(state("seat_state.driver","3"),"driver",true).label(false));
        check("UI conflicting fallback levels unknown", "Unknown", CabinDisplay.seat(state("seat_heat.driver","2","seat_vent.driver","1"),"driver",true).label(false));
        check("UI fallback zero levels off", "Off", CabinDisplay.seat(state("seat_heat.driver","0","seat_vent.driver","0"),"driver",true).label(false));
        check("UI heat-only seat off", "Off", CabinDisplay.seat(state("seat_heat.rear_left","0"),"rear_left",false).label(false));
        check("UI unsupported vent not displayed", "Unknown", CabinDisplay.seat(state("seat_state.driver","5"),"driver",false).label(false));
        check("UI wheel unavailable", "Unknown", CabinDisplay.wheel(state()).label(true));
        check("UI wheel off", "Off", CabinDisplay.wheel(state("wheel_heat","0")).label(true));
        check("UI wheel on binary", "On", CabinDisplay.wheel(state("wheel_heat","1")).label(true));
        check("UI wheel invalid raw not a stage", "Unknown", CabinDisplay.wheel(state("wheel_heat","3")).label(true));
        check("UI Fahrenheit bound disables plus", false, CabinDisplay.canStep(def.withAdjustedThreshold(0,100,false),0,1,false));
        check("UI Celsius bound disables minus", false, CabinDisplay.canStep(def.withAdjustedThreshold(3,-100,true),3,-1,true));
        check("UI normal threshold can step", true, CabinDisplay.canStep(def,0,1,false));
        // Watchdog readout tracks scheduled evaluations rather than startup seeding.
        ComfortPolicy.TemperatureWatchdog diagnostics = new ComfortPolicy.TemperatureWatchdog();
        ComfortConfig wdConfig = def.withWatchdog(true,1);
        diagnostics.seed(1000L,wdConfig,false,state("outside_temp_f","60"));
        check("watchdog diagnostic seed is not an evaluation", -1L, diagnostics.status().lastEvaluation);
        check("watchdog diagnostic next due", 61000L, diagnostics.status().nextDue);
        diagnostics.check(61000L,wdConfig,false,state(),true);
        check("watchdog diagnostic invalid sample time", 61000L, diagnostics.status().lastEvaluation);
        check("watchdog diagnostic invalid sample result", "Outside temperature unavailable", diagnostics.status().result);
        diagnostics.check(121000L,wdConfig,false,state("outside_temp_f","60"),true);
        check("watchdog diagnostic unchanged result", "Temperature unchanged", diagnostics.status().result);
        ComfortPolicy.TemperatureWatchdog.Check diagnosticCheck = diagnostics.check(181000L,wdConfig,false,state("outside_temp_f","49"),true);
        check("watchdog diagnostic evaluating", "Evaluating changed temperature", diagnostics.status().result);
        diagnostics.complete(diagnosticCheck,"No changed eligible targets");
        check("watchdog diagnostic completion", "No changed eligible targets", diagnostics.status().result);
        ComfortPolicy.TemperatureWatchdog.Check staleDiagnostic = diagnostics.check(241000L,wdConfig,false,state("outside_temp_f","44"),true);
        diagnostics.reset();
        diagnostics.complete(staleDiagnostic,"Stale result");
        check("watchdog diagnostic reset rejects old completion", "No scheduled check yet", diagnostics.status().result);
        check("watchdog diagnostic reset clears timestamp", -1L, diagnostics.status().lastEvaluation);
        // Fixed spectrum: labels and marker follow thresholds, band geometry does not.
        int[] spectrumDefaults = CabinDisplay.spectrumThresholds(def,false);
        check("spectrum six Fahrenheit labels", "[25, 38, 50, 75, 85, 95]", java.util.Arrays.toString(spectrumDefaults));
        check("spectrum six Celsius labels", "[-4, 3, 10, 24, 29, 35]", java.util.Arrays.toString(CabinDisplay.spectrumThresholds(def,true)));
        for(int i=0;i<6;i++){
            check("spectrum default boundary "+i, true, Math.abs(CabinDisplay.spectrumPosition(def,spectrumDefaults[i],false,true)-CabinDisplay.spectrumBoundary(i+1))<0.00001f);
        }
        check("spectrum neutral midpoint", true, Math.abs(CabinDisplay.spectrumPosition(def,62.5f,false,true)-0.5f)<0.00001f);
        ComfortConfig shiftedSpectrum=def.withAdjustedThreshold(0,10,false).withAdjustedThreshold(1,5,false).withAdjustedThreshold(2,5,false);
        check("spectrum label changes with threshold", 35, CabinDisplay.spectrumThresholds(shiftedSpectrum,false)[0]);
        check("spectrum moved threshold retains fixed boundary", true, Math.abs(CabinDisplay.spectrumPosition(shiftedSpectrum,35f,false,true)-1f/7f)<0.00001f);
        check("spectrum same ambient moves when thresholds change", true, CabinDisplay.spectrumPosition(shiftedSpectrum,25f,false,true)<CabinDisplay.spectrumPosition(def,25f,false,true));
        check("spectrum settings toggles do not affect mapping", true, CabinDisplay.spectrumPosition(def.withClimateEnabled(false).withVentEnabled(false),62.5f,false,true)==CabinDisplay.spectrumPosition(def,62.5f,false,true));
        check("spectrum Celsius neutral midpoint", true, Math.abs(CabinDisplay.spectrumPosition(def,17f,true,true)-0.5f)<0.00001f);
        check("spectrum clamps cold extreme", true, CabinDisplay.spectrumPosition(def,-100f,false,true)==0f);
        check("spectrum clamps warm extreme", true, CabinDisplay.spectrumPosition(def,200f,false,true)==1f);
        check("spectrum unknown marker absent", true, Float.isNaN(CabinDisplay.spectrumPosition(def,Float.NaN,false,true)));
        check("spectrum heat-only keeps heating boundary", true, Math.abs(CabinDisplay.spectrumPosition(def,50f,false,false)-3f/7f)<0.00001f);
        check("spectrum heat-only ignores vent settings", true, CabinDisplay.spectrumPosition(def,90f,false,false)==CabinDisplay.spectrumPosition(def.withAdjustedThreshold(6,20,false),90f,false,false));
        ComfortConfig tiedHeat=def.withAdjustedThreshold(0,100,false);
        int[] tiedHeatLabels=CabinDisplay.spectrumThresholds(tiedHeat,false);
        check("spectrum tied heating boundary uses high precedence", true, tiedHeatLabels[0]==tiedHeatLabels[1] && Math.abs(CabinDisplay.spectrumPosition(tiedHeat,tiedHeatLabels[0],false,true)-1f/7f)<0.00001f);
        ComfortConfig tiedVent=def.withAdjustedThreshold(4,100,false);
        int[] tiedVentLabels=CabinDisplay.spectrumThresholds(tiedVent,false);
        check("spectrum tied ventilation boundary uses high precedence", true, tiedVentLabels[3]==tiedVentLabels[5] && Math.abs(CabinDisplay.spectrumPosition(tiedVent,tiedVentLabels[3],false,true)-6f/7f)<0.00001f);
        System.exit(fail);
    }
}
