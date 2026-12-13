package epp.ev;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;

/**
 * What this car and its head unit say about the car, instead of a fixed profile: the engine type and model name (HSCAN,
 * TM_HSCANAdapter), the EV battery's energy capacity (the BMS's BMS_EvEnergyCapa through the HEV service) and the
 * charge ports, from the head unit's market (no car signal names them). Anything the car doesn't answer stays unknown.
 */
public final class Car {
    /** TM_HSCANAdapter.ENGINE_TYPE */
    static final int UNKNOWN = 0, GASOLINE = 1, DIESEL = 2, HEV_GASOLINE = 3, PHEV = 4, HEV_LPI = 5, HEV_DIESEL = 6, ELECTRIC = 7,
            GDI = 8, LPI = 9, TDB = 10;
    /** HEVManager.HEVFlag.BMS_EVENERGYCAPA, read as VehicleSource reads its flags (transaction 3) */
    static final int FLAG_ENERGY_CAPACITY = 0x35;
    /** Android Auto's FuelType and EvConnectorType */
    static final int FUEL_UNLEADED = 1, FUEL_DIESEL_2 = 4, FUEL_LPG = 7, FUEL_ELECTRIC = 10;
    static final int CONN_J1772 = 1, CONN_MENNEKES = 2, CONN_CHADEMO = 3, CONN_COMBO_1 = 4, CONN_COMBO_2 = 5, CONN_GBT = 9;

    public final int engine;        // ENGINE_TYPE, UNKNOWN if the car didn't say
    public final String name;       // the car's model name, "" if none
    public final int capacityRaw;   // BMS_EvEnergyCapa as read, -1 if none
    public final int capacityWh;    // 0 if unknown
    public final String market;     // ro.build.product's second field (USA, CAN, KOR, EUR...), "" if none

    Car(int engine, String name, int capacityRaw, String market) {
        this.engine = engine;
        this.name = name == null ? "" : name.trim();
        this.capacityRaw = capacityRaw;
        this.capacityWh = capacityRaw < 0 ? 0 : wh(capacityRaw);
        this.market = market == null ? "" : market;
    }

    /** the car answered with its engine type */
    public boolean known() {
        return engine > UNKNOWN && engine <= TDB;
    }

    /** an EV or a plug-in hybrid: the cars EV routing is for */
    public boolean plugs() {
        return engine == ELECTRIC || engine == PHEV;
    }

    /**
     * BMS_EvEnergyCapa in Wh: 2 Wh a step (38700 on a 2022 Ioniq 5 USA = 77.4 kWh, Open-HMG projection-ev-routing
     * docs/DATA-SOURCES.md); 0 outside 1-200 kWh
     */
    static int wh(int raw) {
        return raw >= 500 && raw <= 100000 ? raw * 2 : 0;
    }

    /** Android Auto's fuel types for the engine; null if unknown (the head unit's own answer stays) */
    int[] fuels() {
        switch (engine) {
            case ELECTRIC: return new int[]{FUEL_ELECTRIC};
            case PHEV: return new int[]{FUEL_UNLEADED, FUEL_ELECTRIC};
            case GASOLINE: case GDI: case TDB: case HEV_GASOLINE: return new int[]{FUEL_UNLEADED};
            case DIESEL: case HEV_DIESEL: return new int[]{FUEL_DIESEL_2};
            case LPI: case HEV_LPI: return new int[]{FUEL_LPG};
            default: return null;
        }
    }

    /** the market's ports: 0 Type 1 (CCS1 + J1772), 1 Japan (CHAdeMO + J1772), 2 China (GB/T), 3 the rest (CCS2 + Type 2), -1 no market */
    private int ports() {
        String m = market;
        if (m.equals("USA") || m.equals("CAN") || m.equals("KOR") || m.equals("MEX") || m.equals("TWN")) return 0;
        if (m.equals("JPN") || m.equals("JAP")) return 1;
        if (m.equals("CHN")) return 2;
        return m.length() > 0 ? 3 : -1;
    }

    /** Android Auto's charge ports for the market (AC, then DC; a plug-in hybrid has AC only); null if unknown */
    int[] connectors() {
        if (!plugs()) return null;
        int ac, dc;
        switch (ports()) {
            case 0: ac = CONN_J1772; dc = CONN_COMBO_1; break;
            case 1: ac = CONN_J1772; dc = CONN_CHADEMO; break;
            case 2: ac = dc = CONN_GBT; break;
            case 3: ac = CONN_MENNEKES; dc = CONN_COMBO_2; break;
            default: return null;
        }
        if (engine == PHEV || ac == dc) return new int[]{ac};
        return new int[]{ac, dc};
    }

    /** CarPlay's charge ports for the market, {DC, AC} as the profile names them; CCS1 and J1772 if the market is unknown */
    String[] carplayConnectors() {
        switch (ports()) {
            case 1: return new String[]{"chademo", "j1772"};
            case 2: return new String[]{"gbt_dc", "gbt_ac"};
            case 3: return new String[]{"ccs2", "mennekes"};
            default: return new String[]{"ccs1", "j1772"};
        }
    }

