package io.github.astelev.around_planet.propulsion;
import io.github.astelev.around_planet.space.SpaceVector;
/** A bounded cone, not independent unbounded diagonal axis rotations. */
public final class GimbalMath {
 public static final double MAX_DEGREES=15;
 public static final double PIVOT=.456651-.5;
 public static SpaceVector direction(int up,int down,int left,int right){
  double x=Math.clamp(right,0,15)-Math.clamp(left,0,15);
  double z=Math.clamp(up,0,15)-Math.clamp(down,0,15);
  double scale=Math.tan(Math.toRadians(MAX_DEGREES))/15;
  x*=scale;z*=scale;double radius=Math.hypot(x,z),limit=Math.tan(Math.toRadians(MAX_DEGREES));
  if(radius>limit){x*=limit/radius;z*=limit/radius;}
  double length=Math.sqrt(1+x*x+z*z);return new SpaceVector(x/length,1/length,z/length);
 }
 private GimbalMath(){}
}
