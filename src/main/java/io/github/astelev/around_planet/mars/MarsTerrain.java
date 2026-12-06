package io.github.astelev.around_planet.mars;

/** First-pass periodic desert geology shared by chunks and the orbital atlas; no world reads. */
public record MarsTerrain(double circumference,long seed) {
    public enum Region {DUNES,CRATERS,MOUNTAINS,LAKE,RIVER,POLAR}
    public enum Material {AIR,BEDROCK,STONE,SAND,WATER_ICE,DRY_ICE,BLUE_ICE,BASALT,OBSIDIAN}
    public record Layer(int bottom,int top,Material material){}
    public record Sample(int height,Region region,boolean buriedIce,boolean dryIce,int sandDepth,int boulderHeight,boolean canyonFloor,int iceDepth,int iceBandPhase){
        public int groundHeight(){return height-boulderHeight;}
        public int rockHeight(){return groundHeight()-sandDepth-iceDepth;}
        public Material materialAt(int y){
            if(y>height)return Material.AIR;if(y<=-61)return Material.BEDROCK;
            if(y>groundHeight())return Material.STONE;
            if(y>rockHeight()+sandDepth){boolean band=y>=rockHeight()+sandDepth+5&&y<=groundHeight()-6&&Math.floorMod(y+iceBandPhase,20)<3;return dryIce&&y>groundHeight()-4||band?Material.DRY_ICE:Material.WATER_ICE;}
            if(y>rockHeight())return Material.SAND;
            if(buriedIce&&y<=rockHeight()-9&&y>rockHeight()-17)return Material.WATER_ICE;
            return Material.STONE;
        }
        public java.util.List<Layer> layers(){
            var cuts=new java.util.TreeSet<Integer>();for(int y:new int[]{-64,-60,rockHeight()-16,rockHeight()-8,rockHeight()+1,rockHeight()+sandDepth+1,groundHeight()-Math.min(4,iceDepth)+1,groundHeight()+1,height+1})cuts.add(y);
            int low=rockHeight()+sandDepth+5,high=groundHeight()-5;
            if(low<high){cuts.add(low);cuts.add(high);for(int y=Math.floorDiv(low+iceBandPhase,20)*20-iceBandPhase;y<high;y+=20){if(y>low)cuts.add(y);if(y+3>low&&y+3<high)cuts.add(y+3);}}
            var layers=new java.util.ArrayList<Layer>();int bottom=-64;
            for(int top:cuts){top=Math.min(top,height+1);if(top<=bottom)continue;layers.add(new Layer(bottom,top,materialAt(bottom)));bottom=top;}
            return java.util.List.copyOf(layers);
        }
    }
    private record Stone(double height,Region region,double polar,double dunes,double river){}
    private record Profile(double height,int rock,int sand,int ice,Region region,double polar,boolean canyonFloor,boolean fullIce){}
    public MarsTerrain{if(!Double.isFinite(circumference)||circumference<512)throw new IllegalArgumentException("Mars circumference");}
    public static long worldSeed(long seed){return mix(seed^0x6d6172735f617031L);}
    private static long mix(long x){x=(x^(x>>>30))*0xbf58476d1ce4e5b9L;x=(x^(x>>>27))*0x94d049bb133111ebL;return x^(x>>>31);}
    private double random(int x,int z,int salt){return (mix(seed+x*0x632be59bd9b4e019L+z*0x9e3779b97f4a7c15L+salt)>>>11)*0x1.0p-53;}
    private static double smooth(double a,double b,double x){double t=Math.clamp((x-a)/(b-a),0,1);return t*t*(3-2*t);}
    private int frequency(double size){return Math.max(4,(int)Math.round(circumference/size));}
    private double noise(double x,double z,double size,int salt){int cells=frequency(size);double xx=x/circumference*cells,zz=z/circumference*cells;int ix=(int)Math.floor(xx),iz=(int)Math.floor(zz);double tx=smooth(0,1,xx-ix),tz=smooth(0,1,zz-iz);double a=random(Math.floorMod(ix,cells),iz,salt),b=random(Math.floorMod(ix+1,cells),iz,salt),c=random(Math.floorMod(ix,cells),iz+1,salt),d=random(Math.floorMod(ix+1,cells),iz+1,salt);return 2*((a+(b-a)*tx)*(1-tz)+(c+(d-c)*tx)*tz)-1;}
    private Stone stone(double worldX,double z){
        double x=worldX-Math.floor(worldX/circumference)*circumference;
        double warp=34*noise(x,z,500,3),mountain=smooth(.05,.48,noise(x,z,2100,4));
        double lake=1-smooth(-.52,-.30,noise(x,z,2600,5));
        double shelf=1+.22*noise(x,z,230,42);
        double d=Math.abs(noise(x+warp,z,740,6))/shelf,b=Math.abs(noise(x,z+warp,270,7))/shelf;
        // Broad banks, an intermediate bench, then the steeper inner bed. Widths vary along the valley.
        double main=.38*(1-smooth(.07,.20,d))+.62*(1-smooth(.018,.065,d));
        double branch=.38*(1-smooth(.025,.075,b))+.62*(1-smooth(.009,.024,b));
        double channel=Math.max(main,branch*.85),river=channel*(1-smooth(.12,.55,mountain));
        double dunes=(.5+.5*Math.sin(2*Math.PI*x/(circumference/frequency(65))+2.6*noise(x,z,180,8)+z*.018));dunes=dunes*dunes;
        double regional=80+18*noise(x,z,900,9)+7*noise(x,z,210,10);
        double base=regional*(1-lake)+(55+2*noise(x,z,130,13))*lake;
        double depth=17+7*noise(x,z,1600,40);
        double floor=Math.max(46,base-depth);
        double height=base*(1-river)+floor*river;
        height+=mountain*(85*Math.pow(1-Math.abs(noise(x,z,450,11)),2)+25*noise(x,z,90,12));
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
        double distance=iceDistance(x,z),polar=smooth(0,128,distance);
        Region region=distance>0?Region.POLAR:craterWeight>.5?Region.CRATERS:mountain>.45?Region.MOUNTAINS:river>.65?Region.RIVER:lake>.65?Region.LAKE:Region.DUNES;
        double duneMask=(1-smooth(.08,.45,mountain))*(1-smooth(.15,.65,lake))*(1-smooth(.1,.5,craterWeight))*(1-smooth(.05,.4,river))*(1-polar);
        return new Stone(Math.clamp(height,8,210),region,polar,dunes*18*duneMask,river);
    }
    /** Signed distance from the local ice edge, in blocks. Longitudes remain periodic. */
    public double iceDistance(double x,double z){double side=z<0?-1:1;double edge=circumference*.195+16*noise(x,side*100,850,60)+6*noise(x,side*100,260,61);return Math.abs(z)-edge;}
    public static double iceRise(double distance,double target){return Math.clamp(distance,0,Math.max(0,target));}
    private static final ThreadLocal<SandCache> SAND=ThreadLocal.withInitial(SandCache::new);
    private static final class SandCache {
        long seed;double circumference=Double.NaN;
        final java.util.LinkedHashMap<Long,Double> values=new java.util.LinkedHashMap<>(256,.75f,true){@Override protected boolean removeEldestEntry(java.util.Map.Entry<Long,Double> eldest){return size()>4096;}};
        double node(MarsTerrain t,int ix,int iz){if(seed!=t.seed||circumference!=t.circumference){values.clear();seed=t.seed;circumference=t.circumference;}ix=Math.floorMod(ix,(int)Math.round(circumference/32));long key=((long)ix<<32)^(iz&0xffffffffL);var old=values.get(key);if(old!=null)return old;double value=t.sandNode(ix*(circumference/Math.round(circumference/32)),iz*(circumference/Math.round(circumference/32)));values.put(key,value);return value;}
    }
    private double sandNode(double x,double z){var p=stone(x,z);double slope=Math.max(Math.abs(stone(x+2,z).height()-p.height()),Math.abs(stone(x,z+2).height()-p.height()))/2;
        double low=Math.max(1-smooth(62,68,p.height()),smooth(.4,.8,p.river()));if(p.region()==Region.LAKE)low=1;
        return Math.max(p.dunes(),4*low)*(1-smooth(.2,.55,slope))*(1-p.polar());
    }
    /** Cubic interpolation of bounded deposits limits thickness changes to <= one block per horizontal step. */
    private double sand(double x,double z){x=x-Math.floor(x/circumference)*circumference;double width=circumference/Math.round(circumference/32),gx=x/width,gz=z/width;int ix=(int)Math.floor(gx),iz=(int)Math.floor(gz);double tx=smooth(0,1,gx-ix),tz=smooth(0,1,gz-iz);var cache=SAND.get();double a=cache.node(this,ix,iz),b=cache.node(this,ix+1,iz),c=cache.node(this,ix,iz+1),d=cache.node(this,ix+1,iz+1);return (a+(b-a)*tx)*(1-tz)+(c+(d-c)*tx)*tz;}
    private Profile profile(double x,double z){
        var p=stone(x,z);int rock=(int)Math.round(p.height()),sand=(int)Math.round(sand(x,z));
        double cap=228+14*noise(x,z,850,20)+5*noise(x,z,160,21),target=Math.max(4,cap-rock-sand);
        int ice=(int)Math.round(iceRise(iceDistance(x,z),target));
        return new Profile(rock+sand+ice,rock,sand,ice,p.region(),p.polar(),p.river()>.95&&p.region()==Region.RIVER&&p.polar()<.05,ice>0&&ice>=Math.round(target));
    }
    public Region region(double x,double z){return stone(x,z).region();}
    public double elevation(double x,double z){return profile(x,z).height();}
    public Sample sample(double worldX,double z){
        double x=worldX-Math.floor(worldX/circumference)*circumference;
        var p=profile(x,z);int ground=(int)Math.round(p.height());
        int rock=p.ice()>0?0:boulder(x,z,ground,p.polar());
        return new Sample(ground+rock,p.region(),p.polar()>.2||noise(x,z,200,30)>.05,p.fullIce()&&noise(x,z,18,31)>-.1,p.sand(),rock,p.canyonFloor(),p.ice(),(int)Math.round(4*noise(x,z,850,62)));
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
    public static int color(Sample s){if(s.iceDepth()>0)return s.dryIce()?0xd9e2dd:0xbac8cd;if(s.boulderHeight()>0||s.sandDepth()==0)return 0xa9603b;return switch(s.region()){case POLAR->s.dryIce()?0xd9e2dd:0xbac8cd;case LAKE->0xc69b71;case RIVER->0x885b45;case MOUNTAINS->0x9d5736;case CRATERS->0xb56b43;case DUNES->0xc87c44;};}
}
