#!/usr/bin/env python3
"""Writes Profile.Tables (between its markers in native/ev/Profile.java): EV Routing's battery consumption per model at Apple's ten speed points.

Inputs: cars.json (EPA road load per configuration) and EPA's UDDS and HWFET speed traces (epa/). Losses follow the
package's own model (RoadModel: a drivetrain share plus 250 W and 15 W per m/s, pack resistance); braking puts back a
share of the wheel energy it absorbs. The drivetrain share and the braking share are fitted here so that both EPA cycles
come out as EPA measured them, over all the configurations. EPA's results are energy from the charger (taken as
battery energy, the fit puts braking energy back at its limit), so they are taken times CHARGER, an assumed charging
efficiency, to be battery energy. Climate is not in the table: Apple adds the auxiliary power.

Each speed point is steady driving at that speed plus a stop-and-go part. The stop-and-go part comes from the two EPA
cycles: what the cycle costs minus steady driving at its average speed (UDDS 31.5 km/h, HWFET 77.7 km/h), linear
between them, the UDDS value below, fading to none at 110 km/h, where a route step is motorway cruising.

  python3 -I native/ev/tables/gen.py            # rewrites Profile.Tables and prints a check against EPA's results
"""
import json, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
SPEEDS_KMH = [27, 45, 60, 75, 90, 100, 110, 120, 130, 140]   # Apple's points, measured 2026-12-10 (the first is 25-30)
LBF, MPH, G = 4.44822, 0.44704, 9.81
DRIVE_IDLE_W, DRIVE_IDLE_W_PER_MPS, PACK_OHM, PACK_V = 250.0, 15.0, 0.09, 697.0   # RoadModel's
DRIVE_LOSS, REGEN = 0.07, 0.65   # starting values; fit() replaces them
CHARGER = 0.90          # assumed: battery energy / energy from the charger in EPA's tests
ROTATING = 1.015        # assumed: wheels and motors add 1.5 % to the mass when accelerating
FADE_KMH = 110.0
BEGIN = "// tables: written by native/ev/tables/gen.py, don't edit by hand"
END = "// end of tables"


def battery_w(wheel_w, mps):
    """battery power for a wheel power (W); negative wheel power is braking"""
    idle = DRIVE_IDLE_W + DRIVE_IDLE_W_PER_MPS * mps
    if wheel_w >= 0:
        out = wheel_w + idle + DRIVE_LOSS * wheel_w
        return out + PACK_OHM * (out / PACK_V) ** 2
    back = -wheel_w * REGEN
    return idle - back + PACK_OHM * (back / PACK_V) ** 2


def force_n(car, mps):
    mph = mps / MPH
    return (car["a"] + car["b"] * mph + car["c"] * mph * mph) * LBF


def steady_wh_m(car, kmh):
    v = kmh / 3.6
    return battery_w(force_n(car, v) * v, v) / v / 3600


def trace(name):
    out = []
    for line in open(os.path.join(HERE, "epa", name)):
        p = line.replace('"', "").split()
        try:
            out.append(float(p[1]) * MPH)
        except (IndexError, ValueError):
            pass
    return out


def cycle(car, speeds):
    """battery Wh/m over a 1 Hz trace, and its average speed in km/h"""
    kg = car["etw_lb"] * 0.45359237 * ROTATING
    wh = dist = 0.0
    for i in range(1, len(speeds)):
        v0, v1 = speeds[i - 1], speeds[i]
        v = (v0 + v1) / 2
        wh += battery_w((force_n(car, v) + kg * (v1 - v0)) * v, v) / 3600
        dist += v
    return wh / dist, dist / (len(speeds) - 1) * 3.6


def fit(cars, udds, hwfet):
    """the drivetrain share and braking share that best give EPA's UDDS and HWFET results (least squares on the log)"""
    global DRIVE_LOSS, REGEN
    import math
    best = None
    for dl in [x / 200 for x in range(0, 61)]:
        for rg in [x / 100 for x in range(30, 96)]:
            DRIVE_LOSS, REGEN = dl, rg
            err = 0.0
            for car in cars:
                for c in car["configs"]:
                    err += math.log(cycle(c, udds)[0] * 1000 / (c["epa_udds"] * 10 / 1.609344 * CHARGER)) ** 2
                    err += math.log(cycle(c, hwfet)[0] * 1000 / (c["epa_hwfet"] * 10 / 1.609344 * CHARGER)) ** 2
            if best is None or err < best[0]:
                best = (err, dl, rg)
    DRIVE_LOSS, REGEN = best[1], best[2]
    return best


