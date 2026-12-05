package io.github.astelev.around_planet.mars;

/** First-pass periodic desert geology shared by chunks and the orbital atlas; no world reads. */
public record MarsTerrain(double circumference,long seed) {
    public enum Region {DUNES,CRATERS,MOUNTAINS,LAKE,RIVER,POLAR}
    public record Sample(int height,Region region,boolean buriedIce,boolean dryIce){}
    public MarsTerrain{if(!Double.isFinite(circumference)||circumference<512)throw new IllegalArgumentException("Mars circumference");}
    public static long worldSeed(long seed){return mix(seed^0x6d6172735f617031L);}
    private static long mix(long x){x=(x^(x>>>30))*0xbf58476d1ce4e5b9L;x=(x^(x>>>27))*0x94d049bb133111ebL;return x^(x>>>31);}
    private double random(int x,int z,int salt){return (mix(seed+x*0x632be59bd9b4e019L+z*0x9e3779b97f4a7c15L+salt)>>>11)*0x1.0p-53;}
    private static double smooth(double a,double b,double x){double t=Math.clamp((x-a)/(b-a),0,1);return t*t*(3-2*t);}
    private int frequency(double size){return Math.max(4,(int)Math.round(circumference/size));}
    private double noise(double x,double z,double size,int salt){int cells=frequency(size);double xx=x/circumference*cells,zz=z/circumference*cells;int ix=(int)Math.floor(xx),iz=(int)Math.floor(zz);double tx=smooth(0,1,xx-ix),tz=smooth(0,1,zz-iz);double a=random(Math.floorMod(ix,cells),iz,salt),b=random(Math.floorMod(ix+1,cells),iz,salt),c=random(Math.floorMod(ix,cells),iz+1,salt),d=random(Math.floorMod(ix+1,cells),iz+1,salt);return 2*((a+(b-a)*tx)*(1-tz)+(c+(d-c)*tx)*tz)-1;}
    public Sample sample(double worldX,double z){
        double x=worldX-Math.floor(worldX/circumference)*circumference;
        double warp=34*noise(x,z,500,3),mountain=smooth(.05,.48,noise(x,z,2100,4));
        double lake=1-smooth(-.52,-.30,noise(x,z,2600,5));
        double channel=1-smooth(.012,.065,Math.abs(noise(x+warp,z,740,6))),branch=1-smooth(.008,.04,Math.abs(noise(x,z+warp,270,7)));
        double dunes=(.5+.5*Math.sin(2*Math.PI*x/(circumference/frequency(65))+2.6*noise(x,z,180,8)+z*.018));dunes=dunes*dunes;
        double height=80+18*noise(x,z,900,9)+7*noise(x,z,210,10)+11*dunes;
        height+=mountain*(85*Math.pow(1-Math.abs(noise(x,z,450,11)),2)+25*noise(x,z,90,12));
        height=height*(1-lake)+(49+2*noise(x,z,130,13))*lake;
        height-=(24*channel+8*branch)*(1-lake*.85);height+=2.4*noise(x,z,25,14)+noise(x,z,10,15);
        double craterWeight=0;
        for(int family=0;family<2;family++){
            int cells=frequency(family==0?2800:650);double width=circumference/cells;int cx=(int)Math.floor(x/width),cz=(int)Math.floor(z/width);
            for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++){
                int gx=cx+dx,gz=cz+dz,w=Math.floorMod(gx,cells),salt=100+family*16;if(random(w,gz,salt)>.52)continue;
                double px=(gx+.15+.7*random(w,gz,salt+1))*width,pz=(gz+.15+.7*random(w,gz,salt+2))*width,r=width*(.07+.24*Math.pow(random(w,gz,salt+3),2));
                double angle=Math.atan2(z-pz,x-px),t=Math.hypot(x-px,z-pz)/(r*(1+.04*Math.sin(5*angle+random(w,gz,salt+4)*6.28)));if(t>1.6)continue;
                double bowl=-Math.min(42,8+r*.1)*(1-smooth(.56,.94,t)),rim=Math.min(48,9+r*.09)*Math.exp(-Math.pow((t-1)/.13,2))*(1+.20*Math.sin(angle*7)+.12*Math.sin(angle*13));
                height+=(bowl+rim)*(1-lake*.8);craterWeight=Math.max(craterWeight,1-smooth(1.05,1.6,t));
            }
        }
        double polar=smooth(.78,.93,Math.abs(z)/(circumference/4));height+=polar*(8+3*noise(x,z,160,20));
        Region region=polar>.5?Region.POLAR:craterWeight>.5?Region.CRATERS:lake>.65?Region.LAKE:channel>.65?Region.RIVER:mountain>.45?Region.MOUNTAINS:Region.DUNES;
        boolean ice=polar>.2||noise(x,z,200,30)>.05;
        return new Sample((int)Math.clamp(Math.round(height),8,260),region,ice,polar>.5&&noise(x,z,18,31)>-.1);
    }
    public static int color(Sample s){return switch(s.region()){case POLAR->s.dryIce()?0xd9e2dd:0xbac8cd;case LAKE->0xc69b71;case RIVER->0x885b45;case MOUNTAINS->0x9d5736;case CRATERS->0xb56b43;case DUNES->0xc87c44;};}
}
