package io.github.astelev.around_planet.mars;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class MarsTerrainTest {
 @Test void repeatsExactlyAcrossTheLongitudeSeam(){var t=new MarsTerrain(69728,1234);for(int z=-17000;z<=17000;z+=503){assertEquals(t.sample(-34864,z),t.sample(34864,z));for(int x=-1000;x<1000;x+=193)assertEquals(t.sample(x,z),t.sample(x+69728,z));}}
 @Test void allSixLandscapesAndBuriedIceOccur(){var t=new MarsTerrain(69728,1234);var regions=java.util.EnumSet.noneOf(MarsTerrain.Region.class);int ice=0;for(int z=-17000;z<=17000;z+=227)for(int x=-34500;x<=34500;x+=431){var s=t.sample(x,z);regions.add(s.region());assertTrue(s.height()>=8&&s.height()<=260);if(s.buriedIce())ice++;}assertEquals(6,regions.size());assertTrue(ice>1000);}
 @Test void polesContainBothKindsOfIce(){var t=new MarsTerrain(69728,1234);boolean water=false,dry=false;for(int x=-34000;x<34000;x+=17){var s=t.sample(x,17300);assertEquals(MarsTerrain.Region.POLAR,s.region());assertTrue(s.buriedIce());if(s.dryIce())dry=true;else water=true;}assertTrue(water&&dry);}
 @Test void seedsChangeReliefWithoutUnboundedHeights(){var a=new MarsTerrain(69728,1);var b=new MarsTerrain(69728,2);int changed=0;for(int x=0;x<10000;x+=31)if(a.sample(x,1000).height()!=b.sample(x,1000).height())changed++;assertTrue(changed>200);}
}
