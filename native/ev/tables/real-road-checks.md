# Real-road checks, one EV6

Against `Tables.WH_PER_M` for `ev6-lr` (119.2, 124.9, 128.2, 136.2, 150.6, 161.8, 173.7, 197.5,
223.4, 251.3 Wh/km at 27, 45, 60, 75, 90, 100, 110, 120, 130, 140 km/h), from one 2022 Kia EV6
(US, GT-Line AWD, 77.4 kWh, firmware 260507), on its own driving. That row carries a correction
measured on this car; before it the row read 107.4, 112.5, 121.6, 136.3, 159.5, 178.4, 199.6, 227.0,
256.7, 288.9. What the correction is, and what it does not establish, is the subject of this document.

The tables exclude climate and auxiliaries, so the closest column in Kia Connect's trip report -
which splits a drive into Drivetrain, Climate, Accessories, Battery care and Regeneration - is
**Drivetrain plus Accessories**: the tables absorb the 12 V loads into their own 250 W term, and Kia
books those loads under Accessories. The checks below use Drivetrain alone, so they read a little low.
Drivetrain is net of regeneration.

## Regeneration is already inside Drivetrain

For 2026-12-09 the car's own log gives 41.7 km and 6.16 kWh from the BMS, 147.7 Wh/km. The portal
reports the same drive as two trips totalling 40.0 km and 5,681 Wh of "Electricity Used", 142.0
Wh/km. That is 4 % apart per km and 8.4 % apart in energy, and the two distances disagree by 1.7 km,
so the agreement is real but not tight.

"Used" being the sum of the five columns does not on its own fix the sign of Drivetrain: a gross
Drivetrain with Regeneration entered as a negative number sums to the same net. What fixes it is the
size - a gross Drivetrain would put the net at 58 Wh/km, which no EV6 does. So Drivetrain is net of
regeneration, as the model produces.

Drivetrain alone is still not quite the modelled quantity: the tables carry a 250 W constant plus
15 W per m/s for the 12 V loads, which Kia books under Accessories. See the header.

## Two checks

Both are aggregates over many legs. Single trips are not usable for this - see below.

| sample | average speed | Drivetrain measured | `ev6-lr` as generated | gap | after the correction |
|---|---|---|---|---|---|
| 28 Nov, nine legs, 1,687 km | 104.6 km/h driving | 163.9 Wh/km | 188.4 | **-13 %** | 167.3, **-2 %** |
| 23-27 Nov and 9 Dec, eight legs | 43-55 km/h | 128 Wh/km | 114.9 | **+11 %** | 127.5, **0 %** |

Both ends are corrected, because the difference between them is the table's and the trim's is not: the
four EV6 LR configurations in `cars.json` spread about +-10 % about the mean but **roughly uniformly
across speed**, so a configuration offset moves both scales by the same factor and cannot produce a
town-only gap. Correcting one end and not the other would be a shape nothing measured. See "The
correction now in the table" below, and the caveats for what this does not establish.

