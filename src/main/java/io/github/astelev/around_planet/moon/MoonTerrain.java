package io.github.astelev.around_planet.moon;

import io.github.astelev.around_planet.space.PlanetGeometry;

import java.util.*;

/** Deterministic periodic height/biome field shared by worldgen, DH and the orbital atlas. */
public record MoonTerrain(double circumference,long seed) {
  public enum Region {PLAINS,MARE,RIM,BASIN}
  public record Sample(int height,Region region,boolean ice,boolean rock) {
    public Sample(int height,Region region,boolean ice){this(height,region,ice,false);}
  }
  /** Inspection descriptor; generation itself avoids allocating descriptors per column. */
  public record Crater(double x,double z,double radius,double phase,boolean flooded,int family){}
  private static final double[] SPACING={3600,1000,224};
  private static final double[] CHANCE={.58,.72,.64};
  public MoonTerrain {if(!Double.isFinite(circumference)||circumference<=0)throw new IllegalArgumentException("Moon circumference");}
  public static long worldSeed(long seed){return mix(seed^0x6d6f6f6e5f617032L);}
  private static long mix(long x){x=(x^(x>>>30))*0xbf58476d1ce4e5b9L;x=(x^(x>>>27))*0x94d049bb133111ebL;return x^(x>>>31);}
  private double random(int x,int z,int salt){return (mix(seed+x*0x632be59bd9b4e019L+z*0x9e3779b97f4a7c15L+salt)>>>11)*0x1.0p-53;}
  private static double smooth(double a,double b,double x){double t=Math.clamp((x-a)/(b-a),0,1);return t*t*(3-2*t);}
  private double noise(double x,double z,int cells,int salt){
    double xx=x/circumference*cells,zz=z/circumference*cells;int ix=(int)Math.floor(xx),iz=(int)Math.floor(zz);
    double tx=smooth(0,1,xx-ix),tz=smooth(0,1,zz-iz);
    double a=random(Math.floorMod(ix,cells),iz,salt),b=random(Math.floorMod(ix+1,cells),iz,salt),c=random(Math.floorMod(ix,cells),iz+1,salt),d=random(Math.floorMod(ix+1,cells),iz+1,salt);
    return 2*((a+(b-a)*tx)*(1-tz)+(c+(d-c)*tx)*tz)-1;
  }
  private double periodic(double x){return x-Math.floor(x/circumference)*circumference;}
  private int frequency(double metres){return Math.max(4,(int)Math.round(circumference/metres));}
  private int cells(int family){return frequency(SPACING[family]);}
  private static double ridge(double value){double r=1-Math.abs(value);return r*r;}
  private double sea(double x,double z){return smooth(-.15,.25,noise(x,z,8,11));}
  /** Independent massifs, broken hills and dry incised channels, before any impacts. */
  public double bedrock(double worldX,double z){
    double x=periodic(worldX),sea=sea(x,z);
    double wx=x+28*noise(x,z,frequency(600),101),wz=z+28*noise(x,z,frequency(600),102);
    double mountains=smooth(.04,.55,noise(x,z,frequency(2400),103));
    double highlands=88+35*noise(wx,wz,frequency(1100),12)+19*noise(wx,wz,frequency(300),13)
        +mountains*(62*ridge(noise(wx,wz*1.8,frequency(420),104))+23*noise(wx,wz,frequency(110),105));
    double folded=13*ridge(noise(wx,wz*1.6,frequency(90),106))+7*noise(wx,wz,frequency(45),107);
    double rough=3.8*noise(x,z,frequency(25),31)+1.8*noise(x,z,frequency(12),32);
    double channel=Math.pow(1-smooth(.015,.095,Math.abs(noise(wx,wz,frequency(520),108))),2);
    double branches=1-smooth(.01,.065,Math.abs(noise(wx,wz,frequency(190),109)));
    double incision=(27*channel+11*branches)*smooth(-.2,.3,noise(x,z,frequency(1400),110));
    double plains=highlands+folded+rough-incision;
    double mare=60+4.5*noise(x,z,frequency(380),15)+1.8*noise(x,z,frequency(90),16)+rough*.2-incision*.045;
    return plains*(1-sea)+mare*sea;
  }
  /** Bowl, raised ring and a peak in sufficiently large ordinary impacts. */
  public static double relief(double t,double radius){double depth=Math.min(65,18+radius*.10),rim=Math.min(85,22+radius*.12);double bowl=-depth*(1-smooth(.60,.91,t)),ring=rim*Math.exp(-Math.pow((t-1)/.14,2)),peak=radius>=320?(depth+25)*Math.exp(-Math.pow(t/.18,2)):0;return bowl+ring+peak;}
  public static double irregularRelief(double t,double radius,double angle,double phase){double ring=Math.min(85,22+radius*.12)*Math.exp(-Math.pow((t-1)/.14,2));return relief(t,radius)+ring*(.20*Math.sin(7*angle+phase)+.12*Math.sin(13*angle-phase));}
  public static double rays(double t,double radius,double angle,double phase){if(t<=1.02||t>=2.2)return 0;double stripe=Math.pow(Math.max(0,Math.cos(18*angle+phase+.6*Math.sin(3*angle)+.35*Math.sin(t*4+phase))),8);double reach=1.7+.5*(.5+.5*Math.sin(5*angle+phase)),amplitude=.55+.45*(.5+.5*Math.sin(7*angle-phase));return Math.min(24,8+radius*.035)*amplitude*stripe*smooth(1.02,1.2,t)*(1-smooth(1.25,reach,t));}
  private double radius(int wrapped,int gz,int family,double width){double u=random(wrapped,gz,203+family*32);return width*(family==0?.09+.31*u*u:.055+.30*u*u);}
  private boolean flooded(int wrapped,int gz,int family,double radius){return family<2&&radius>=100&&random(wrapped,gz,205+family*32)<(family==0?.32:.18);}
  public List<Crater> cratersNear(double worldX,double z){
    double x=periodic(worldX),image=worldX-x;var result=new ArrayList<Crater>();
    for(int family=0;family<3;family++){
      int n=cells(family),cx=(int)Math.floor(x/circumference*n),cz=(int)Math.floor(z/circumference*n),salt=200+family*32;double width=circumference/n;
      for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++){
        int gx=cx+dx,gz=cz+dz,wrapped=Math.floorMod(gx,n);if(random(wrapped,gz,salt)>CHANCE[family])continue;
        double px=(gx+.15+.7*random(wrapped,gz,salt+1))*width,pz=(gz+.15+.7*random(wrapped,gz,salt+2))*width,r=radius(wrapped,gz,family,width);
        result.add(new Crater(px+image,pz,r,random(wrapped,gz,salt+4)*2*Math.PI,flooded(wrapped,gz,family,r),family));
      }
    }
    return List.copyOf(result);
  }
  public Sample sample(double worldX,double z){
    double x=periodic(worldX),height=bedrock(x,z);Region region=sea(x,z)>=1?Region.MARE:Region.PLAINS;
    double fine=noise(x,z,frequency(38),301),medium=noise(x,z,frequency(105),302),broken=ridge(noise(x,z*1.3,frequency(65),303));
    boolean inCrater=false;
    // Smaller impacts modify the inherited floor rather than replacing it with the original
    // regional elevation. This also puts small craters inside lava-filled large ones.
    for(int family=0;family<3;family++){
      int n=cells(family),cx=(int)Math.floor(x/circumference*n),cz=(int)Math.floor(z/circumference*n),salt=200+family*32;
      double width=circumference/n,weighted=0,total=0,best=1.45,bestRadius=0,ejecta=0;boolean bestFlooded=false;
      for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++){
        int gx=cx+dx,gz=cz+dz,wrapped=Math.floorMod(gx,n);if(random(wrapped,gz,salt)>CHANCE[family])continue;
        double px=(gx+.15+.7*random(wrapped,gz,salt+1))*width,pz=(gz+.15+.7*random(wrapped,gz,salt+2))*width,r=radius(wrapped,gz,family,width);
        double rx=x-px,rz=z-pz,raw=Math.hypot(rx,rz)/r;if(raw>2.55)continue;
        double angle=Math.atan2(rz,rx),phase=random(wrapped,gz,salt+4)*2*Math.PI;
        double t=raw/(1+.065*Math.sin(3*angle+phase)+.035*Math.sin(7*angle-phase)+.02*Math.sin(11*angle+phase));
        ejecta=Math.max(ejecta,rays(t,r,angle,phase));if(t>=1.45)continue;
        boolean flood=flooded(wrapped,gz,family,r);double weight=1-smooth(1.1,1.45,t),change;
        double scale=Math.min(1,r/160),wall=Math.exp(-Math.pow((t-.98)/.25,2));
        double gullies=Math.pow(Math.max(0,Math.sin(17*angle+phase+medium)),6);
        double rimDetail=scale*wall*(19*medium+10*fine-23*gullies);
        if(flood){
          double floor=60+4*(2*random(wrapped,gz,salt+6)-1)+1.4*fine;
          double ring=Math.min(90,22+r*.12)*Math.exp(-Math.pow((t-1)/.14,2))*(1+.24*Math.sin(7*angle+phase));
          double inner=1-smooth(.60,.94,t);
          change=(floor-height)*inner+(ring+rimDetail)*(1-inner);
        }else{
          double floorDetail=scale*(1-smooth(.65,.9,t))*(12*medium+7*fine+8*broken);
          double peakDetail=r>=320?Math.exp(-Math.pow(t/.22,2))*Math.min(50,r*.045)*(broken+.4*medium):0;
          change=irregularRelief(t,r,angle,phase)*Math.min(1,r/95)+rimDetail+floorDetail+peakDetail;
        }
        weighted+=change*weight;total+=weight;
        if(t<best){best=t;bestRadius=r;bestFlooded=flood;}
      }
      height+=weighted/Math.max(1,total)+ejecta;
      if(bestRadius>0){inCrater=true;if(best<.60&&bestFlooded)region=Region.MARE;else if(best<.78)region=bestRadius>=320&&best<.18&&!bestFlooded?Region.RIM:Region.BASIN;else region=Region.RIM;}
      else if(ejecta>1&&region==Region.MARE)region=Region.PLAINS;
    }
    double rock=boulders(x,z);height+=rock;
    // Classification never clamps height: clamping at a biome threshold makes vertical seams.
    if(region==Region.MARE&&(height<50||height>70))region=inCrater?Region.BASIN:Region.PLAINS;
    boolean ice=region==Region.BASIN&&Math.abs(z)>circumference*.205&&noise(x,z,192,29)>-.35;
    return new Sample((int)Math.round(Math.clamp(height,-35,304)),region,ice,rock>.65&&!ice);
  }
  private double boulders(double x,double z){
    int n=frequency(24),cx=(int)Math.floor(x/circumference*n),cz=(int)Math.floor(z/circumference*n);double width=circumference/n,best=0;
    for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++){
      int gx=cx+dx,gz=cz+dz,w=Math.floorMod(gx,n);if(random(w,gz,401)>.24)continue;
      for(int i=0;i<3;i++){
        double px=(gx+.25+.5*random(w,gz,402+i*5))*width,pz=(gz+.25+.5*random(w,gz,403+i*5))*width;
        double radius=.8+2.4*random(w,gz,404+i*5),r=Math.hypot((x-px)/radius,(z-pz)/(radius*.8));
        if(r<1)best=Math.max(best,(1.1+4.6*random(w,gz,405+i*5))*Math.pow(1-r*r,.65));
      }
    }
    return best;
  }
  public static int color(Sample s){return s.ice?0xcbdde4:switch(s.region){case PLAINS->0xaaa8a3;case MARE->0x676972;case RIM->0xc0bcb4;case BASIN->0x8b8884;};}
  public int color(double nx,double ny,double nz){return color(sample(PlanetGeometry.longitude(nx,ny)/(2*Math.PI)*circumference,PlanetGeometry.southAngle(nz)/(2*Math.PI)*circumference));}
}
