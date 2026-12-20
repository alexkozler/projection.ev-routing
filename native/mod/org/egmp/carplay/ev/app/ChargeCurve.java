package org.egmp.carplay.ev.app;
// SPDX-License-Identifier: GPL-3.0-or-later
import java.io.*;
import org.json.*;
/** Learns this car's DC charging curve: the battery's charging power in each 5 % band of charge, from DC sessions seen
 *  while a phone's maps are fed (CarPlay subscribed, or an Android Auto session), the car parked (odometer still) and
 *  the charge rising faster than AC gives. At each SOC step (timed halfway between the polls either side of it) a
 *  window reaches back to the latest step at least WINDOW_S earlier; its power, the charge it added x usable capacity
 *  over its time, goes to the band at its middle, so a steady slope comes out unbiased. A session's value for a band is
 *  the mean of its windows there; the file keeps each band's best session (a station can only hold the car back, and
 *  Maps takes the lower of the curve and the station). A band is used once CONFIRM sessions have shown it, so one slow
 *  station or one odd reading can't replace the curve; until then the profile's curve stands. Used from the next start
 *  of the routing process only, never mid-route: contract changes make Apple Maps re-plan. To start again, delete
 *  /data/nemesis/epp/state/ev-charging.json. */
final class ChargeCurve {
    static final int BINS=20,POINTS=11,VERSION=1,CONFIRM=2;
    /** a window: at least this long (each step is timed within half the poll interval: 2.5 s at 5 s, 5 s at 10 s) and this much charge */
    static final double WINDOW_S=90,WINDOW_SOC=1.0;
    /** DC only: above any AC charging (MIN_DC_W, and the car's AC port 25 % over) and at most the DC port 20 % over;
     *  a plug-in hybrid's profile gives its DC port the AC power, so it learns nothing. A step of more than the DC port
     *  could add since the last poll, plus JUMP_SOC, is a correction or a bad reading: the session starts again. A band
     *  on the session's plateau (within PLATEAU of its most) and under LIMITED of the profile's curve there was held
     *  back by the station (or a cold battery): its value is kept but it doesn't count towards confirming the band.
     *  Bands where the car tapered below the plateau are its own and count. */
    static final double MIN_DC_W=25000,JUMP_SOC=0.5,PLATEAU=0.9,LIMITED=0.85;
    /** a step is timed only when the polls either side of it are at most this far apart */
    static final long STEP_NS=15000000000L;
    static final long GAP_NS=60000000000L,SAVE_NS=60000000000L,SESSION_APART_MS=600000L;
    static final int EDGES=256;
    private final File file;
    private final double capacityWh,minW,maxW;
    /** the profile's curve (energy Wh, power W), to tell a band held back by the station; null when the profile isn't
     *  this car's model (another make's car), so every band counts */
    double[] profileE,profileW;
    /** per band (0-5 %, 5-10 % ... 95-100 %): the best session's W, 0 if none; how many sessions showed it; and the
     *  last of those sessions' start (wall clock ms), so the two processes seeing one session count it once */
    final double[] bestW=new double[BINS];
    final int[] sessions=new int[BINS];
    final long[] lastSession=new long[BINS];
    /** this session: its SOC steps (time, charge), its windows' sum and count per band, its bands already counted */
    private final long[] edgeNs=new long[EDGES];
    private final double[] edgeSoc=new double[EDGES],sumW=new double[BINS];
    private final int[] count=new int[BINS];
    private final boolean[] counted=new boolean[BINS];
    private int n,firstBand=-1,lastBand=-1;
    private boolean dirty,active;
    private long savedNs=Long.MIN_VALUE/2,sessionMs;
    private Double prevSoc,startOdo;
    private long prevNs;

    ChargeCurve(File file,double capacityWh,double acW,double dcW){this.file=file;this.capacityWh=capacityWh;minW=Math.max(MIN_DC_W,acW*1.25);maxW=dcW*1.2;}

    static ChargeCurve load(File file,double capacityWh,double acW,double dcW){ChargeCurve c=new ChargeCurve(file,capacityWh,acW,dcW);c.read();return c;}

