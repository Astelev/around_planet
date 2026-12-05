package io.github.astelev.around_planet.mars;

/** First-pass periodic desert geology shared by chunks and the orbital atlas; no world reads. */
public record MarsTerrain(double circumference,long seed) {
    public enum Region {DUNES,CRATERS,MOUNTAINS,LAKE,RIVER,POLAR}
    public record Sample(int height,Region region,boolean buriedIce,boolean dryIce,int sandDepth,int boulderHeight,boolean canyonFloor){public int groundHeight(){return height-boulderHeight;}}
    private record Profile(double height,Region region,double polar,boolean canyonFloor){}
    public MarsTerrain{if(!Double.isFinite(circumference)||circumference<512)throw new IllegalArgumentException("Mars circumference");}
    public static long worldSeed(long seed){return mix(seed^0x6d6172735f617031L);}
    private static long mix(long x){x=(x^(x>>>30))*0xbf58476d1ce4e5b9L;x=(x^(x>>>27))*0x94d049bb133111ebL;return x^(x>>>31);}
    private double random(int x,int z,int salt){return (mix(seed+x*0x632be59bd9b4e019L+z*0x9e3779b97f4a7c15L+salt)>>>11)*0x1.0p-53;}
    private static double smooth(double a,double b,double x){double t=Math.clamp((x-a)/(b-a),0,1);return t*t*(3-2*t);}
    private int frequency(double size){return Math.max(4,(int)Math.round(circumference/size));}
    private double noise(double x,double z,double size,int salt){int cells=frequency(size);double xx=x/circumference*cells,zz=z/circumference*cells;int ix=(int)Math.floor(xx),iz=(int)Math.floor(zz);double tx=smooth(0,1,xx-ix),tz=smooth(0,1,zz-iz);double a=random(Math.floorMod(ix,cells),iz,salt),b=random(Math.floorMod(ix+1,cells),iz,salt),c=random(Math.floorMod(ix,cells),iz+1,salt),d=random(Math.floorMod(ix+1,cells),iz+1,salt);return 2*((a+(b-a)*tx)*(1-tz)+(c+(d-c)*tx)*tz)-1;}
    private Profile profile(double worldX,double z){
        double x=worldX-Math.floor(worldX/circumference)*circumference;
        double warp=34*noise(x,z,500,3),mountain=smooth(.05,.48,noise(x,z,2100,4));
        double lake=1-smooth(-.52,-.30,noise(x,z,2600,5));
        double main=1-smooth(.022,.18,Math.abs(noise(x+warp,z,740,6))),branch=1-smooth(.012,.07,Math.abs(noise(x,z+warp,270,7)));double channel=Math.max(main,branch);
        double dunes=(.5+.5*Math.sin(2*Math.PI*x/(circumference/frequency(65))+2.6*noise(x,z,180,8)+z*.018));dunes=dunes*dunes;
        double height=80+18*noise(x,z,900,9)+7*noise(x,z,210,10)+18*dunes*(1-mountain)*(1-lake);
        height+=mountain*(85*Math.pow(1-Math.abs(noise(x,z,450,11)),2)+25*noise(x,z,90,12));
        height=height*(1-lake)+(49+2*noise(x,z,130,13))*lake;
        height+=2.4*noise(x,z,25,14)+noise(x,z,10,15);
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
        // Cut AFTER dunes, mountains and impact rims: the canyon floor has its own altitude.
        double floor=28+5*noise(x,z,1800,40)+1.5*noise(x,z,120,41);
        height=height*(1-channel)+floor*channel;
        double polar=smooth(.78,.93,Math.abs(z)/(circumference/4));
        double cap=228+14*noise(x,z,850,20)+5*noise(x,z,160,21);
        height=Math.min(210,height)*(1-polar)+cap*polar;
        Region region=polar>.5?Region.POLAR:channel>.65?Region.RIVER:craterWeight>.5?Region.CRATERS:lake>.65?Region.LAKE:mountain>.45?Region.MOUNTAINS:Region.DUNES;
        return new Profile(Math.clamp(height,8,260),region,polar,channel>.999&&polar<.05);
    }
    public Region region(double x,double z){return profile(x,z).region();}
    public double elevation(double x,double z){return profile(x,z).height();}
    public Sample sample(double worldX,double z){
        double x=worldX-Math.floor(worldX/circumference)*circumference;
        var p=profile(x,z);int ground=(int)Math.round(p.height());
        // Two short finite differences expose cliff faces without sampling full columns or chunks.
        double slope=Math.max(Math.abs(profile(x+2,z).height()-p.height()),Math.abs(profile(x,z+2).height()-p.height()))/2;
        boolean sand=(p.region()==Region.DUNES||ground<65||p.region()==Region.LAKE)&&slope<.55&&p.polar()<.2;
        int depth=sand?(int)Math.clamp(Math.round((.8-slope)*6),1,4):0;
        int rock=boulder(x,z,ground,p.polar());
        return new Sample(ground+rock,p.region(),p.polar()>.2||noise(x,z,200,30)>.05,p.polar()>.5&&noise(x,z,18,31)>-.1,depth,rock,p.canyonFloor());
    }
    private int boulder(double x,double z,int ground,double polar){
        if(polar>.2)return 0;int cells=frequency(72);double width=circumference/cells;int cx=(int)Math.floor(x/width),cz=(int)Math.floor(z/width),top=ground;
        for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++){
            int gx=cx+dx,gz=cz+dz,w=Math.floorMod(gx,cells);if(random(w,gz,70)>.38)continue;
            double px=(gx+.15+.7*random(w,gz,71))*width,pz=(gz+.15+.7*random(w,gz,72))*width,r=1.5+4.5*random(w,gz,73),a=(x-px)/r,b=(z-pz)/(r*(.7+.6*random(w,gz,74))),d=a*a+b*b;
            if(d>=1)continue;var center=profile(px,pz);if(center.polar()>.2||Math.max(Math.abs(profile(px+3,pz).height()-center.height()),Math.abs(profile(px,pz+3).height()-center.height()))/3>.45)continue;
            int y=(int)Math.round(center.height()-1+Math.sqrt(1-d)*(2+5*random(w,gz,75)));
            top=Math.max(top,Math.min(ground+9,y));
        }
        return Math.max(0,top-ground);
    }
    public static int color(Sample s){if(s.region()!=Region.POLAR&&(s.boulderHeight()>0||s.sandDepth()==0))return 0xa9603b;return switch(s.region()){case POLAR->s.dryIce()?0xd9e2dd:0xbac8cd;case LAKE->0xc69b71;case RIVER->0x885b45;case MOUNTAINS->0x9d5736;case CRATERS->0xb56b43;case DUNES->0xc87c44;};}
}
