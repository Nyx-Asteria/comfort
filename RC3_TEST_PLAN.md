# Comfort 2.1.0-rc.3 — K5 feedback

RC2 owner verification: install and launch succeeded under Nemesis; live
38°F, ignition and seat/wheel states displayed. Initial automation was
reported and medium driver heat / wheel on appeared. The final photo
reported "Watchdog: Command round incomplete (1 eligible target(s))".
This means a watchdog plan was attempted but did not resolve; it does not
prove the USM setter was accepted or the BCM state changed.

Changes for both distributions:
- Apply a 24 layout-unit right-end inset to settings rows and the footer
  (approx. 48 px on a 1920 px display at scale 2). No change to overview
  columns, weather/spectrum or seat/wheel tile placement.
- Make action/button labels single-line, widen the passenger policy
  controls and Run Climate Check, compact theme buttons, give status
  space for up to two lines.
- Genesis original dark charcoal and restrained copper palette, fixed
  dark mode. No OEM assets.
- Optional Override manual changes, default off. When enabled along
  with the temperature watchdog, reconcile exact eligible targets at
  each configured interval even if ambient is unchanged. The usual
  session/occupancy/equipment/temperature guards remain intact.
- Update the General status at each watchdog evaluation, including
  unchanged/no adjustment, and provide concise refusal/unconfirmed
  target detail on failed rounds. No guessed low-level vehicle write
  or cross-mode command sequence has been added.

Vehicle test, parked and fully booted:
1. Attempt native RC2-to-RC3 update using the signed USB. Same ID and
   signing keys; back up settings before update. Host test covers staged
   backup handoff; physical update has not yet been validated. If native
   update fails, send logs before attempting an explicit clean install.
2. Check all six pages at actual head-unit resolution; rightmost controls
   clear the side-panel arrow, passenger and footer button text fits in
   one line, overview seat/wheel positions unchanged. Test all themes.
3. Configure watchdog at 1 minute, override off. At stable temperature
   manually change driver heat (same mode) or turn it off; unchanged
   checks should leave it alone. Turn override on; change driver heat
   and wait for the next check. Observe configured target readback and
   status. Test a mode change separately, then wheel and passenger
   eligibility. Disable override after testing if undesired.
4. If a command is incomplete, record the General status and collect
   fresh logcat/Nemesis logs while the issue is reproducible. A confirmed
   watchdog write is still a physical vehicle validation gate.
5. Confirm disabled watchdog, ignition-off and existing startup/late
   boarding behavior remain unchanged. No fake vehicle temperatures or
   ADB setup needed for the override test.
