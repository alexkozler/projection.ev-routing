# projection.ev-routing: sources and changes

E-GMP CarPlay EV Routing 0.4.3 (`egmp-carplay-ev-routing`, GPL-3.0-or-later; `LICENSE`, attributions in `NOTICE.md`).
This folder is not installed.

| Path | What it is |
|------|------------|
| `ev/` | `Ev` (the calls from the patched methods), `Mod` (log, fixed settings, the state file), `Profile` (the mod's `profile.json`, with `Profile.Tables`: consumption per model), `Precondition` (automatic battery preconditioning, shared by both phones) |
| `mod/` | The mod's classes (Java) |
| `lib/` | The source of `files/libcarplayev.so` (C; `bridge_jni.c` includes the others) |
| `porter/` | The smali pack `files/porter` is made from (not published: it holds the stock app) |

Changes to the mod: `ev/Ev.java` replaces its entry class (the patched methods call it directly) and `ev/Mod.java` its
context (`AppProvider` and `StartSession` take an `epp.ev.Mod`); the iAP bridge (`IapBridge`, `SynSessions`) is left out;
the CarPlay theme is only named while `carplay_ultra=1`.
`bin/livepatch` patches libiap2session (kind `session`) and libiap2client (kind `client`); its source is
`tools/addons/livepatch`. Besides the cave it adds two zeroed data words to libiap2session (the slots) and makes the dead
second 0x5202 entry of `iAP2CtlHandleMsgFuncList` the 0x4300 (CarPlayAvailability) entry, which calls slot 1.
`files/libcarplayev.so` finds the cave by the patched function's branch and its header (24 bytes before it, version 4), and
sets the slots: 0 its packet builder (`configure`), 1 its 0x4300 handler (`startSession`), 2 its handler of the RouteGuidanceUpdate
parameters the stock parser skips (`precondition`, `lib/rg.c`); `shutdown` clears all three. It
changes nothing else in libiap2session (no `mprotect`). The header also gives what livepatch read from the stock code: the
control session's mutex (`iAP2ControlVehicleStatusUpdatesAfterStart`) and the session handle in a session
(`iAP2SessCtrlSendPowerSourceUpdate`); kind `client` refuses a libiap2client that doesn't keep a client's session at +0x14.
No library version is required: a library without these is refused at install. `lib/` is its source: `tools/addons/native.py ev` with NDK r21e's
clang and LLD built the first `files/libcarplayev.so` byte for byte; the current one is NDK r27d's (the same code, a different layout).

## Automatic battery preconditioning (`ev/Precondition.java`, `lib/rg.c`)

Setting `ev_precondition` (default on) in `/data/nemesis/epp/settings`, read once at start like `ev_routing`; off, the app adds no
parameter and the library's slot 2 stays 0. Apple Maps sends the next stop's type, connectors and arrival charge only when the
StartRouteGuidanceUpdate says it supports preconditioning (void parameter 5, with 4): `Ev.rgCount` and `Ev.rgParams` add them for
each component, and bin/livepatch lets libiap2session take them (a 6-entry copy of its parameter table). The parser skips
parameters 22-26; the cave hands them to `rg.c` (`rgEv()` = change count, stop type, DC, power W, arrival Wh). `Ev.noti` takes
the guidance state, time and distance from the RouteGuidanceUpdate and calls `Precondition.update(stop type 2 or 3 and DC, ...)`.
`Precondition` is HMG-API's conditioning: route km and minutes, then the station event once, the route values every 5 s, the
stop as `2047, 1023, 0 0`; it is not started when the car isn't READY, the owner's setting is off or the car is already
conditioning, and gives up when the indicator isn't on in 2 minutes. Test: `tools/addons/evtest` (README there).

## Android Auto (`aa/`)

`Aa` (in HKMC_GPM) uses the same `VehicleSource`, `Profile`, `Calibration` and `ChargeCurve` as CarPlay; what is learned is one file for both
(`/data/nemesis/epp/state/ev-calibration.json`), from drives with either phone. `Calibration` learns two scales against the
car's table (`Profile.Tables`, see `ev/tables/README.md`): slow driving (45 km/h and below) and fast driving (110 km/h and
above), linear between, so easy city driving can't make the highway look cheap. CarPlay applies them to all ten values;
Android Auto takes the table at 110 km/h with the scale there. Neither goes more than 15 % below the table.

