package org.egmp.carplay.ev.app;
// SPDX-License-Identifier: GPL-3.0-or-later
import java.io.*;
import org.json.*;
/** Learns how this car differs from its model's table (epp.ev.Profile.Tables), as two scales: one for slow driving
 *  (LOW_KMH and below: rolling, stop and go) and one for fast driving (HIGH_KMH and above: air drag), linear
 *  between. Each window runs from one SOC step to another (so the 0.5 % display resolution adds no error) and
 *  measures SOC steps x usable capacity, minus the live auxiliary energy (Apple models that separately), against
 *  what the table says for its distance at its average speed, stops included, as Apple uses it for a route step.
 *  The scales are a least-squares fit over the windows, pulled towards 1 by PRIOR_WH of agreeing driving, so a few
 *  windows at one speed can't move the other end. A learned scale is used only from the next start of the routing
 *  process, never mid-route: contract changes make Apple Maps re-plan. */
final class Calibration {
    /** MIN_SCALE: learning never takes more than 15 % off the table (the table is its model's mean; the lightest trims
     *  are about 11 % under it), so easy driving can't promise too much range */
    static final double MIN_SCALE=0.85,MAX_SCALE=1.35,READY_KM=30,READY_WH=5000,MEMORY_KM=1000,PRIOR_WH=3000;
    static final double WINDOW_KM=5,WINDOW_SOC=2.0,MIN_WH_KM=60,MAX_WH_KM=450;
    static final double LOW_KMH=45,HIGH_KMH=110;
    static final long GAP_NS=30000000000L;
    static final int VERSION=3;   // 3: the EV6 LR table changed, so scales learned against the old one don't apply
    private final File file;
    private final String table;
    private final double[] base;
    private final double capacityWh;
    /** the fit's sums: km and Wh measured, and per window p (the table's Wh) with its low and high weights l, h:
     *  pll = sum p l l, plh = sum p l h, phh = sum p h h, ml = sum m l, mh = sum m h */
    double km,wh,pll,plh,phh,ml,mh;
    private long startNs;
    private Double prevSoc,startSoc,startOdo;
    private long lastNs;
    private double auxWh;

    Calibration(File file,String table,double[] base,double capacityWh){this.file=file;this.table=table;this.base=base;this.capacityWh=capacityWh;}

    static Calibration load(File file,String table,double[] base,double capacityWh){
        Calibration c=new Calibration(file,table,base,capacityWh);c.read();return c;
    }
    /** what the file says now: the other phone's app may have learned since. A file from before 1.3.0 (one scale against
     *  another table) or for another table starts the learning again. */
    private void read(){
        if(file!=null && file.isFile())try {
            JSONObject j=new JSONObject(VehicleSource.readFile(file.getPath()));
            if(j.optInt("version",1)!=VERSION || !table.equals(j.optString("table","")))return;
            double[] v={j.getDouble("km"),j.getDouble("wh"),j.getDouble("pll"),j.getDouble("plh"),j.getDouble("phh"),j.getDouble("ml"),j.getDouble("mh")};
            for(int i=0;i<v.length;i++)if(Double.isNaN(v[i]) || Double.isInfinite(v[i]) || v[i]<0 || v[i]>1e9)return;
            km=v[0];wh=v[1];pll=v[2];plh=v[3];phh=v[4];ml=v[5];mh=v[6];
        } catch(Exception ignored){}
    }
    /** the high-speed weight at a speed: 0 at LOW_KMH and below, 1 at HIGH_KMH and above */
    static double high(double kmh){return Math.max(0,Math.min(1,(kmh-LOW_KMH)/(HIGH_KMH-LOW_KMH)));}
    boolean ready(){return km>=READY_KM && wh>=READY_WH;}
    /** {low, high}: the fit, each kept within MIN_SCALE and MAX_SCALE */
    double[] target(){
        double a=pll+PRIOR_WH,b=plh,d=phh+PRIOR_WH,x=ml+PRIOR_WH,y=mh+PRIOR_WH,det=a*d-b*b;
        double lo=1,hi=1;
        if(det>0){lo=(x*d-b*y)/det;hi=(a*y-b*x)/det;}
        return new double[]{clamp(lo),clamp(hi)};
    }
    private static double clamp(double s){return Double.isNaN(s)?1.0:Math.max(MIN_SCALE,Math.min(MAX_SCALE,s));}
    /** {low, high} to use: {1, 1} until READY_KM and READY_WH have been driven */
    double[] scales(){return ready()?target():new double[]{1.0,1.0};}
    /** the scale at a speed */
    static double at(double[] s,double kmh){double h=high(kmh);return s[0]*(1-h)+s[1]*h;}

