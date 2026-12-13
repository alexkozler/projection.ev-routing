package epp.ev;

import org.json.JSONArray;
import org.json.JSONObject;

/** The released mod's profile.json, as text; forCar makes it this car's. Public for Tables. */
public final class Profile {
    private Profile() {}

    /**
     * The profile with this car's name and battery: the consumption table for its model and battery size (Tables, from
     * EPA road load), the battery's energy at each 5 % of charge, and the charging curve's energy axis scaled to the
     * car's capacity (no car signal gives the curve itself); a plug-in hybrid's is capped at AC charging, with no DC.
     * null if the car doesn't plug in or didn't give its battery's capacity.
     */
    static String forCar(Car car) throws Exception {
        if (!car.plugs() || car.capacityWh < 1000 || car.capacityWh > 200000) return null;
        JSONObject p = new JSONObject(JSON);
        String name = car.name.length() > 0 ? car.name : "Electric vehicle";
        JSONObject v = new JSONObject();
        v.put("default_display_name", name);
        v.put("display_name", name);
        p.put("vehicle", v);
        int t = Tables.pick(car.name, car.capacityWh);
        // a name HSCAN spells its own way (another script, say): the head unit's build code names the model instead, so
        // the table, and what was learned against it, stays the same from boot to boot
        if (t == Tables.IDS.length - 1) t = Tables.pick(Car.model(Car.field(0)), car.capacityWh);
        p.put("profile_id", Tables.IDS[t]);
        JSONObject battery = p.getJSONObject("battery");
        double k = car.capacityWh / (double) battery.getInt("maximum_energy_wh");
        battery.put("maximum_energy_wh", car.capacityWh);
        JSONObject cp = p.getJSONObject("charging_contract").getJSONObject("vehicle_parameters");
        scale(cp.getJSONArray("vehicle_energy_axis_wh"), k, car.capacityWh);
        // the energy at 0, 5 ... 100 % displayed charge: the display taken as linear in energy
        JSONArray steps = new JSONArray();
        for (int i = 0; i <= 20; i++) steps.put((int) Math.round(car.capacityWh * i / 20.0));
        cp.put("energy_w_per_h", steps);
        JSONObject vp = p.getJSONObject("consumption_contract").getJSONObject("vehicle_parameters");
        JSONArray values = new JSONArray();
        double[] consumption = Tables.WH_PER_M[t];
        for (int i = 0; i < Tables.SPEEDS_KMH.length; i++) values.put(Math.round(consumption[i] * 100000.0) / 100000.0);
        vp.put("vehicle_consumption_values_wh_per_m", values);
        vp.put("vehicle_altitude_gain_consumption_wh_per_m", Tables.ALTITUDE_GAIN[t]);
        vp.put("vehicle_altitude_loss_consumption_wh_per_m", Tables.ALTITUDE_LOSS[t]);
        // the market's ports (CarPlay's ConnectorType), DC first
        JSONArray connectors = p.getJSONArray("connectors");
        String[] ports = car.carplayConnectors();
        connectors.getJSONObject(0).put("type", ports[0]);
        connectors.getJSONObject(1).put("type", ports[1]);
        if (car.engine == Car.PHEV) {
            int ac = connectors.getJSONObject(1).getInt("maximum_power_w");
            for (int i = 0; i < connectors.length(); i++) connectors.getJSONObject(i).put("maximum_power_w", ac);
            JSONArray w = cp.getJSONArray("vehicle_charge_axis_w");
            for (int i = 0; i < w.length(); i++) w.put(i, Math.min(w.getInt(i), ac));
        }
        return p.toString();
    }

    /** each value times k, the last set to last (when not -1) so the axis ends at the battery's capacity */
    private static void scale(JSONArray a, double k, int last) throws Exception {
        for (int i = 0; i < a.length(); i++) a.put(i, (int) Math.round(a.getDouble(i) * k));
        if (last >= 0) a.put(a.length() - 1, last);
    }