    /** a port type of carplayConnectors as it reads in the log */
    static String portName(String t) {
        switch (t) {
            case "ccs1": return "CCS1";
            case "ccs2": return "CCS2";
            case "chademo": return "CHAdeMO";
            case "gbt_dc": return "GB/T DC";
            case "j1772": return "J1772";
            case "mennekes": return "Type 2";
            default: return "GB/T AC";
        }
    }

    public String toString() {
        return "engine type " + engine + (plugs() ? " (plugs in)" : known() ? " (doesn't plug in)" : " (unknown)")
                + ", name \"" + name + "\", battery " + (capacityWh > 0 ? capacityWh + " Wh" : "unknown")
                + " (BMS_EvEnergyCapa " + capacityRaw + "), market " + (market.length() > 0 ? market : "unknown");
    }

    private static volatile Car last;

    /**
     * the car, kept once it answers its engine type and, if it plugs in, its battery's capacity; until then each call asks
     * again (the engine type can come before the BMS's capacity, and a car kept without it got no energy model until the
     * next reboot)
     */
    public static Car get(Object context) {
        Car c = last;
        if (c != null) return c;
        c = read(context);
        if (c.known() && (!c.plugs() || c.capacityWh > 0)) last = c;
        return c;
    }

    /**
     * The car as EV routing takes it, for Android Auto as Ev.startable does for CarPlay: the BMS's capacity, saved for the
     * next start, or until the BMS gives it, the one it gave last (SAVED); the engine type the car gives, or until it does,
     * the one saved with that capacity, or electric if the head unit's build code names an EV (a plug-in hybrid's names
     * none; Android Auto takes the fuel types and ports from it too, so a plug-in hybrid isn't guessed electric). A car
     * that says it doesn't plug in, or with no engine type to take, stays as it is.
     */
    static Car withSaved(Mod m, Car c) {
        if (c.known() && !c.plugs()) return c;
        int raw = c.capacityRaw;
        if (c.capacityWh > 0) {
            save(m, raw, c.engine);
            if (c.known()) return c;
        } else {
            raw = saved();
            if (raw < 0) return c;
        }
        int e = c.known() ? c.engine : savedEngine();
        if (e == UNKNOWN && evUnit()) e = ELECTRIC;
        return e == UNKNOWN ? c : new Car(e, c.name, raw, c.market);
    }

    /** the head unit's build code (ro.build.product, product2, product3) names an EV; tests set unitCode */
    static String unitCode;

    static boolean evUnit() {
        if (unitCode != null) return model(unitCode).length() > 0;
        return model(field(0)).length() > 0 || model(field("ro.build.product2", 0)).length() > 0
                || model(field("ro.build.product3", 0)).length() > 0;
    }

    /** state/ev-car: BMS_EvEnergyCapa as the BMS last gave it, then the engine type the car gave with it (if it did) */
    static File SAVED = new File(Mod.ROOT, "state/ev-car");

    /** the saved BMS_EvEnergyCapa, -1 if none or not a capacity */
    static int saved() {
        String[] s = savedLines();
        try {
            int raw = Integer.parseInt(s[0].trim());
            return wh(raw) > 0 ? raw : -1;
        } catch (Exception e) {
            return -1;   // none saved yet
        }
    }

    /** the engine type saved with the capacity, UNKNOWN if none (1.2.1 saved only the capacity) */
    static int savedEngine() {
        String[] s = savedLines();
        try {
            int e = Integer.parseInt(s[1].trim());
            return e == ELECTRIC || e == PHEV ? e : UNKNOWN;
        } catch (Exception e) {
            return UNKNOWN;
        }
    }

    private static String[] savedLines() {
        String[] s = {null, null};
        try {
            BufferedReader r = new BufferedReader(new FileReader(SAVED));
            try {
                s[0] = r.readLine();
                s[1] = r.readLine();
            } finally {
                r.close();
            }
        } catch (Exception e) {
            // none saved yet
        }
        return s;
    }

    /**
     * keeps the BMS's capacity, and the engine type if the car gave one that plugs in (else the one saved stays), for the
     * next start, when they changed. CarPlay and Android Auto run in two processes: each writes its own temporary file.
     */
    static void save(Mod m, int raw, int engine) {
        if (wh(raw) == 0) return;
        int e = engine == ELECTRIC || engine == PHEV ? engine : savedEngine();
        if (saved() == raw && savedEngine() == e) return;
        File dir = SAVED.getParentFile(), tmp = new File(dir, ".ev-car." + pid() + ".tmp");
        if (!dir.isDirectory()) return;
        try {
            FileOutputStream o = new FileOutputStream(tmp);
            try {
                o.write((raw + "\n" + (e != UNKNOWN ? e + "\n" : "")).getBytes("UTF-8"));
                o.getFD().sync();
            } finally {
                o.close();
            }
            if (!tmp.renameTo(SAVED)) tmp.delete();
        } catch (Exception x) {
            tmp.delete();
            if (m != null) m.error("save the battery capacity", x);
        }
    }

