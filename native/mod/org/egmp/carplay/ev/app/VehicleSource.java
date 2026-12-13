package org.egmp.carplay.ev.app;
// SPDX-License-Identifier: GPL-3.0-or-later
import java.io.*;
import java.lang.reflect.*;
import org.json.*;
/** Read-only HSCAN/HEV adapter. No network, automatic profile updates or fake readings. */
public final class VehicleSource {
    public static final class Snapshot {
        public final int[] values;
        public final byte[] charging,consumption;
        public final String auxiliarySource;
        public final double auxiliaryW;
        public String note;
        Snapshot(int[] v,byte[] c,byte[] e,String source,double watts){values=v;charging=c;consumption=e;auxiliarySource=source;auxiliaryW=watts;}
    }
    private final Object service;
    private final int minWh,maxWh;
    private final String charging,consumption;
    public final String displayName;
    public final int dcW,acW;
    /** CarPlay's ConnectorType of the DC and AC port: 0 CCS1, 1 CCS2, 3 CHAdeMO, 5 GB/T DC, 7 NACS DC; 2 J1772, 4 Mennekes, 6 GB/T AC, 8 NACS AC */
    public final int dcType,acType;
    private Object adapter,binder;
    private Integer lastAuxiliary;
    private final Calibration calibration;
    private final ChargeCurve chargeCurve;
    /** bands of the DC charging curve learned so far (ChargeCurve), of 20 */
    public final int learnedChargeBands;
    /** the learned scales for slow and fast driving (Calibration), 1 until learned; applied to the table */
    public final double lowScale,highScale;
    /** for Android Auto: battery Wh/m at RoadModel.REF_MPS (110 km/h), from the table with the fast-driving scale */
    public final double roadWhPerM,roadScale;
    private long auxiliaryHeldNs;
    public VehicleSource(Object service,String source) throws Exception {
        this.service=service;JSONObject p=new JSONObject(source);
        if(p.getInt("schema_version")!=1)throw new IllegalArgumentException("profile schema");
        displayName=p.getJSONObject("vehicle").getString("display_name");
        if(displayName.length()==0 || displayName.length()>80 || displayName.indexOf(0)>=0)throw new IllegalArgumentException("display name");
        JSONArray connectors=p.getJSONArray("connectors");int dc=0,ac=0,dt=0,at=0;
        if(connectors.length()!=2)throw new IllegalArgumentException("connectors");
        for(int i=0;i<2;i++){JSONObject c=connectors.getJSONObject(i);int w=c.getInt("maximum_power_w");String type=c.getString("type");
            if(w<1 || w>1000000)throw new IllegalArgumentException("connector power");
            int d=dcType(type),a=acType(type);
            if(d>=0 && dc==0){dc=w;dt=d;}else if(a>=0 && ac==0){ac=w;at=a;}else throw new IllegalArgumentException("connector type");}
        dcW=dc;acW=ac;dcType=dt;acType=at;
        JSONObject battery=p.getJSONObject("battery");minWh=battery.getInt("minimum_energy_wh");maxWh=battery.getInt("maximum_energy_wh");
        // the car's own capacity (epp.ev.Car, BMS_EvEnergyCapa)
        if(minWh!=0 || maxWh<1000 || maxWh>200000)throw new IllegalArgumentException("unsupported capacity");
        JSONObject ch=p.getJSONObject("charging_contract"),co=p.getJSONObject("consumption_contract");
        if(ch.getInt("model_id")!=12582922 || co.getInt("model_id")!=12582921)throw new IllegalArgumentException("contract roles");
        JSONObject cp=ch.getJSONObject("vehicle_parameters"),vp=co.getJSONObject("vehicle_parameters");
        if(cp.getJSONArray("vehicle_energy_axis_wh").length()!=11 || cp.getJSONArray("vehicle_charge_axis_w").length()!=11 || cp.getJSONArray("energy_w_per_h").length()!=21 || vp.getJSONArray("vehicle_consumption_values_wh_per_m").length()!=10)throw new IllegalArgumentException("contract shape");
        JSONArray values=vp.getJSONArray("vehicle_consumption_values_wh_per_m");double[] base=new double[values.length()];
        for(int i=0;i<base.length;i++){base[i]=values.getDouble(i);if(Double.isNaN(base[i]) || base[i]<=0 || base[i]>1)throw new IllegalArgumentException("consumption value");}
        calibration=Calibration.load(calibrationFile(service),p.optString("profile_id",""),base,maxWh);
        double[] scales=calibration.scales();lowScale=scales[0];highScale=scales[1];
        roadScale=Calibration.at(scales,RoadModel.REF_MPS*3.6);roadWhPerM=epp.ev.Profile.Tables.at(base,RoadModel.REF_MPS*3.6)*roadScale;
        for(int i=0;i<base.length;i++)values.put(i,Math.round(base[i]*Calibration.at(scales,epp.ev.Profile.Tables.SPEEDS_KMH[i])*100000.0)/100000.0);
        // the charging curve: once DC sessions have confirmed some of it (ChargeCurve), at even steps of charge with the
        // profile's curve where they haven't; until then the profile's as it is
        chargeCurve=ChargeCurve.load(chargeFile(service),maxWh,acW,dcW);learnedChargeBands=chargeCurve.learnedBands();
        JSONArray ea=cp.getJSONArray("vehicle_energy_axis_wh"),pa=cp.getJSONArray("vehicle_charge_axis_w");
        double[] ex=new double[11],py=new double[11];
        for(int i=0;i<11;i++){ex[i]=ea.getDouble(i);py[i]=pa.getDouble(i);if(Double.isNaN(ex[i]) || Double.isNaN(py[i]) || py[i]<=0 || (i>0 && ex[i]<ex[i-1]))throw new IllegalArgumentException("charging curve");}
        // the profile's curve tells a station holding the car back only for the cars it is for: the long-range IONIQ 5,
        // IONIQ 6 and EV6 (a standard-range battery charges slower, the fallback is another make's car)
        if(p.optString("profile_id","").endsWith("-lr")){chargeCurve.profileE=ex;chargeCurve.profileW=py;}
        double[][] c=chargeCurve.curve(ex,py);
        if(c!=null){
            JSONArray ne=new JSONArray(),np=new JSONArray();
            for(int i=0;i<11;i++){ne.put((int)Math.round(c[0][i]));np.put((int)Math.round(c[1][i]));}
            cp.put("vehicle_energy_axis_wh",ne);cp.put("vehicle_charge_axis_w",np);
        }
        charging=ch.toString();consumption=co.toString();
        bounded(charging);bounded(consumption);
        double aux=co.getJSONObject("vehicle_parameters").getDouble("vehicle_auxiliary_power_w");
        if(Double.isNaN(aux) || Double.isInfinite(aux) || aux<0 || aux>30000)throw new IllegalArgumentException("auxiliary default");
    }
    /** CarPlay's ConnectorType of a DC port type, -1 if not one */
    static int dcType(String t){return t.equals("ccs1")?0:t.equals("ccs2")?1:t.equals("chademo")?3:t.equals("gbt_dc")?5:t.equals("nacs_dc")?7:-1;}
    /** CarPlay's ConnectorType of an AC port type, -1 if not one */
    static int acType(String t){return t.equals("j1772")?2:t.equals("mennekes")?4:t.equals("gbt_ac")?6:t.equals("nacs_ac")?8:-1;}
    /** One learned scale for CarPlay (Iap2ServerApp) and Android Auto (HKMC_GPM), which both run as system: in EPP's
     *  state folder; none (no persistence) off the car. */
    static File calibrationFile(Object service){
        File dir=new File("/data/nemesis/epp/state");
        return dir.isDirectory()?new File(dir,"ev-calibration.json"):null;
    }
    /** the DC charging curve learned, beside the calibration */
    static File chargeFile(Object service){
        File dir=new File("/data/nemesis/epp/state");
        return dir.isDirectory()?new File(dir,"ev-charging.json"):null;
    }
    /** the file's new contents, all or nothing: a temporary file of this process's own (both phones' processes write
     *  the same files), synced, then renamed over it */
    static void writeAtomically(File file,String text) throws IOException {
        File tmp=new File(file.getPath()+"."+pid()+".tmp");
        FileOutputStream out=new FileOutputStream(tmp);
        try{out.write(text.getBytes("UTF-8"));out.getFD().sync();}finally{out.close();}
        if(!tmp.renameTo(file)){tmp.delete();throw new IOException("rename");}
    }
    private static String pid(){
        try{return String.valueOf(Class.forName("android.os.Process").getMethod("myPid").invoke(null));}
        catch(Throwable off){return String.valueOf(System.identityHashCode(VehicleSource.class));}
    }
    /** ns since boot, sleep included (a charging session can outlast the head unit's sleep); System.nanoTime off the car */
    static long elapsedNs(){
        try{return ((Long)Class.forName("android.os.SystemClock").getMethod("elapsedRealtimeNanos").invoke(null)).longValue();}
        catch(Throwable off){return System.nanoTime();}
    }
    public static String readFile(String path) throws Exception {
        InputStream in=new FileInputStream(path);
        try {ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;
            while((n=in.read(b))!=-1){if(out.size()+n>32768)throw new IOException("file too large");out.write(b,0,n);}
            return new String(out.toByteArray(),"UTF-8");
        } finally {in.close();}
    }
    private static byte[] bounded(String value) throws Exception {
        byte[] b=value.getBytes("UTF-8");if(b.length==0 || b.length>=8192 || value.indexOf(0)>=0)throw new IllegalArgumentException("contract length/NUL");return b;
    }
    private int hev(int transaction,Integer flag) throws Exception {
        Class<?> pc=Class.forName("android.os.Parcel"),ib=Class.forName("android.os.IBinder");
        if(binder==null)binder=Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"com.hkmc.micom.hev");
        if(binder==null)throw new IOException("HEV unavailable");
        Object data=pc.getMethod("obtain").invoke(null),reply=pc.getMethod("obtain").invoke(null);
        try {
            pc.getMethod("writeInterfaceToken",String.class).invoke(data,"com.hkmc.hev.IHEVService");
            if(flag!=null)pc.getMethod("writeInt",int.class).invoke(data,flag);
            if(!Boolean.TRUE.equals(ib.getMethod("transact",int.class,pc,pc,int.class).invoke(binder,transaction,data,reply,0)))throw new IOException("HEV refused");
            pc.getMethod("readException").invoke(reply);return ((Integer)pc.getMethod("readInt").invoke(reply)).intValue();
        } finally {pc.getMethod("recycle").invoke(data);pc.getMethod("recycle").invoke(reply);}
    }
    static int auxiliary(int c,int e,int b,int h){
        if(c<0 || c>=65535 || e<0 || e>=255 || b<0 || b>=255 || h<0 || h>=255)throw new IllegalArgumentException("auxiliary raw");
        int w=c*20+e*10+b*20+h*100;if(w>30000)throw new IllegalArgumentException("auxiliary watts");return w;
    }
    public synchronized Snapshot poll() throws Exception {
        int live=-1;Double soc=null,odo=null;Integer range=null;boolean liveAux=false;long sampledNs=0;
        try {
            if(adapter==null){
                ClassLoader parent=(ClassLoader)service.getClass().getMethod("getClassLoader").invoke(service);
                ClassLoader hcan=(ClassLoader)Class.forName("dalvik.system.PathClassLoader").getConstructor(String.class,ClassLoader.class).newInstance("/system/framework/com.hkmc.ext.hcan.jar",parent);
                Class<?> cls=hcan.loadClass("com.hkmc.telematics.hscan.tm_interface.TM_HSCANAdapter");
                adapter=cls.getMethod("getDefaultAdapter",Class.forName("android.content.Context")).invoke(null,service);
            }
            Object s=adapter.getClass().getMethod("remainBatteryPercentage").invoke(adapter);
            Object r=adapter.getClass().getMethod("ableDriveDistance",byte.class).invoke(adapter,Byte.valueOf((byte)0));
            if(!(s instanceof Number) || !(r instanceof Integer))throw new IOException("HSCAN types");
            double pct=((Number)s).doubleValue();int km=((Integer)r).intValue();
            if(Double.isNaN(pct) || Double.isInfinite(pct) || pct<0 || pct>100 || km<0 || km>=2000)throw new IOException("HSCAN bounds");
            soc=Double.valueOf(pct);range=Integer.valueOf(km);sampledNs=System.nanoTime();
            try {
                Object o=adapter.getClass().getMethod("getOdometer",byte.class).invoke(adapter,Byte.valueOf((byte)0));
                double d=((Number)o).doubleValue();if(d>0 && d<2000000)odo=Double.valueOf(d);
            } catch(Exception noOdometer){}
        } catch(Exception failure){adapter=null;}
        try {
            if(hev(27,null)!=2)throw new IOException("CAN generation");
            live=auxiliary(hev(3,0x4f),hev(3,0x24),hev(3,0x33),hev(3,0x43));long now=System.nanoTime();
            Integer held=holdAuxiliary(lastAuxiliary,auxiliaryHeldNs,live,now);
            if(!held.equals(lastAuxiliary)){lastAuxiliary=held;auxiliaryHeldNs=now;}
            liveAux=true;
        } catch(Exception failure){binder=null;}
        if(!fresh(sampledNs,System.nanoTime())){soc=null;range=null;}
        double auxW=live>=0?live:lastAuxiliary!=null?lastAuxiliary.intValue():new JSONObject(consumption).getJSONObject("vehicle_parameters").getDouble("vehicle_auxiliary_power_w");
        long now=System.nanoTime();
        String note=calibration.observe(now,soc,odo,auxW),charged=chargeCurve.observe(elapsedNs(),System.currentTimeMillis(),soc,odo);
        if(charged!=null)note=note==null?charged:note+"; "+charged;
        Snapshot s=encode(minWh,maxWh,charging,consumption,soc,range,lastAuxiliary,liveAux);s.note=note;return s;
    }
    /** Contract changes make Apple Maps re-plan the route, so live auxiliary power is rounded to 100 W
     *  and only replaces the sent value after moving 300 W or more, at most every five minutes. */
    static Integer holdAuxiliary(Integer held,long heldNs,int live,long now){
        int rounded=(live+50)/100*100;
        if(held==null)return Integer.valueOf(rounded);
        if(Math.abs(rounded-held.intValue())>=300 && now-heldNs>=300000000000L)return Integer.valueOf(rounded);
        return held;
    }
    static boolean fresh(long sampled,long now){long age=now-sampled;return sampled!=0 && age>=0 && age<=15000000000L;}
    static Snapshot encode(int min,int max,String ch,String co,Double percent,Integer range,Integer aux,boolean liveAux) throws Exception {
        int[] values={min,max,0,0,0,0,0,0,0};
        if(percent!=null && range!=null){
            double p=percent.doubleValue();int r=range.intValue();
            if(Double.isNaN(p) || Double.isInfinite(p) || p<0 || p>100 || r<0 || r>=2000)throw new IllegalArgumentException("sample");
            int soc=(int)Math.round(p*1000.0);values[2]=(int)(((long)max*soc+50000L)/100000L);values[3]=soc;values[4]=r;values[5]=soc<=20000?1:0;values[7]=1;
            if(soc>0){long full=Math.round((double)r*100000.0/soc);if(full>=r && full<2000){values[6]=(int)full;values[8]=1;}}
        }
        JSONObject consumption=new JSONObject(co);
        if(aux!=null){if(aux.intValue()<0 || aux.intValue()>30000)throw new IllegalArgumentException("auxiliary watts");consumption.getJSONObject("vehicle_parameters").put("vehicle_auxiliary_power_w",aux.doubleValue());}
        return new Snapshot(values,bounded(ch),bounded(consumption.toString()),aux==null?"profile_default":liveAux?"live":"last_known",consumption.getJSONObject("vehicle_parameters").getDouble("vehicle_auxiliary_power_w"));
    }
}
