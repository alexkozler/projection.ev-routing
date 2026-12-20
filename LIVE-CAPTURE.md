# Live CarPlay EV capture (2026-12-19)

Direct-cable capture of Apple Maps and `Iap2ServerApp` / `com.daudio.app.dipo` on the head unit
(`192.168.2.28:5555`, Android 4.4.2, build `CVEV.USA.0000.V015.012.260507`).

This is the first capture on a direct USB cable to the iPhone. Earlier sessions on this date went
through an aftermarket wireless CarPlay adapter and are not equivalent.

## Setup

- iPhone direct to the head unit over USB, wired CarPlay.
- Head unit identity as seen by `Iap2Service`:
  - `Carplay Device Attached (000081500005246E3E02401C)`
  - `iap2 mDeviceName iPhone`
  - `bt iap2 down 5` -> `bt iap2 up 1`
  - `dumpsys usb`: `Current Functions: carplay_connected`, `Kernel state: CONFIGURED`,
    `Kernel function list: iap2,ncm`
- The previously used wireless adapter appeared as `5080181a01089c5a` / `Cp1-3102`; it is not
  the device in this capture.
- Head unit on home Wi-Fi so adb stays available while CarPlay runs over USB.
- Apple Maps destination: Spec's, 5 mi route, route guidance active.

## Capture files and commands

Persistent append-only files on the head unit:

- `/data/local/tmp/ev-archive-main.log`
- `/data/local/tmp/ev-archive-events.log`

Main capture command:

```sh
adb logcat -b main -v threadtime \
  -s EPP iAP2 CarPlay_ PhoneProjection Iap2Service DipoService Vrm
```

Event-buffer capture command:

```sh
adb logcat -b events -v time
```

The event buffer is sparse enough to retain connection history; the stock main log ring is only
1 MB (~1 minute on this unit), so the append-only file is the long-term record. `[EV Routing]`
contains both per-5-second `CarPlayEV native_send=` samples and per-second
`CarPlayEV next stop:` route-guidance samples.

## Observed direct-cable timeline

Head-unit local time (CST, UTC-6).

| Time | Direction | Observed line/signal | Meaning |
|---|---|---|---|
| 20:43:27.320 | iPhone -> head unit | `Iap2Service: Carplay Device Attached (000081500005246E3E02401C)` | Direct iPhone USB attach (not `Cp1-3102`) |
| 20:43:27.330 | head unit | `Iap2Service: onSendDisconnected component 5` | Previous wireless iAP2 component ended |
| 20:43:27.390 | head unit/iPhone | `bt iap2 up 1` | Wired iAP2 component 1 up |
| 20:43:28.130 | iPhone -> head unit | `Iap2Service: addStartNotiMsg noti 15` | Phone requested vehicle status updates (0xA100 `StartVehicleStatusUpdates`); `AppProvider` starts its worker |
| 20:43:28.140 | head unit -> iPhone | `EPP: [EV Routing] CarPlayEV native_send=0 soc_e3=88000 ...` | First `VehicleStatusUpdate` send succeeded (`iAP2ControlSessionSendCmd` returned 0) |
| 20:43:28.160 | iPhone -> head unit | `Iap2Service: iap2 mDeviceName iPhone` | Device identification |
| 20:43:29.220 | iPhone -> head unit | `Iap2Service: Iap2SvcStartRouteGuidanceUpdate` | Phone started route guidance; mod includes preconditioning capability params 4/5 |
| 20:43:29.480 | iPhone -> head unit | `EPP: [EV Routing] CarPlayEV next stop: type 0 0 W, arrival 66953 Wh` | `RouteGuidanceUpdate` params 22/23/24: stop type 0, no DC charger, arrival energy 66953 Wh |
| 20:43:33.140 | head unit -> iPhone | `CarPlayEV native_send=0 soc_e3=87500 range_km=304 current_wh=67725 ...` | Live sample changed (BMS reported 87.5%); send still accepted |
| 20:43:38.150 | head unit -> iPhone | `... soc_e3=87500 range_km=303 ... full_range_km=346 ...` | Range updated to 303 km / 346 km full |
| 20:44:11.980 | iPhone -> head unit | `CarPlay_: onRouteGuidanceUpdate => mDestinationName Spec’s`, `mTimeRemaingToDestination 600`, `mDistanceRemaing 8089`, `mSourceName Apple Maps` | Stock route-guidance fields decoded from `RouteGuidanceUpdate` |
| 20:44:23.980 | iPhone -> head unit | `CarPlayEV next stop: type 0 0 W, arrival 66567 Wh` | Arrival energy recalculated from 66953 -> 66567 Wh |
| 20:46:08.590 | head unit -> iPhone | `CarPlayEV native_send=0 soc_e3=87500 range_km=303 ... warning=0 live=1` | Continuous 5 s cadence, still no FSM error |

