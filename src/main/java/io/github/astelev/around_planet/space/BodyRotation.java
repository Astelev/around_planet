package io.github.astelev.around_planet.space;
/** Secondary-body orientation in the same inertial axes and warp clock as its ephemeris. */
public final class BodyRotation {
 public static boolean secondary(String primary){return CelestialSystem.MOON.equals(primary)||CelestialSystem.MARS.equals(primary);}
 public static PlanetSpin at(CelestialSystem system,String primary,double tick){
  double seconds=(tick+(system==null?0:system.clockTicks()))/20;
  if(CelestialSystem.MOON.equals(primary)){double omega=system==null?0:system.motion();return new PlanetSpin(Math.IEEEremainder(seconds*omega-Math.PI/2,2*Math.PI),omega);}
  if(CelestialSystem.MARS.equals(primary))return PlanetSpin.at(seconds*20,true,1200);
  throw new IllegalArgumentException("Not a secondary surface: "+primary);
 }
 public static double lunarSolarDay(CelestialSystem system){return 2*Math.PI/Math.abs(system.motion()-system.solarMotion());}
 private BodyRotation(){}
}