    /** One poll's readings; returns a log line when a window closed, else null. */
    String observe(long now,Double soc,Double odo,double auxW){
        if(soc==null || odo==null || Double.isNaN(soc.doubleValue()) || Double.isNaN(odo.doubleValue())){reset();prevSoc=null;return null;}
        boolean edge=prevSoc!=null && soc.doubleValue()!=prevSoc.doubleValue();
        prevSoc=soc;
        if(startSoc!=null){
            long dt=now-lastNs;
            double dist=odo.doubleValue()-startOdo.doubleValue();
            if(dt<0 || dt>GAP_NS || soc.doubleValue()>startSoc.doubleValue() || dist<0 || dist>100)reset();
            else {auxWh+=auxW*dt/3600e9;lastNs=now;}
        }
        if(!edge)return null;
        String note=null;
        if(startSoc!=null){
            double drop=startSoc.doubleValue()-soc.doubleValue(),dist=odo.doubleValue()-startOdo.doubleValue();
            if(drop<WINDOW_SOC || dist<WINDOW_KM)return null;   // keep the window open
            double driveWh=drop/100.0*capacityWh-auxWh,whKm=driveWh/dist,hours=(now-startNs)/3600e9;
            double kmh=hours>0?dist/hours:0;
            if(whKm>=MIN_WH_KM && whKm<=MAX_WH_KM && kmh>0 && kmh<=200){
                double p=epp.ev.Profile.Tables.at(base,kmh)*dist*1000,h=high(kmh),l=1-h;
                read();
                km+=dist;wh+=driveWh;pll+=p*l*l;plh+=p*l*h;phh+=p*h*h;ml+=driveWh*l;mh+=driveWh*h;
                if(km>MEMORY_KM){double f=MEMORY_KM/km;km*=f;wh*=f;pll*=f;plh*=f;phh*=f;ml*=f;mh*=f;}
                save();
                double[] s=target();
                note=String.format(java.util.Locale.US,"calibration window km=%.1f kmh=%.0f soc_drop=%.1f aux_wh=%.0f wh_km=%.1f table_wh_km=%.1f learned_km=%.0f scale_low=%.3f scale_high=%.3f ready=%b",
                        dist,kmh,drop,auxWh,whKm,p/dist,km,s[0],s[1],ready());
            } else note=String.format(java.util.Locale.US,"calibration window discarded wh_km=%.1f km=%.1f kmh=%.0f",whKm,dist,kmh);
        }
        startSoc=soc;startOdo=odo;lastNs=startNs=now;auxWh=0;
        return note;
    }
    private void reset(){startSoc=null;startOdo=null;auxWh=0;}
    private void save(){
        if(file==null)return;
        try {
            double[] s=target();
            JSONObject j=new JSONObject();j.put("version",VERSION);j.put("table",table);j.put("km",km);j.put("wh",wh);
            j.put("pll",pll);j.put("plh",plh);j.put("phh",phh);j.put("ml",ml);j.put("mh",mh);j.put("scale_low",s[0]);j.put("scale_high",s[1]);
            VehicleSource.writeAtomically(file,j.toString());
        } catch(Exception ignored){}
    }
}
