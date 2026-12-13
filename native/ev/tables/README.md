# Consumption tables

`gen.py` writes `Profile.Tables` (between its markers in `../Profile.java`): battery Wh per metre at the ten speed points
Apple's EV routing uses, one table per Gen5W E-GMP model and battery size, plus a fallback for any other car. Run it
after changing `cars.json` or the model, then rebuild the packs:

    python3 -I native/ev/tables/gen.py

It prints, for every configuration, what the model gives on EPA's two cycles against what EPA measured.

## Inputs

All public data, nothing from other projects:

- `cars.json`: EPA Test Car List road load (Target Coef A, B, C and Equivalent Test Weight) for each tested IONIQ 5,
  IONIQ 6 and EV6 configuration of the Gen5W model years (the EV6 GT left out: it learns up from the LR table), and EPA's charge-depleting UDDS and Highway results for each.
  Source: https://www.epa.gov/compliance-and-fuel-economy-data/data-cars-used-testing-fuel-economy (files for MY2022-2025).
- `epa/uddscol.txt`, `epa/hwycol.txt`: EPA's 1 Hz UDDS (city) and HWFET (highway) speed traces.
  Source: https://www.epa.gov/vehicle-and-fuel-emissions-testing/dynamometer-drive-schedules
- Apple's speed points (27, 45, 60, 75, 90, 100, 110, 120, 130, 140 km/h; the first is somewhere in 25-30, the last two
  inferred) and how Apple uses the values: our own measurements, 2026-12-10.

## Model

- Road load F = A + B·v + C·v² (EPA's coast-down figures), mass from the test weight plus 1.5 % for rotating parts.
- Battery power: the package's loss model (a drivetrain share, 250 W plus 15 W per m/s, the pack's resistance); braking
  puts a share of its energy back. The drivetrain share and the braking share are fitted so that both EPA cycles come out
  as EPA measured them over all 15 configurations, EPA's results (energy from the charger) taken times an assumed 90 %
  charging efficiency. Current fit: 9.5 % and 88 %, 3.0 % rms.
- Each speed point: steady driving at that speed plus a stop-and-go part, taken from the cycles (cycle cost minus steady
  driving at the cycle's average speed: UDDS 31.5 km/h, HWFET 77.7 km/h), linear between them, fading to none at 110 km/h.
- Each table is the mean of the model's configurations of that battery size, because the car doesn't say its drive or
  wheels. The lightest configuration is about 11 % under its table; learning on the car (`Calibration`, two scales,
  0.85-1.35) takes up the difference.
- Altitude: m·g per metre, times (1 + the drivetrain share) going up, times the braking share coming down.
- Climate is not in the tables: Apple adds the auxiliary power, which the package sends live.

## Checks

- On the Mac, Apple's routing service returned within 2 % of each table's own prediction on a flat 78 km route
  (the rest is the route's climbs), and accepted all of them.
- Still open: whether EPA's results are energy from the charger (assumed) or the battery; the real road beyond EPA's
  test conditions. Both are what learning on the car is for.