The capture was still running when this document was written; later events are in the same archive
files. No `iAP2FSM` error line appeared in the direct-cable segment above.

## Message flow

### Phone -> head unit

| Signal | iAP2 / service meaning | Observed log | Direction of data |
|---|---|---|---|
| `addStartNotiMsg noti 15` | `StartVehicleStatusUpdates` (0xA100) | `Iap2Service` `noti 15`; `AppProvider` `what==15` -> `begin()` | Phone asks head unit to send EV status |
| `Iap2SvcStartRouteGuidanceUpdate` | Start route guidance; mod adds void params 4 and 5 so Apple sends preconditioning data | `Iap2SvcStartRouteGuidanceUpdate` | Phone starts route |
| `CarPlay_ ... onRouteGuidanceUpdate` / `EPP ... next stop:` | `RouteGuidanceUpdate` (`Iap2HandleNoti what=0x78`) | Stock fields destination/ETA/distance; `rg.c` reads params 22-26 | Phone -> head unit route data and next-stop EV data |
| `Iap2SvcStopRouteGuidanceUpdate` | Stop route guidance | `Iap2SvcStopRouteGuidanceUpdate` | Phone ends route; observed at 20:28:37 in the earlier adapter-path session, not yet on the direct-cable session |

`RouteGuidanceUpdate` parameters read by `native/lib/rg.c`:

- `22 StopType` u8: 0 unclassified, 1 charge station, 2 charging uncertain, 3 charging expected
- `23 ChargingStationInfoList`: sub 0 ConnectorType, sub 1 Voltage, sub 2 Power W
- `24 ArrivalBatteryLevel` u32 Wh (25/26 ignored)

Observed in this capture: `type 0`, no charger, `arrival 66953 -> 66567 Wh`.

### Head unit -> phone

`VehicleStatusUpdate` (0xA101) built by `native/lib/bridge_core.c` / `ev_extension.c` and sent
through stock `iAP2ControlSessionSendCmd`. The mod owns these parameters:

| Param | Meaning | Observed value |
|---|---|---|
| 3 | Range, km (u16) | 303 |
| 6 | RangeWarning (bool) | false (`warning=0`) |
| 11 | RangeElectric, km (u16; the mod changes stock Boolean type to Uint16) | 303 |
| 15 | RangeWarningElectric (bool) | false (`warning=0`) |
| 21 | MinBatteryChargeWh (u32) | 0 |
| 22 | CurrentBatteryChargeWh (u32) | 67725 |
| 23 | MaxBatteryChargeWh (u32) | 77400 |
| 24 | DisplayedBatteryPercentage e3 (u32) | 87500 = 87.5% |
| 26 | Charging contract JSON string | `charging_model=12582922` (internal model IDs in the EPP log) |
| 27 | Consumption contract JSON string | `consumption_model=12582921` |
| 30 | MaxRangeElectric, km (u16) | 346 |

Send result `native_send=0` means the stock send call accepted the command. It is **not** proof the
phone consumed it; earlier stale sessions showed `native_send=0` alongside `iAP2FSM` errors. On
this direct-cable session there are no `iAP2FSM` errors and Apple Maps updates its route/arrival
energy.

## Observed stock log quirk

During iAP2 connection setup this head unit prints:

```text
Iap2Service: iAP2UsedVehicleStatus is set to 1 ,but the all parameter does not used
Iap2Service: Vehicle status feature does not work.
```

It appears on the working direct-cable session too (20:43:27) and does not prevent `noti 15`,
`native_send=0`, or Apple Maps updates. Treat it as a stock feature-check log, not evidence that
the EV status path is broken.

## Limits of this capture

- Logs record semantic message handling, not raw iAP2 packet bytes; no wire-level dump is
  included. The field meanings come from the mod source (`native/lib/ev_extension.c`,
  `native/lib/bridge_core.c`, `native/lib/rg.c`) and the logged values.
- The direct-cable session in this document ran while parked; a drive-time capture is still
  needed to reproduce the "EV Battery Level Not Updating" alert.
- The earlier adapter sessions (`5080181a01089c5a` / `Cp1-3102`) are kept in
  `ev-archive-*` history but should not be mixed with this direct-cable baseline.