An earlier draft led with a two-leg pair - 12.43 mi of the same route in opposite directions, 114
Wh/km against 115.5, -1 % - and gave the 28 Nov gap as -9 % at 101 km/h. Both were wrong: two legs
cannot carry a check (that route's own legs run 89.7 and 139.0 Wh/km), and 1,687 km over 16.12 h of
driving is 104.6 km/h, where the distance-weighted table value is 188.4, not 181.

## Still open here

Both points are averages over real traffic. Neither is a steady-speed measurement, and EPA's cycles
supply nothing above ~96 km/h, which is where the 130 and 140 km/h points are extrapolated. Flat
local driving at a spread of steady speeds, Drivetrain against the table, is what would close it.

## Independent cross-checks

- **EVKX** (evkx.net, EV6 Long Range AWD GEN1) reports 180, 220 and 240 Wh/km at 90, 112 and 120
  km/h in its own ideal conditions. Those are totals, so they bound the table's drivetrain figures
  from above rather than test them; the shape is consistent.
- **Altitude terms.** The same 12.43 mi route driven both ways differs by about 1.3 kWh of "Used"
  (0.99 kWh of Drivetrain). Two runs in opposite directions differ by the *sum* of the two terms, not
  the difference, so 1.3 kWh implies about 110 m of elevation change across the route, and 0.99 kWh
  about 85 m. The table's terms are 6.43 Wh/m up and 5.17 down, i.e. 11.6 Wh/m for the round trip.
  Either the route's elevation change is far smaller than the ~300 m an earlier draft assumed, or the
  table's altitude terms are roughly 2.7 times too high. This check does not confirm them, and it
  cannot be settled without the route's real profile - left open rather than claimed.
- **Charging sessions.** Eight DC sessions in one week on this car averaged 69, 111 and 215 kW over
  overlapping SOC bands, entirely by station. That is the case `ChargeCurve`'s best-session rule is
  for: a mean would have learned a curve the car is not limited to.

## Sources

Measured on the car: Kia Connect's trip report (per-trip Drivetrain, Climate, Accessories, Battery
care, Regeneration and distance), the seconds-resolution BMS log the head unit writes, and the home
charger's per-session energy. EVKX is public. Nothing is taken from another project's data.

## The car's own DC taper (10 Dec)

Filtering the head unit's EV logs for `fast_charging_raw == 1` gives 8 real DC sessions, 333.9 kWh
battery-side in total, all on 27-29 Nov. No adapter, app export or network account was needed.

Best 60-second window per band, which is the closest a session comes to the car's capability:

| SoC | best 60 s | station |
|---|---|---|
| 0-10 % | 79 kW | Phillips 66 (ramp-up) |
| 10-20 % | 187 | Meridian MS |
| 20-30 % | 204 | Meridian MS |
| 30-40 % | 209 | EA 10:29 |
| 40-50 % | 209 | EA 10:29 |
| 50-60 % | 207 | EA 10:29 |
| 60-70 % | 164 | EA 10:29 |
| 70-80 % | 145 | EA 17:51 |
| 80-90 % | 112 | iONNA |
| 90-100 % | 44 | unnamed, 27 Nov |

The eight sessions, energy from the log's own battery-side column:

| SoC | minutes | kWh | average kW |
|---|---|---|---|
| 36.5 -> 92.0 | 35.7 | 40.86 | 69 |
| 32.0 -> 85.5 | 20.4 | 38.82 | 114 |
| 13.0 -> 80.0 | 18.7 | 47.32 | 152 |
| 18.0 -> 80.5 | 23.8 | 44.09 | 111 |
| 12.5 -> 63.0 | 14.7 | 34.99 | 143 |
| 21.5 -> 80.0 | 16.3 | 41.87 | 154 |
| 32.0 -> 80.5 | 15.5 | 34.66 | 134 |
| 7.0 -> 80.0 | 27.8 | 51.34 | 111 |

Single samples are not usable. The logged energy column is coarse, so the same levels recur across
sessions and across different stations, and one 5-second power figure carries roughly 50 kW of step.
One sample in 2,074 reads 251 kW and only two pass 235. Sustained 30-second peaks top out at
209-215 kW, and the owner has read 242 kW on the display.

This is the spread `ChargeCurve`'s best-session rule exists for: the same car averaged 111, 114, 134,
143, 152 and 154 kW over six sessions in three days at overlapping state of charge, and it was the
stations doing it.

## Capacity and charging efficiency, from two matched charges

The home charger's export and the EV logs overlap, so one charge can be read from both ends:

| | |
|---|---|
| charger delivered, 29 Nov 01:37 session | **52.959 kWh AC** |
| BMS energy into the pack | **45,942 Wh** |
| display SoC span | **65.0 %** |
| AC efficiency | **86.8 %** |
| exposed window | **70.7 kWh**, or 706.8 Wh/% |