    private static String pid() {
        try {
            return String.valueOf(Class.forName("android.os.Process").getMethod("myPid").invoke(null));
        } catch (Throwable off) {
            return String.valueOf(System.identityHashCode(Car.class));
        }
    }

    static Car read(Object context) {
        int engine = UNKNOWN;
        String name = "";
        try {
            ClassLoader parent = (ClassLoader) context.getClass().getMethod("getClassLoader").invoke(context);
            ClassLoader hcan = (ClassLoader) Class.forName("dalvik.system.PathClassLoader").getConstructor(String.class, ClassLoader.class)
                    .newInstance("/system/framework/com.hkmc.ext.hcan.jar", parent);
            Class<?> cls = hcan.loadClass("com.hkmc.telematics.hscan.tm_interface.TM_HSCANAdapter");
            Object a = cls.getMethod("getDefaultAdapter", Context.class).invoke(null, context);
            Object e = a.getClass().getMethod("getEngineType").invoke(a);
            if (e instanceof Integer) engine = ((Integer) e).intValue();
            try {
                Object n = a.getClass().getMethod("getVehicleModelName").invoke(a);
                if (n instanceof String && ((String) n).indexOf(0) < 0 && ((String) n).trim().length() <= 80) name = (String) n;
            } catch (Exception noName) {
                // the name stays unknown
            }
        } catch (Exception noHscan) {
            // the car hasn't answered yet
        }
        int raw = -1;
        try {
            if (VehicleHev.read(27, null) == 2) raw = VehicleHev.read(3, FLAG_ENERGY_CAPACITY);
        } catch (Exception noHev) {
            // no capacity from the BMS
        }
        // HSCAN answers "Unknown model" on a 2022 EV6 USA (260507): then the model code in the unit's build id names it
        if (name.trim().length() == 0 || name.toLowerCase().contains("unknown")) name = model(field(0));
        if (name.length() == 0) name = model(field("ro.build.product2", 0));
        if (name.length() == 0) name = model(field("ro.build.product3", 0));
        return new Car(engine, name, raw, field(1));
    }

    /**
     * the car for a model code, "" if not one of these. Takes the head unit's build code (ro.build.product: CEEV, CVEV,
     * NEEV23, SG225EV, SK3EV22, SK3EPE...) and the firmware's spelling of it (CE_E, CV_E, SG2_E, SK3_E_22, SKEV, OSPEEV):
     * underscores are dropped first, so CE_E reads as CEE.
     */
    static String model(String code) {
        String c = code == null ? "" : code.toUpperCase().replace("_", "");
        if (c.startsWith("CVE")) return "Kia EV6";
        if (c.startsWith("CEE")) return "Hyundai IONIQ 6";
        if (c.startsWith("NEE")) return "Hyundai IONIQ 5";
        if (c.startsWith("OSE") || c.startsWith("OSPEEV")) return "Hyundai Kona Electric";
        if (c.startsWith("AEPEEV") || c.startsWith("AEE")) return "Hyundai IONIQ Electric";
        if (c.startsWith("SU2IEV")) return "Hyundai Creta Electric";
        if (c.contains("HEV")) return "";
        if (c.startsWith("SG2") && (c.contains("EV") || c.startsWith("SG2E"))) return "Kia Niro EV";
        if (c.startsWith("DE") && c.contains("EV")) return "Kia Niro EV";
        if (c.startsWith("SK3E") || c.startsWith("SKEV")) return "Kia Soul EV";
        return "";
    }

    /** a field of ro.build.product (0 the model code, 1 the market), "" if none */
    static String field(int i) {
        return field("ro.build.product", i);
    }

    /** a field of a build property shaped like ro.build.product, "" if none */
    static String field(String prop, int i) {
        try {
            String p = (String) Class.forName("android.os.SystemProperties").getMethod("get", String.class).invoke(null, prop);
            String[] f = p == null ? new String[0] : p.split("\\.");
            return f.length > i ? f[i] : "";
        } catch (Exception e) {
            return "";
        }
    }

    /** the HEV service (com.hkmc.micom.hev), as VehicleSource.hev */
    static final class VehicleHev {
        static int read(int transaction, Integer flag) throws Exception {
            Class<?> pc = Class.forName("android.os.Parcel"), ib = Class.forName("android.os.IBinder");
            Object binder = Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "com.hkmc.micom.hev");
            if (binder == null) throw new java.io.IOException("HEV unavailable");
            Object data = pc.getMethod("obtain").invoke(null), reply = pc.getMethod("obtain").invoke(null);
            try {
                pc.getMethod("writeInterfaceToken", String.class).invoke(data, "com.hkmc.hev.IHEVService");
                if (flag != null) pc.getMethod("writeInt", int.class).invoke(data, flag);
                if (!Boolean.TRUE.equals(ib.getMethod("transact", int.class, pc, pc, int.class).invoke(binder, transaction, data, reply, 0)))
                    throw new java.io.IOException("HEV refused");
                pc.getMethod("readException").invoke(reply);
                return ((Integer) pc.getMethod("readInt").invoke(reply)).intValue();
            } finally {
                pc.getMethod("recycle").invoke(data);
                pc.getMethod("recycle").invoke(reply);
            }
        }
    }
}