def mean_config(configs):
    """one configuration whose road load and test weight are the configurations' means"""
    keys = ("etw_lb", "a", "b", "c")
    return {k: sum(c[k] for c in configs) / len(configs) for k in keys}


def measured_scale(car, kmh):
    """a car's own measured correction to the table's shape, where one has been fitted (cars.json's "measured").

    Two scales, low and high, ramped between the same speeds Calibration uses on the car, so the correction has
    the same two-scale form the on-car learner fits. It is one car's measurement, not adjusted for that car's
    configuration: a trim offset moves both scales by the same factor, so applying only one end would be a shape
    nothing measured."""
    m = car.get("measured")
    if not m:
        return 1.0
    h = max(0.0, min(1.0, (kmh - m["low_kmh"]) / (m["high_kmh"] - m["low_kmh"])))
    return m["low_scale"] * (1 - h) + m["high_scale"] * h


def car_row(car, values):
    """the row as written for a car: the generated table with the car's own measured correction, if it has one.

    Applied when writing rather than when building, so the fallback row stays the mean of the generated tables:
    one car's measurement says nothing about a model this file has no data for."""
    return [v * measured_scale(car, k) for v, k in zip(values, SPEEDS_KMH)]


def table(car, udds, hwfet):
    u, uk = cycle(car, udds)
    h, hk = cycle(car, hwfet)
    tu, th = u - steady_wh_m(car, uk), h - steady_wh_m(car, hk)

    def extra(kmh):
        if kmh <= uk:
            return tu
        if kmh <= hk:
            return tu + (th - tu) * (kmh - uk) / (hk - uk)
        return max(0.0, th * (FADE_KMH - kmh) / (FADE_KMH - hk))

    return [steady_wh_m(car, k) + extra(k) for k in SPEEDS_KMH], u