45,942/65.0 is 706.8 Wh/%, not 709. And the 81 BMS-versus-SoC level pairs and the eight DC session
energies are the *same* quantity measured again, not independent checks - all three are BMS energy
against displayed charge - so they agree by construction rather than by confirmation. They also do
not agree as tightly as they look: the DC sessions average 333.95 kWh over 469.0 % of charge, 71.2
kWh, and range 69.3-73.6 kWh session by session.

**And a second matched charge disagrees.** The 10 Dec session put 31.558 kWh into the pack over a
42 % span, which is 75.1 kWh. Extrapolated linearly that puts the energy at 0 % displayed charge at
-4.5 kWh, which is impossible - so either the display is not linear in energy, or BMS energy is not
the quantity to divide by it. Either way 709 Wh/% and 70.6 kWh are not settled; the honest statement
is "roughly 70-75 kWh, depending on the session and the method".

**74 kWh is the usable figure and 77.4 kWh is the gross pack.** 77.4 kWh is Kia's long-range pack for
2022 (the 2024 facelift moved to 84 kWh). The 74000 in `Profile.java` is the Ioniq 6 base profile's
placeholder, but `forCar` reads it only to work out a scale factor and then replaces it with the
capacity the car reports over the HEV service (`BMS_EvEnergyCapa`, `Car.java:27`); the energy axis, the
5 % steps and `Tables.pick` are all built from that value. So the profile runs on whatever the car
reports, not on the template. Usable and gross are different quantities, and this document had been
using them interchangeably.

On that basis "reserve rather than degradation" is *supported but not proven*: the two measurement
windows land at 70.7 and 75.1 kWh, which bracket a usable 74, and the gap from there up to 77.4 gross
is what a top reserve would be. But the windows are themselves 4.4 kWh apart - the same size as the
effect being looked for - and a 2022 pack can also be a few percent down. The state-of-health field
this car reports reads 100 % while flipping between 76 % and 137 % on other reads, so it cannot settle
it either way. **Reading the car's own `BMS_EvEnergyCapa` settles it**, and nothing held here records
that value: the OBD export carries `Remaining energy` and the cumulative counters, but no capacity
field, because `BMS_EvEnergyCapa` comes over the HEV service rather than as a polled PID.

**Only the charger-side figure is a floor.** With the car plugged in, a remote start draws from the
wall rather than the pack, so the *charger's* number can overstate what the battery took. That says
nothing about BMS energy over displayed charge, which is the other figure here. And the 78.59 kWh
2025 session needs no remote start to explain it: a low-to-full AC charge at ~87 % efficiency needs
more than 77.4 kWh from the wall anyway, which is consistent with a ~70 kWh window.

**A second matched charge, 10 December.** Same method, a Level 2 session from 58 % to 100 % display:

