package io.github.astelev.around_planet.moon;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
class MoonTerrainTest {
 private final MoonTerrain t=new MoonTerrain(131072*.2724,MoonTerrain.worldSeed(12345));
 @Test void allFourLandformsAndPolarIceExist(){var seen=EnumSet.noneOf(MoonTerrain.Region.class);int ice=0;for(int z=0;z<128;z++)for(int x=0;x<256;x++){var s=t.sample((x/256.0-.5)*t.circumference(),(z/128.0-.5)*t.circumference()/2);seen.add(s.region());if(s.ice())ice++;}assertEquals(4,seen.size());assertTrue(ice>0);}
 @Test void mareIsDryFlatNearSixtyWhilePlainsHaveRelief(){int mare=0,min=300,max=-64;for(int z=-8000;z<8000;z+=87)for(int x=-16000;x<16000;x+=91){var s=t.sample(x,z);if(s.region()==MoonTerrain.Region.MARE){mare++;assertTrue(s.height()>=50&&s.height()<=70,"Mare at "+s.height());}if(s.region()==MoonTerrain.Region.PLAINS){min=Math.min(min,s.height());max=Math.max(max,s.height());}}assertTrue(mare>100);assertTrue(max-min>40);}
 @Test void craterHasDepressedFloorRaisedRingAndConditionalCentralPeak(){assertTrue(MoonTerrain.relief(.4,400)<-20);assertTrue(MoonTerrain.relief(1,400)>50);assertTrue(MoonTerrain.relief(0,400)>MoonTerrain.relief(.4,400)+30);assertTrue(MoonTerrain.relief(0,200)<=MoonTerrain.relief(.4,200));assertTrue(Math.abs(MoonTerrain.relief(1.45,400))<.01);}
 @Test void eastWestSeamIsPeriodicIncludingIceAndBiomes(){for(double z:new double[]{-8000,-1000,0,4999,8500})for(double x:new double[]{-17853.1,-700,0,.1,17852.9}){assertEquals(t.sample(x,z),t.sample(x+t.circumference(),z));assertEquals(t.sample(x,z),t.sample(x-t.circumference(),z));}}
 @Test void polarIceIsOnlyInsideHighLatitudeBasins(){for(int z=-8900;z<=8900;z+=90)for(int x=-17000;x<17000;x+=110){var s=t.sample(x,z);if(s.ice()){assertEquals(MoonTerrain.Region.BASIN,s.region());assertTrue(Math.abs(z)>t.circumference()*.205);}}}
 @Test void deterministicWorldSeedsChangeSurface(){var copy=new MoonTerrain(t.circumference(),t.seed());var other=new MoonTerrain(t.circumference(),MoonTerrain.worldSeed(54321));int changed=0;for(int i=0;i<100;i++){assertEquals(t.sample(i*99,i*47),copy.sample(i*99,i*47));if(!t.sample(i*99,i*47).equals(other.sample(i*99,i*47)))changed++;}assertTrue(changed>70);}
 @Test void overlappingCratersDoNotCreateHeightDiscontinuities(){var random=new Random(72);for(int i=0;i<10000;i++){double x=(random.nextDouble()-.5)*t.circumference(),z=(random.nextDouble()-.5)*t.circumference()/2;assertTrue(Math.abs(t.sample(x,z).height()-t.sample(x+1,z).height())<=12,"Abrupt crater overlap at "+x+","+z);}}
 @Test void rimsVaryWithAzimuthAndRaysAreOutsideCrater(){double a=MoonTerrain.irregularRelief(1,400,0,.7),b=MoonTerrain.irregularRelief(1,400,.8,.7);assertTrue(Math.abs(a-b)>5);assertEquals(0,MoonTerrain.rays(.8,400,0,0));assertEquals(0,MoonTerrain.rays(2.3,400,0,0));double min=100,max=0;for(int i=0;i<360;i++){double h=MoonTerrain.rays(1.4,400,i*Math.PI/180,.7);min=Math.min(min,h);max=Math.max(max,h);}assertTrue(max-min>10);}
 @Test void orbitalCoordinatesAgreeWithGroundChart(){for(double lon:new double[]{-2.1,-.4,0,1,2.9})for(double lat:new double[]{-1.4,-.1,.4,1.4}){var s=t.sample(lon/(2*Math.PI)*t.circumference(),lat/(2*Math.PI)*t.circumference());assertEquals(MoonTerrain.color(s),t.color(-Math.sin(lon)*Math.cos(lat),Math.cos(lon)*Math.cos(lat),-Math.sin(lat)));}}

 @Test void craterFamiliesSpanSmallPitsAndKilometreImpacts(){
   double min=1e9,max=0;var families=new HashSet<Integer>();int flooded=0;
   for(int z=-6000;z<=6000;z+=900)for(int x=-15000;x<=15000;x+=900)for(var c:t.cratersNear(x,z)){
     min=Math.min(min,c.radius());max=Math.max(max,c.radius());families.add(c.family());if(c.flooded())flooded++;
   }
   assertEquals(3,families.size());assertTrue(min<20);assertTrue(max>1000);assertTrue(max/min>70);assertTrue(flooded>10);
 }
 @Test void floodedCraterHasMareFloorAndRaisedBrokenRim(){
   MoonTerrain.Crater found=null;
   outer:for(int z=-6000;z<=6000;z+=700)for(int x=-15000;x<=15000;x+=700)for(var c:t.cratersNear(x,z))
     if(c.flooded()&&c.radius()>500&&Math.abs(c.z())+c.radius()<t.circumference()/4&&t.sample(c.x(),c.z()).region()==MoonTerrain.Region.MARE){found=c;break outer;}
   assertNotNull(found);double sum=0;int floors=0,min=999,max=-999;
   for(int z=-1;z<=1;z++)for(int x=-1;x<=1;x++){var sample=t.sample(found.x()+x*found.radius()*.10,found.z()+z*found.radius()*.10);if(sample.region()==MoonTerrain.Region.MARE){floors++;sum+=sample.height();min=Math.min(min,sample.height());max=Math.max(max,sample.height());}}
   assertTrue(floors>=5);assertTrue(max-min<=12);double ring=0;
   for(int i=0;i<24;i++){double angle=i*Math.PI/12;ring+=t.sample(found.x()+found.radius()*Math.cos(angle),found.z()+found.radius()*Math.sin(angle)).height();}
   assertTrue(ring/24>sum/floors+25,"Filled crater lost its encircling rim");
 }
 @Test void independentBedrockHasMassifsAndSharpValleysWithoutImpacts(){
   double min=999,max=-999;int valleys=0;
   for(int z=0;z<100;z++)for(int x=0;x<100;x++){
     double wx=x*53,wz=z*49,h=t.bedrock(wx,wz);min=Math.min(min,h);max=Math.max(max,h);
     if(t.bedrock(wx-4,wz)+t.bedrock(wx+4,wz)-2*h>2.5)valleys++;
   }
   assertTrue(max>140&&max-min>100);assertTrue(valleys>20,"Non-impact terrain has no incised relief");
 }
 @Test void exposedBouldersExistAndWrapWithTerrain(){
   int rocks=0;for(int z=0;z<96;z++)for(int x=0;x<96;x++){var s=t.sample(x*3,z*3);if(s.rock()){rocks++;assertFalse(s.ice());assertEquals(s,t.sample(x*3+t.circumference(),z*3));}}
   assertTrue(rocks>20,"No exposed boulder columns");
 }
}
