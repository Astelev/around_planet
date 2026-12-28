package io.github.astelev.around_planet.space;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class BodyRotationTest {
 private final CelestialSystem sys=new CelestialSystem(20000,9.81*20000*20000,12345);
 @Test void moonKeepsEarthAtZenithOfTheSameLongitude(){var planet=MoonScale.fromEarthRadius(sys.earthRadius()).geometry();for(long tick:new long[]{0,1000,100000,1000000}){var spin=BodyRotation.at(sys,CelestialSystem.MOON,tick);var earth=sys.moon(tick).position().scale(-1);var direction=spin.frame(planet,0,0).toLocal(earth.scale(1/earth.length()));assertEquals(1,direction.y(),1e-12);assertEquals(0,direction.x(),1e-12);assertEquals(sys.motion(),spin.omega());}}
 @Test void marsCompletesOneInertialTurnInTwentyMinutes(){var p=new SpaceVector(2,3,1);var first=BodyRotation.at(sys,CelestialSystem.MARS,0).rotate(p);var full=BodyRotation.at(sys,CelestialSystem.MARS,24000).rotate(p);var half=BodyRotation.at(sys,CelestialSystem.MARS,12000).rotate(p);assertTrue(first.subtract(full).length()<1e-12);assertEquals(-first.x(),half.x(),1e-12);assertEquals(PlanetSpin.OMEGA,BodyRotation.at(sys,CelestialSystem.MARS,0).omega());}
 @Test void launchAndLandingPreserveLocalVelocityIncludingSurfaceMotion(){for(var body:new String[]{CelestialSystem.MOON,CelestialSystem.MARS}){var g=SurfaceMapGeometry.chart(body,sys.radius(body));var spin=BodyRotation.at(sys,body,19000);var world=new SpaceVector(1234,800,-500);var local=new SpaceVector(25,70,-3);var state=spin.launch(g,world,local);assertTrue(spin.surface(g,state.position()).subtract(world).length()<1e-8);assertTrue(spin.landingVelocity(g,state.position(),state.velocity()).subtract(local).length()<1e-9);assertTrue(spin.velocity(state.position()).length()>0);}}
 @Test void timeWarpAdvancesBothOrbitsAndSurfaceOrientationTogether(){for(var body:new String[]{CelestialSystem.MOON,CelestialSystem.MARS}){var p=new SpaceVector(1,2,3);assertTrue(BodyRotation.at(sys.warp(5000),body,1000).rotate(p).subtract(BodyRotation.at(sys,body,6000).rotate(p)).length()<1e-12);}}
 @Test void lunarOrbitAndSpinAreCounterclockwise(){
  for(long tick:new long[]{0,1000,100000}){
   var moon=sys.moon(tick);
   assertTrue(moon.position().cross(moon.velocity()).z()>0);
   var spin=BodyRotation.at(sys,CelestialSystem.MOON,tick);
   var point=spin.rotate(new SpaceVector(0,1,0));
   assertTrue(point.cross(spin.velocity(point)).z()>0);
  }
 }
 @Test void lunarSolarDayAccountsForClockwiseMotionOfSunlight(){assertTrue(BodyRotation.lunarSolarDay(sys)<sys.period());assertEquals(2*Math.PI,(sys.motion()+sys.solarMotion())*BodyRotation.lunarSolarDay(sys),1e-10);}
 @Test void sunElevationAndDayNightAreOppositeAcrossMars(){var p=MarsScale.fromEarthRadius(sys.earthRadius()).geometry();var spin=BodyRotation.at(sys,CelestialSystem.MARS,3000);var sun=sys.sunlight(CelestialSystem.MARS,SpaceVector.ZERO,3000);var noon=spin.surface(p,sun.scale(p.radius()));assertTrue(spin.frame(p,noon.x(),noon.z()).up().dot(sun)>.999);assertTrue(spin.frame(p,noon.x()+p.halfX(),-noon.z()).up().dot(sun)<-.999);}
}