| measured where | kWh | ratio to the row below |
|---|---|---|
| wall (the charger's own meter) | 35.0396 | |
| the car's `Cumulative Energy Charged` (6,359.1 -> 6,393.1) | 34.0 | 97.0 % |
| into the pack (BMS energy, 39,064 -> 70,622 Wh) | 31.558 | 92.8 % |
| wall to pack | | **90.1 %** |

**This does not show where the counter sits, and the first explanation does not survive.** The
counter is between the wall and the pack; *where* between them is not established. Its Ah agreeing
with its kWh at ~740 V says nothing - the charger's output and the pack's terminals are on the same
HV bus, so the voltage cannot discriminate. And the obvious reading, that it is the OBC's output and
the 2.4 kWh between it and the pack is cable and contactor loss, fails on size: at the ~15 A this
charge drew, that path is milliohm-scale, so its loss is tens of watts - under 0.1 kWh over the
session - not 2.4 kWh. HV loads running during a December charge (pack heating, the 12 V converter),
or an integrated counter disagreeing with a SoC-derived BMS estimate, fit the 7.2 % far better. 97 %
is also high for an 11 kW onboard charger in the taper.

**And it is not "the same figure without the floor".** Nothing rules out heating or climate being on
during the 10 Dec charge, which is exactly what inflated the 29 Nov session. The two charges give
86.8 % and 90.1 %, 3.3 points apart, and dismissing the lower one on an unproven hypothesis is not
warranted.

**What the open question actually needs.** The tables assume EPA's results are energy from the
charger and apply 90 %. If EPA's recharge energy is measured at the wall - which the charge-depleting
procedure specifies - then 90 % is the right multiplier, and this measurement agrees with it at
90.1 %. If it were OBC-side, the multiplier would be 92.8 %. That is a standard to check rather than
an ambiguity to leave in the table, and the row above is the counter-to-pack ratio, not a second
stage of wall-to-pack.

## What these figures are not comparable to

The fitted steady-speed bands measured on the same car (184, 148, 157, 188, 172, 182, 187, 212, 243
Wh/km from 25-30 up to 120-130 km/h) are **total** consumption, climate and auxiliaries included, so
they are not comparable to `Tables.WH_PER_M`, which excludes both. At 50 km/h they read about 35
Wh/km above the table, which is roughly the climate and accessory draw Kia's own trip report shows
over the same drives. Drivetrain is the comparable column, and it is what the checks above use.

## Measured consumption, in the comparable column

Kia's trip report gives per-trip Drivetrain energy, which is the quantity the tables model. Two
aggregates, and one warning about using single trips for this.

**28 Nov, the drive home.** Nine legs, 1,687 km, 16.12 h of driving, so an average of **104.6 km/h**
(the 16.8 h elapsed includes charge stops), drivetrain 276,560 Wh, so **163.9 Wh/km**. Weighted by
distance, the table gives **188.4** over those speeds, so the car reads **13 % below** it. (An
earlier draft said 101 km/h and 10 %.) That day ran westward from North Carolina to Texas, a net
descent - but see the caveats below: the altitude terms bound that at under 2 % of the day's energy,
so the descent does not explain the gap.

| leg | km | km/h | Wh/km |
|---|---|---|---|
| 06:39 | 175.0 | 101 | 191.7 |
| 08:55 | 253.0 | 103 | 134.0 |
| 11:48 | 222.0 | 103 | 150.7 |
| 13:36 | 257.0 | 101 | 137.6 |
| 16:25 | 151.0 | 108 | 186.9 |
| 18:27 | 178.0 | 109 | 185.8 |
| 20:27 | 186.0 | 108 | 177.1 |
| 22:27 | 58.0 | 103 | 194.2 |
| 23:27 | 207.0 | 108 | 168.0 |

**Local driving.** Eight legs between 23 and 27 Nov and 9 Dec, all 43-55 km/h, averaging
**128 Wh/km** against the table's 112-122 at 45-60 km/h, so the car reads about 11 % above it - the
ratio to the table at the legs' mean speed, 114.9, is 1.11.

**Do not use single trips for this.** The nine legs above average 164 Wh/km but range from 134 to
194 at the same 101-109 km/h, and the 9 Dec pair is the same 12.43 mi route in each direction at
89.7 and 139.0 Wh/km. Elevation, wind and traffic move one leg by a fifth either way, which is more
than the difference being looked for. The aggregates are the smallest window that holds still.

## The correction now in the table

Both levels are expressible as two scales on the table, with the weighting `Calibration` itself uses
(`LOW_KMH` 45, `HIGH_KMH` 110, linear between), and both are applied:

| | |
|---|---|
| low scale, 45 km/h and below | **1.11** - the eight local legs, at their mean speed of ~49 km/h |
| high scale, 110 km/h and above | **0.87** - the 28 Nov nine legs |

`cars.json` carries them as `measured` on `ev6-lr`, and `gen.py` applies them through `car_row()` as it
writes each row, so the fallback row stays the mean of the *generated* tables and one car's measurement
does not reach models this file has no data for. The result leaves both anchors within about 2 %: 127.5
at 45-60 km/h against 128 measured, and 167.3 at 104.6 against 163.9.

| km/h | 27 | 45 | 60 | 75 | 90 | 100 | 110 | 120 | 130 | 140 |
|---|---|---|---|---|---|---|---|---|---|---|
| `ev6-lr` now | 119.2 | 124.9 | 128.2 | 136.2 | 150.6 | 161.8 | 173.7 | 197.5 | 223.4 | 251.3 |
| before | 107.4 | 112.5 | 121.6 | 136.3 | 159.5 | 178.4 | 199.6 | 227.0 | 256.7 | 288.9 |

The 27 km/h and 120-140 km/h bands are still the generated shape rather than measurement: the ramp
carries the two measured ends through them. The only independent check available there is the fitted
*total* bands above less the 400 W auxiliary the profile declares, which agrees within 4 %.

**Two things this does not settle.**

- **It un-matches the EPA lab result the table was fitted to.** At HWFET's 77.7 km/h the corrected row
  reads about 6 % under EPA's HWFET figure times the 0.90 charging efficiency, which is what `fit()`
  pins. Either EPA's dyno result or this car's road result is wrong at that speed, and the road result
  comes from one day.
- **It moves the clamps for cars that learn against this table.** `MIN_SCALE` and `MAX_SCALE` are limits
  relative to the table, so lowering the motorway end moves them. An EV6 GT, which `cars.json` says
  learns *up* from the LR table within 1.35, now needs about 13 % more scale there and may reach the
  cap. In the other direction, a light RWD car can now reach a lower fraction of the table than
  `MIN_SCALE`'s comment intends.

**What this does and does not add.** The correction has the same two-scale form the on-car learner fits,
so a car that has learned reaches the same end state with or without it. What it adds is a table that is
right *before* the learner has data, and for a car that never accumulates enough driving to learn
(`READY_KM` 30, `READY_WH` 5000). The projection package's static EV6 profile carries the same
correction - 1.09 and 0.87, from the same measurement - because that package has no learner to fit it
per car (`kia-ev6-us-77kwh.json`, commit `9198f2e`).

**`Calibration.VERSION` stays 2, and that is a loose end.** Bumping it to 3 changes how javac allocates
a register in `read()`: at version 2 a single `const/4 v3, 0x2` serves both the version comparison and
the `pll` array index, and at version 3 the comparison needs 3 while the index stays 2, so the compiler
allocates a second register for the index. That is not a constant substitution, so the shipped delta
cannot be spliced to match it - it needs a real `build.py ev aa` run. Until then, a car upgrading with
a saved calibration file keeps scales learned against the old table, blending old-table and new-table
windows until it re-learns.

## What these checks cannot say

- **Which configuration the car is.** The generator's inputs carry a spread across trims - the four
  EV6 LR configurations span about +-10 % about their mean - and this car's configuration is not
  known, so the two scales carry its trim as well as any table error. A uniform trim offset moves both
  scales by the same factor; it cannot produce the difference between them. Removing a +5 % trim would
  move the pair to about 1.06 and 0.83.
- **The nine motorway legs are not homogeneous.** The first three average 140 Wh/km and the last five
  180 at the same speeds, so that day cannot separate a table error from its own wind, drafting or
  odometer error. The reverse-direction drive would settle it, and it has not been done.
- **Battery temperature.** Not recorded for any of these drives, and it moves both DC power and
  rolling resistance.
- **Wind, tyres and trim.** None measured. The 28 Nov gap was attributed to a net descent, but the
  altitude terms bound that: even a 1,000 m net drop is about 5 kWh of that day's 276.6 kWh, under
  2 % of a 13 % gap.
- **The auxiliary loads.** The tables absorb 12 V loads into their own term while Kia books them
  under Accessories, so neither Drivetrain alone nor Used is exactly the modelled quantity.
- **Average speed is not steady speed.** Every figure here is an average over real traffic, so the
  table's 5-10 km/h grid points are sampled as intervals rather than as points.