Like CarPlay, Android Auto starts from `/data/nemesis/epp/state/ev-car` (the BMS's capacity, then the engine type) until the
BMS answers after a boot (`Car.withSaved`); with no engine type from HSCAN or the file, only an EV head unit's build code makes it electric. Google Maps only takes the energy model on a connection the head unit offered it on,
so on the very first boot, before the BMS has ever answered, it comes with the next connection.

`ChargeCurve` learns the DC charging curve, in `/data/nemesis/epp/state/ev-charging.json`. It sees a session only while a
phone's maps are fed (CarPlay subscribed, or an Android Auto session), with the car parked (odometer still) and the charge
rising faster than AC (25 kW and over, up to the DC port's power plus 20 %). At each 0.5 % step a window reaches back at
least 90 s and 1 %; its power (charge added x capacity over the time) goes to the 5 % band at its middle, and a session's
value for a band is the mean of its windows there, kept only for bands it covered whole. Each band keeps its best session
(a station can only hold the car back; Maps takes the lower of the curve and the station) and is used once two sessions
have shown it. A band on the session's plateau (within 10 % of its most) and under 85 % of the profile's curve was held back
by the station (or a cold battery): its value is kept but it doesn't count, so slow stations alone never replace the curve
(checked only for the long-range IONIQ 5, IONIQ 6 and EV6, whose curve the profile is meant to be; a 160-180 kW station can
still confirm 50-70 % a little low until a faster session raises it). A change of more than the DC port
could give since the last poll (plus 0.5 %) is a bad reading and ends the session; a missing reading is skipped, and a step
after more than 15 s without a reading isn't used as a window's end (windows reach across it).
Until a band is confirmed the profile's curve goes as it is; after, the curve goes at 0, 10 ... 100 % of capacity,
unconfirmed points from the profile's curve; from the next start, to both phones. A session needs about 15-20 % of charge to
save anything (its first and last band are left out), so 0-10 % and 80-100 % mostly stay the profile's; a sharp step in the
real curve comes out smoothed over one to two bands. To start again, delete the file. `AaModel` writes it as Google's energy model: `0x8003`, then a sensor batch
with field 23. Fields used: 1 battery (2 reserve, 3 current, 4 full, Wh; 6 air density), 2 road load (1 A, 2 B, 3 C), 3.7 drive
losses, 4.1 charge power by energy, 5.4 pack losses, 7 climate power by temperature, 8.1 charging times by charger power.
Google doesn't publish the format: the numbers come from aa-proxy-rs's `ev.proto` and willemcvu/egmp-aa-ev-feat's research notes
(no code or tables from either). `bin/livepatch` kind `aa` lets the receiver library pass the sensor on.

### Automatic battery preconditioning (Android Auto)

The same `Precondition`, fed from Google Maps. `Aa.Watcher` (a thread started in `Aa.started`, ended in `Aa.stopped`) reads
projection.turn-by-turn's `epp.Nav` by reflection every 3 s: with no `epp.Nav` in the app (Turn-by-Turn not installed) it logs once that
preconditioning isn't available and does nothing. A soft link only: `projection.turn-by-turn` is not in `depends`. It needs `ev_routing`
and `ev_precondition` on (read when the session starts), not the energy model's library patch.
Each step: status 2 (inactive), or no trip for 60 s, or none yet: `Precondition.stop`; otherwise `update(charger, meters, seconds, "aa")` and
`tick()`. Session end stops it.

Where the values come from: Google Maps' NavigationState (0x8006) `destinations[0]` has an undocumented field 2 on a charger,
`{1 departure Wh, 2 charger power W, 3 planned charging seconds}` (-1 = none); a plain destination has none. nav_bridge (projection.carplay-aa's
`native/livepatch`, applied by turn-by-turn's recv kind) remembers whether it is there with a power above 50 000 W (exactly 50 kW is not
a fast charger) and sets units bit `0x10000` on each trip call (0x8007 `destination_distances[0]`: meters and seconds to the next stop).
Not bit 0x4000: `GpmNaviTBTManager.onTrip` reads `(units >> 12) & 0xf` as the stop's finish/via flag. turn-by-turn's
`GalConnectionSession$4.onNextTurnDistance` override calls `epp.Nav.trip(meters, seconds, units)` for each trip call and `onStatus` calls
`epp.Nav.status(1 active, 2 inactive, 3 rerouting)`. Test: `tools/addons/aatest` (`AaWatchTest`).

Build: `tools/addons/build.py ev aa` (the Android Auto pack: `epp.ev.Precondition` is in it too). `tools/addons/srccheck.py ev aa` checks
`files/porter` against the Java. `files/porter/ref/HKMC_GPM.res` is empty: the pack was built with a resource-less apk, as the classes
use no resource ids (srccheck rejects a `0x7f` literal).