    /** what the file says now, merged in: the other phone's app may have learned since. A file for another battery
     *  (capacity 5 % off) or that doesn't check out is ignored, and the next save replaces it. */
    private void read(){
        if(file!=null && file.isFile())try {
            JSONObject j=new JSONObject(VehicleSource.readFile(file.getPath()));
            if(j.optInt("version",0)!=VERSION)return;
            double cap=j.getDouble("capacity_wh");if(!(Math.abs(cap-capacityWh)<=capacityWh*0.05))return;
            JSONArray w=j.getJSONArray("best_w"),s=j.getJSONArray("sessions"),l=j.getJSONArray("last_session_ms");
            if(w.length()!=BINS || s.length()!=BINS || l.length()!=BINS)return;
            double[] v=new double[BINS];int[] c=new int[BINS];long[] t=new long[BINS];
            for(int i=0;i<BINS;i++){
                v[i]=w.getDouble(i);c[i]=s.getInt(i);t[i]=l.getLong(i);
                if(!(v[i]==0 || (v[i]>=MIN_DC_W && v[i]<=1000000)) || c[i]<0 || c[i]>1000000 || (v[i]==0 && c[i]!=0))return;
            }
            for(int i=0;i<BINS;i++){
                bestW[i]=Math.max(bestW[i],v[i]);
                if(c[i]>sessions[i]){sessions[i]=c[i];lastSession[i]=t[i];}
            }
        } catch(Exception ignored){}
    }
    boolean confirmed(int b){return sessions[b]>=CONFIRM && bestW[b]>0;}
    int learnedBands(){int k=0;for(int i=0;i<BINS;i++)if(confirmed(i))k++;return k;}

    /** The curve to send: null while no band is confirmed (the profile's curve goes as it is); else at POINTS even steps
     *  of charge (0, 10 ... 100 %), each the mean of the confirmed bands either side of it, else the profile's curve
     *  there. {energy Wh[], power W[]} */
    double[][] curve(double[] energyWh,double[] powerW){
        if(learnedBands()==0)return null;
        double[] e=new double[POINTS],w=new double[POINTS];
        for(int i=0;i<POINTS;i++){
            e[i]=capacityWh*i/(POINTS-1.0);
            int lo=2*i-1,hi=2*i;double sum=0;int k=0;
            if(lo>=0 && confirmed(lo)){sum+=bestW[lo];k++;}
            if(hi<BINS && confirmed(hi)){sum+=bestW[hi];k++;}
            w[i]=k>0?sum/k:interp(energyWh,powerW,e[i]);
        }
        return new double[][]{e,w};
    }
    /** the value at x on a rising axis, held beyond the ends */
    static double interp(double[] x,double[] y,double at){
        if(at<=x[0])return y[0];
        for(int i=1;i<x.length;i++)if(at<=x[i])return x[i]==x[i-1]?y[i]:y[i-1]+(y[i]-y[i-1])*(at-x[i-1])/(x[i]-x[i-1]);
        return y[y.length-1];
    }

