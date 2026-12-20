# Problem: Apple Maps says it cannot receive data from the EV (2026-12-19)

## Summary

During a drive on 2026-12-19, Apple Maps over CarPlay displayed that it could not receive data from the EV.
The vehicle was on, connected to Wi-Fi, and ADB was enabled. EV Routing (`projection.ev-routing` 1.3.2,
native `0.4.3-ioniq6.15.2`) is installed and enabled.

## Expected behavior

Apple Maps receives live battery, range, consumption and charging data from the head unit through CarPlay
and keeps EV routing available while the vehicle is on and the phone is connected.

## Observed behavior

- The diagnostic popup appeared during the drive; its exact time and wording were not captured.
- The phone was connected over wireless CarPlay during the drive. The events buffer shows iAP2 up at
  18:54:50, `DipoActivity` created/resumed at 18:54:52, and `dipo session ended` at 19:07:23 when the
  head unit joined the home Wi-Fi and stopped its SoftAP, followed by
  `dipo nemIdle(): no CarPlay session, ending DiPO and keeping Bluetooth` at 19:08.
- On the connected head unit (`192.168.2.28:5555`, Android 4.4.2, build `CVEV.USA.0000.V015.012.260507`):
  - `ev_routing` is enabled; the state file is `loaded 0.4.3-ioniq6.15.2 1797728073092`.
  - The installed patches report active: `libiap2session.so` (`session`), `libiap2client.so` (`client`),
    `libautoreceiver_infobank.so` (`aa`), and `libcarplayev.so` is present.
  - The live vehicle sample is valid and fresh: `soc_e3=89500`, `range_km=312`, `current_wh=69273`,
    `max_wh=77400`, `full_range_km=349`, `live=1`, `warning=0`, `auxiliary_w=200.0` (`live`).
  - `NativeBridge.send()` returns `0` every 5 seconds.
  - Every one of those sends is accompanied by:
    `iAP2FSM.c:281 'AccessoryFSM'(0x779101b4): No handler for event(13:) for state(7:)`.
    In the stock iAP2 state/event-name tables, state 7 is `Failed`; event 13 is `RecvACK`.
  - After the 19:07 session ended, EV Routing's worker kept sending every 5 seconds and never released or
    reset the session; the AccessoryFSM then stayed in `Failed`.
  - No phone is connected now (USB `DISCONNECTED`, no AirPlay/CarPlay session). The main log buffer only
    holds about two minutes of this head unit's noisy logs, so the drive-time failure (which occurred
    while wireless CarPlay was active and before the 19:07 teardown) is not in the current buffer.

## Suspected cause

`native_send=0` only means `iAP2ControlSessionSendCmd` accepted the command. It does not prove the packet
left the unit or that the iAP2 link is usable; the live log shows the AccessoryFSM is in `Failed` and
dropping events while sends still report success.

`AppProvider` only stops and releases its worker on listener callbacks `disconnected(component)` or
`notify(16)`. On this boot the CarPlay session ended without stopping the worker, so the subscription and
native session state remain stale after the link goes away. That stale state can also survive into a later
iAP2 session: `bridge_send` keeps its `keys`/`handles` slots until `release()` is called, and a reused
context address with a different handle returns `-11` instead of reattaching.

The stale-worker behaviour is a real defect after session teardown, but the popup happened before that
teardown while wireless CarPlay was active, so it cannot be attributed to this defect without a
drive-time log. The drive-time failure mechanism remains unproven.

## Search findings (2026-12-19)

- Upstream project `isaacwisdom/egmp-carplay-ev-routing` has an open issue #1 with the same alert:
  "EV Battery Level Not Updating - Maps is not receiving battery information from your EV." It appeared
  after about 15 minutes of driving; Maps showed 74% while the car was at 72%. The owner's reply was to
  update to the newest version because "newer versions have better lifecycle management"; the issue is
  still open with no confirmed fix.
- Upstream v0.4.3 release notes describe the 5-second status cadence as causing repeated route
  recalculation and change the send interval to 10 seconds with one-minute, 25 W-rounded auxiliary
  averaging as an experimental mitigation. This fork still sends every 5 seconds
  (`native/mod/org/egmp/carplay/ev/app/AppProvider.java:93`) and instead holds auxiliary changes for
  300 W / 5 minutes (`native/mod/org/egmp/carplay/ev/app/VehicleSource.java:171`). It also sends
  0.5% SoC steps (`soc_e3=89500`) where upstream floors SoC to whole percent.
- The 5-second cadence and missing lifecycle teardown are the two concrete differences from the
  upstream code that reported this exact Apple Maps alert. Neither is proven as the cause on this car
  without a drive-time log.

## Next steps

1. Reproduce with wireless CarPlay connected and capture both main and `events` logcat buffers through a
   drive; record the exact popup time and whether `native_send` becomes non-zero or the FSM enters
   `Failed` before the session ends.
2. Confirm which listener callback (if any) the CarPlay session end delivers and make EV Routing stop and
   release its worker on every session teardown/reconnect, not only `disconnected` / `notify(16)`.
3. Make `bridge_send` reattach or fail visibly when a context exists with a different session handle, so
   stale sessions cannot silently keep returning success.
4. Re-test Apple Maps EV routing after a wireless CarPlay disconnect/reconnect during a drive.