    /** the profile forCar starts from: its consumption and charge steps are replaced for the car; the charging curve is
     *  the original project's, scaled to the car's battery */
    static final String JSON = "{\n"
            + "  \"schema_version\": 1,\n"
            + "  \"profile_id\": \"egmp\",\n"
            + "  \"profile_version\": 1,\n"
            + "  \"vehicle\": {\n"
            + "    \"manufacturer\": \"Hyundai\",\n"
            + "    \"model\": \"Ioniq 6\",\n"
            + "    \"market\": \"US\",\n"
            + "    \"default_display_name\": \"Hyundai Ioniq 6\",\n"
            + "    \"display_name\": \"Hyundai Ioniq 6\"\n"
            + "  },\n"
            + "  \"battery\": {\n"
            + "    \"minimum_energy_wh\": 0,\n"
            + "    \"maximum_energy_wh\": 74000\n"
            + "  },\n"
            + "  \"connectors\": [\n"
            + "    {\n"
            + "      \"type\": \"ccs1\",\n"
            + "      \"maximum_power_w\": 233000\n"
            + "    },\n"
            + "    {\n"
            + "      \"type\": \"j1772\",\n"
            + "      \"maximum_power_w\": 10900\n"
            + "    }\n"
            + "  ],\n"
            + "  \"charging_contract\": {\n"
            + "    \"model_id\": 12582922,\n"
            + "    \"vehicle_parameters\": {\n"
            + "      \"vehicle_energy_axis_wh\": [\n"
            + "        0,\n"
            + "        7400,\n"
            + "        33300,\n"
            + "        37000,\n"
            + "        51800,\n"
            + "        59200,\n"
            + "        62900,\n"
            + "        66600,\n"
            + "        70300,\n"
            + "        72520,\n"
            + "        74000\n"
            + "      ],\n"
            + "      \"vehicle_charge_axis_w\": [\n"
            + "        205000,\n"
            + "        221000,\n"
            + "        233000,\n"
            + "        186000,\n"
            + "        184000,\n"
            + "        158000,\n"
            + "        122000,\n"
            + "        63000,\n"
            + "        40000,\n"
            + "        23000,\n"
            + "        12000\n"
            + "      ],\n"
            + "      \"energy_w_per_h\": [\n"
            + "        0,\n"
            + "        3700,\n"
            + "        7400,\n"
            + "        11100,\n"
            + "        14800,\n"
            + "        18500,\n"
            + "        22200,\n"
            + "        25900,\n"
            + "        29600,\n"
            + "        33300,\n"
            + "        37000,\n"
            + "        40700,\n"
            + "        44400,\n"
            + "        48100,\n"
            + "        51800,\n"
            + "        55500,\n"
            + "        59200,\n"
            + "        62900,\n"
            + "        66600,\n"
            + "        70300,\n"
            + "        74000\n"
            + "      ],\n"
            + "      \"efficiency_factor\": 0.95\n"
            + "    }\n"
            + "  },\n"
            + "  \"consumption_contract\": {\n"
            + "    \"model_id\": 12582921,\n"
            + "    \"vehicle_parameters\": {\n"
            + "      \"vehicle_auxiliary_power_w\": 400.0,\n"
            + "      \"vehicle_consumption_values_wh_per_m\": [\n"
            + "        0.10582,\n"
            + "        0.1106,\n"
            + "        0.11799,\n"
            + "        0.13045,\n"
            + "        0.15059,\n"
            + "        0.16689,\n"
            + "        0.18507,\n"
            + "        0.21012,\n"
            + "        0.23732,\n"
            + "        0.26667\n"
            + "      ],\n"
            + "      \"vehicle_altitude_gain_consumption_wh_per_m\": 6.37,\n"
            + "      \"vehicle_altitude_loss_consumption_wh_per_m\": 5.12\n"
            + "    }\n"
            + "  }\n"
            + "}\n";

    // tables: written by native/ev/tables/gen.py, don't edit by hand
    /** Written by native/ev/tables/gen.py from tables/cars.json (EPA road load) and EPA's UDDS and HWFET cycles: don't edit.
     *  Fitted to EPA's results (times 0.90 charging efficiency): drivetrain loss 0.095, braking energy back 0.88. */
    public static final class Tables {
        private Tables() {}

        /** Apple's speed points, km/h (the first is 25-30) */
        public static final double[] SPEEDS_KMH = {27, 45, 60, 75, 90, 100, 110, 120, 130, 140};
        /** the tables' ids: model, then sr or lr; the last is the fallback */
        public static final String[] IDS = {"ioniq5-sr", "ioniq5-lr", "ioniq6-sr", "ioniq6-lr", "ev6-sr", "ev6-lr", "egmp"};
        /** HSCAN's model name, spaces and dashes dropped and upper case, as each table names it */
        public static final String[] MODELS = {"IONIQ5", "IONIQ5", "IONIQ6", "IONIQ6", "EV6", "EV6", ""};
        /** the largest battery, kWh, each table is for */
        public static final int[] MAX_KWH = {65, 999, 65, 999, 65, 999, 999};
        /** battery Wh per metre at SPEEDS_KMH, climate not included */
        public static final double[][] WH_PER_M = {
                {0.09965, 0.10744, 0.11748, 0.13197, 0.15438, 0.17214, 0.19173, 0.21659, 0.24328, 0.27181},
                {0.10926, 0.11554, 0.12568, 0.14159, 0.16639, 0.18644, 0.20891, 0.23773, 0.26900, 0.30272},
                {0.08794, 0.09037, 0.09589, 0.10542, 0.12142, 0.13450, 0.14920, 0.16854, 0.18950, 0.21206},
                {0.10083, 0.10376, 0.11033, 0.12161, 0.14021, 0.15545, 0.17263, 0.19514, 0.21959, 0.24599},
                {0.09588, 0.10089, 0.10999, 0.12463, 0.14747, 0.16602, 0.18687, 0.21365, 0.24276, 0.27421},
                {0.10737, 0.11250, 0.11795, 0.12813, 0.14518, 0.15879, 0.17368, 0.19749, 0.22336, 0.25130},
                {0.10582, 0.11060, 0.11799, 0.13045, 0.15059, 0.16689, 0.18507, 0.21012, 0.23732, 0.26667}};
        /** battery Wh per metre climbed, and given back per metre descended */
        public static final double[] ALTITUDE_GAIN = {5.75, 6.43, 5.75, 6.26, 5.75, 6.43, 6.37};
        public static final double[] ALTITUDE_LOSS = {4.62, 5.17, 4.62, 5.03, 4.62, 5.17, 5.12};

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
    }
    // end of tables

}