    /** One poll's readings (now: elapsed ns since boot, sleep included; wallMs: the wall clock, to tell sessions apart
     *  across processes and boots); a log line when the file changed, else null. A missing reading is skipped: the
     *  session goes on if the next comes within GAP_NS. */
    String observe(long now,long wallMs,Double soc,Double odo){
        if(soc==null || odo==null || Double.isNaN(soc.doubleValue()) || Double.isNaN(odo.doubleValue()))return null;
        double s=soc.doubleValue();
        boolean gap=prevSoc!=null && (now-prevNs<0 || now-prevNs>GAP_NS);
        // more than the DC port could add in the time since the last poll (plus a display step): not charging
        boolean jump=prevSoc!=null && !gap && Math.abs(s-prevSoc.doubleValue())>maxW*((now-prevNs)/1e9)/3600.0/capacityWh*100.0+JUMP_SOC;
        boolean edge=prevSoc!=null && !gap && !jump && s!=prevSoc.doubleValue();
        // a step's time: halfway between the last poll before it and the first after it
        long stepNs=prevNs+(now-prevNs)/2;
        String ended=null;
        if(gap || jump || (active && (s<prevSoc.doubleValue() || Math.abs(odo.doubleValue()-startOdo.doubleValue())>0.05)))ended=restart();
        long since=now-prevNs;
        prevSoc=soc;prevNs=now;
        if(!edge)return ended;
        if(!active){active=true;startOdo=odo;sessionMs=wallMs;}
        // a step after missing readings can't be timed well: no window ends or starts at it (windows reach across it)
        if(since>STEP_NS)return ended;
        if(n==EDGES){System.arraycopy(edgeNs,1,edgeNs,0,n-1);System.arraycopy(edgeSoc,1,edgeSoc,0,n-1);n--;}
        edgeNs[n]=stepNs;edgeSoc[n]=s;n++;
        // the latest earlier step at least WINDOW_S and WINDOW_SOC back: the window's power goes to its middle's band
        for(int i=n-2;i>=0;i--){
            double added=s-edgeSoc[i],seconds=(stepNs-edgeNs[i])/1e9;
            if(seconds<WINDOW_S || added<WINDOW_SOC)continue;
            double w=added/100.0*capacityWh*3600.0/seconds;
            if(w>=minW && w<=maxW){int b=band((s+edgeSoc[i])/2);sumW[b]+=w;count[b]++;dirty=true;if(firstBand<0)firstBand=b;lastBand=b;}
            break;
        }
        if(!dirty || stepNs-savedNs<SAVE_NS)return null;
        savedNs=stepNs;
        return flush(false);
    }
    /** the session's bands it covered whole (its windows went past both edges: not the band it started in, nor the one
     *  it is in or ended in, where a slope would bias the mean) merged into the file: a better value, or one more
     *  session showing the band. A log line if anything changed. */
    private String flush(boolean end){
        dirty=false;
        read();
        StringBuilder log=new StringBuilder();int changed=0;
        for(int b=0;b<BINS;b++){
            if(count[b]==0 || b<=firstBand || b>=lastBand || counted[b] && !end)continue;
            double w=sumW[b]/count[b];boolean change=false;
            if(w>bestW[b]){bestW[b]=w;change=true;}
            // one session counts once per band, however often it saves and whichever process saw it
            boolean held=held(b);
            if(!counted[b] && !held && Math.abs(sessionMs-lastSession[b])>SESSION_APART_MS){sessions[b]++;lastSession[b]=sessionMs;change=true;}
            if(!held)counted[b]=true;
            if(change){changed++;log.append(log.length()>0?" ":"").append(b*5).append("%:").append(Math.round(w/1000)).append("kW").append(held?" (station)":"");}
        }
        if(changed==0)return null;
        save();
        return "charging curve saved: "+log+"; bands confirmed "+learnedBands()+" of "+BINS;
    }
    /** band b, in this session, on the session's plateau and under LIMITED of the profile's curve there */
    boolean held(int b){
        if(profileE==null || count[b]==0)return false;
        double top=0;
        for(int k=firstBand+1;k<lastBand;k++)if(k>=0 && count[k]>0)top=Math.max(top,sumW[k]/count[k]);
        double w=sumW[b]/count[b];
        return w>=PLATEAU*top && w<LIMITED*interp(profileE,profileW,capacityWh*(b+0.5)/BINS);
    }
    /** a session ends (a gap, a jump, the car moving, the charge falling, no reading): what it saw is kept first */
    private String restart(){
        boolean any=false;for(int k=0;k<BINS;k++)if(count[k]>0)any=true;
        String note=any?flush(true):null;
        n=0;firstBand=lastBand=-1;startOdo=null;dirty=false;active=false;
        for(int b=0;b<BINS;b++){sumW[b]=0;count[b]=0;counted[b]=false;}
        return note;
    }
    /** the band a charge level falls in */
    static int band(double soc){return Math.max(0,Math.min(BINS-1,(int)Math.floor(soc/(100.0/BINS))));}
    private void save(){
        if(file==null)return;
        try {
            JSONObject j=new JSONObject();j.put("version",VERSION);j.put("capacity_wh",capacityWh);
            JSONArray w=new JSONArray(),s=new JSONArray(),l=new JSONArray();
            for(int i=0;i<BINS;i++){w.put(Math.round(bestW[i]));s.put(sessions[i]);l.put(lastSession[i]);}
            j.put("best_w",w);j.put("sessions",s);j.put("last_session_ms",l);
            VehicleSource.writeAtomically(file,j.toString());
        } catch(Exception ignored){}
    }
}