def main():
    cars = json.load(open(os.path.join(HERE, "cars.json")))["cars"]
    udds, hwfet = trace("uddscol.txt"), trace("hwycol.txt")
    err, dl, rg = fit(cars, udds, hwfet)
    print("fitted: drivetrain loss %.3f, braking energy back %.2f (rms %.1f %%)" % (dl, rg, 100 * (err / 26) ** 0.5), file=sys.stderr)
    rows = []
    for car in cars:
        mean = mean_config(car["configs"])
        values, _ = table(mean, udds, hwfet)
        kg = mean["etw_lb"] * 0.45359237
        rows.append((car, values, kg * G / 3600 * (1 + DRIVE_LOSS), kg * G / 3600 * REGEN))
        for c in car["configs"]:
            su, _ = cycle(c, udds)
            sh, _ = cycle(c, hwfet)
            print("%-44s UDDS model %5.1f EPA %5.1f | HWFET model %5.1f EPA %5.1f battery Wh/km" % (
                c["name"], su * 1000, c["epa_udds"] * 10 / 1.609344 * CHARGER, sh * 1000, c["epa_hwfet"] * 10 / 1.609344 * CHARGER), file=sys.stderr)
    # the fallback: the mean of the long-range tables, for an EV the package doesn't have a table for
    lr = [r for r in rows if r[0]["id"].endswith("-lr")]
    generic = [sum(r[1][i] for r in lr) / len(lr) for i in range(len(SPEEDS_KMH))]
    gain = sum(r[2] for r in lr) / len(lr)
    loss = sum(r[3] for r in lr) / len(lr)

    def arr(v, fmt="%.5f"):
        return "{" + ", ".join(fmt % x for x in v) + "}"

    j = []
    j.append(BEGIN)
    j.append("/** Written by native/ev/tables/gen.py from tables/cars.json (EPA road load) and EPA's UDDS and HWFET cycles: don't edit.")
    j.append(" *  Fitted to EPA's results (times %.2f charging efficiency): drivetrain loss %.3f, braking energy back %.2f. */" % (CHARGER, DRIVE_LOSS, REGEN))
    j.append("public static final class Tables {")
    j.append("    private Tables() {}\n")
    j.append("    /** Apple's speed points, km/h (the first is 25-30) */")
    j.append("    public static final double[] SPEEDS_KMH = " + arr(SPEEDS_KMH, "%d") + ";")
    j.append("    /** the tables' ids: model, then sr or lr; the last is the fallback */")
    j.append("    public static final String[] IDS = {" + ", ".join('"%s"' % r[0]["id"] for r in rows) + ', "egmp"};')
    j.append("    /** HSCAN's model name, spaces and dashes dropped and upper case, as each table names it */")
    j.append("    public static final String[] MODELS = {" + ", ".join('"%s"' % r[0]["model"] for r in rows) + ', ""};')
    j.append("    /** the largest battery, kWh, each table is for */")
    j.append("    public static final int[] MAX_KWH = " + arr([r[0]["max_kwh"] for r in rows] + [999], "%d") + ";")
    j.append("    /** battery Wh per metre at SPEEDS_KMH, climate not included */")
    j.append("    public static final double[][] WH_PER_M = {")
    for r in rows:
        j.append("            " + arr(car_row(r[0], r[1])) + ",")
    j.append("            " + arr(generic) + "};")
    j.append("    /** battery Wh per metre climbed, and given back per metre descended */")
    j.append("    public static final double[] ALTITUDE_GAIN = " + arr([r[2] for r in rows] + [gain], "%.2f") + ";")
    j.append("    public static final double[] ALTITUDE_LOSS = " + arr([r[3] for r in rows] + [loss], "%.2f") + ";")
    j.append("""
    /** the table for this car: by model name, then battery size; the fallback when the model isn't one of these */
    public static int pick(String name, int capacityWh) {
        String n = name == null ? "" : name.toUpperCase(java.util.Locale.US).replace(" ", "").replace("-", "").replace("_", "");
        for (int i = 0; i < IDS.length - 1; i++) {
            if (n.indexOf(MODELS[i]) >= 0 && capacityWh <= MAX_KWH[i] * 1000) return i;
        }
        return IDS.length - 1;
    }

    /** Wh per metre at a speed from a table: linear between the points, held beyond them */
    public static double at(double[] t, double kmh) {
        if (kmh <= SPEEDS_KMH[0]) return t[0];
        for (int i = 1; i < SPEEDS_KMH.length; i++) {
            if (kmh <= SPEEDS_KMH[i]) {
                double f = (kmh - SPEEDS_KMH[i - 1]) / (SPEEDS_KMH[i] - SPEEDS_KMH[i - 1]);
                return t[i - 1] + (t[i] - t[i - 1]) * f;
            }
        }
        return t[t.length - 1];
    }
}""")
    j.append(END)
    body = "\n".join("    " + line if line.strip() else "" for line in "\n".join(j).split("\n"))
    out = os.path.join(HERE, "..", "Profile.java")
    src = open(out).read()
    a, b = src.index("    " + BEGIN), src.index("    " + END) + len("    " + END)
    src = src[:a] + body + src[b:]
    # the base profile (Profile.JSON) carries the fallback table too, so it stays a valid profile on its own
    m = re.search(r'(\\"vehicle_consumption_values_wh_per_m\\": \[\\n"\n)(.*?)(\s*\+ "      \],?\\n")', src, re.S)
    lines = "".join('            + "        %s%s\\n"\n' % (round(x, 5), "," if i < len(generic) - 1 else "") for i, x in enumerate(generic))
    src = src[:m.start(2)] + lines.rstrip("\n") + src[m.end(2):]
    src = re.sub(r'(vehicle_altitude_gain_consumption_wh_per_m\\": )[0-9.]+', lambda q: q.group(1) + "%.2f" % gain, src)
    src = re.sub(r'(vehicle_altitude_loss_consumption_wh_per_m\\": )[0-9.]+', lambda q: q.group(1) + "%.2f" % loss, src)
    open(out, "w").write(src)
    for r in rows + [({"id": "egmp"}, generic, gain, loss)]:
        print("%-10s %s  climb %.2f / %.2f" % (r[0]["id"], " ".join("%5.1f" % (x * 1000) for x in car_row(r[0], r[1])), r[2], r[3]))


if __name__ == "__main__":
    main()
