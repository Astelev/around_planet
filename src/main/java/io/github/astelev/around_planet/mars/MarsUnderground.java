package io.github.astelev.around_planet.mars;
import java.util.*;
/** Periodic cheese caverns and winding tunnels. Only numeric lattice data; no worlds/chunks retained. */
public record MarsUnderground(double circumference,long seed) {
 private static final int MIN=-64,STEP_Y=8,NY=36;
 private static long mix(long x){x=(x^(x>>>30))*0xbf58476d1ce4e5b9L;x=(x^(x>>>27))*0x94d049bb133111ebL;return x^(x>>>31);}
 private double random(int x,int y,int z,int salt){return (mix(seed+x*0x632be59bd9b4e019L+y*0x94d049bb133111ebL+z*0x9e3779b97f4a7c15L+salt)>>>11)*0x1.0p-53*2-1;}
 private static double smooth(double t){return t*t*(3-2*t);}private static double lerp(double a,double b,double t){return a+(b-a)*t;}
 private double noise(double x,double y,double z,double size,double vertical,int salt){int cells=Math.max(4,(int)Math.round(circumference/size));double xx=x/circumference*cells,yy=y/vertical,zz=z/size;int ix=(int)Math.floor(xx),iy=(int)Math.floor(yy),iz=(int)Math.floor(zz);double tx=smooth(xx-ix),ty=smooth(yy-iy),tz=smooth(zz-iz);int a=Math.floorMod(ix,cells),b=Math.floorMod(ix+1,cells);double low=lerp(lerp(random(a,iy,iz,salt),random(b,iy,iz,salt),tx),lerp(random(a,iy,iz+1,salt),random(b,iy,iz+1,salt),tx),tz),high=lerp(lerp(random(a,iy+1,iz,salt),random(b,iy+1,iz,salt),tx),lerp(random(a,iy+1,iz+1,salt),random(b,iy+1,iz+1,salt),tx),tz);return lerp(low,high,ty);}
 private double density(double x,double y,double z){double cheese=noise(x,y,z,96,44,201)+.2*noise(x,y,z,48,28,202)-.43,tunnel=.14-Math.max(Math.abs(noise(x,y,z,80,40,203)),Math.abs(noise(x,y,z,80,52,204)));return Math.max(cheese,tunnel);}
 public Chunk chunk(int x,int z){return new Chunk(x,z);}
 public final class Chunk {
  private final int x,z;private final double[] grid=new double[5*5*NY];
  private Chunk(int chunkX,int chunkZ){x=chunkX*16;z=chunkZ*16;for(int yy=0;yy<NY;yy++)for(int zz=0;zz<=4;zz++)for(int xx=0;xx<=4;xx++)grid[index(xx,yy,zz)]=density(x+xx*4,MIN+yy*STEP_Y,z+zz*4);}
  private int index(int xx,int yy,int zz){return (yy*5+zz)*5+xx;}
  public Column column(int worldX,int worldZ,MarsTerrain.Sample surface){int xx=Math.floorMod(worldX,16)/4,zz=Math.floorMod(worldZ,16)/4;double tx=Math.floorMod(worldX,4)/4.0,tz=Math.floorMod(worldZ,4)/4.0;double[] values=new double[NY];for(int yy=0;yy<NY;yy++)values[yy]=lerp(lerp(grid[index(xx,yy,zz)],grid[index(xx+1,yy,zz)],tx),lerp(grid[index(xx,yy,zz+1)],grid[index(xx+1,yy,zz+1)],tx),tz);return new Column(worldX,worldZ,surface,values);}
 }
 public final class Column {
  private final int x,z,water,lava;private final boolean wet,opening;private final MarsTerrain.Sample surface;private final double[] values;
  private Column(int x,int z,MarsTerrain.Sample surface,double[] values){this.x=x;this.z=z;this.surface=surface;this.values=values;wet=noise(x,0,z,320,100,210)>.05;opening=surface.sandDepth()==0&&surface.iceDepth()==0&&surface.boulderHeight()==0&&noise(x,0,z,360,100,211)>.35;water=12+(int)Math.round(12*noise(x,0,z,400,100,212));lava=-47+(int)Math.round(5*noise(x,0,z,320,100,213));}
  private double at(int y){double yy=(y-MIN)/(double)STEP_Y;int index=(int)Math.floor(yy);if(index<0||index>=NY-1)return -1;return lerp(values[index],values[index+1],yy-index);}
  public MarsTerrain.Material materialAt(int y){var original=surface.materialAt(y);if(original!=MarsTerrain.Material.STONE||y<=-60||y>surface.rockHeight()||surface.rockHeight()-y<6&&!opening||at(y)<=0)return original;
   if(y<=lava)return noise(x,y,z,26,18,214)>.25?MarsTerrain.Material.OBSIDIAN:MarsTerrain.Material.BASALT;
   if(wet&&y>-34&&y<=water)return y<water-6&&noise(x,y,z,32,20,215)>.3?MarsTerrain.Material.BLUE_ICE:MarsTerrain.Material.WATER_ICE;
   return MarsTerrain.Material.AIR;
  }
  public int height(){int y=surface.height();while(y>-64&&materialAt(y)==MarsTerrain.Material.AIR)y--;return y+1;}
  public List<MarsTerrain.Layer> layers(){var result=new ArrayList<MarsTerrain.Layer>();int bottom=-64;var current=materialAt(bottom);for(int y=-63;y<=surface.height()+1;y++){var next=materialAt(y);if(next!=current){result.add(new MarsTerrain.Layer(bottom,y,current));bottom=y;current=next;}}if(bottom<surface.height()+1)result.add(new MarsTerrain.Layer(bottom,surface.height()+1,current));return List.copyOf(result);}
 }
}
