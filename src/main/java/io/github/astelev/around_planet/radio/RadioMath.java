package io.github.astelev.around_planet.radio;
/** Squared distances use doubles: long radio ranges must never overflow integer squares. */
public final class RadioMath {
 public static double distanceSquared(double ax,double ay,double az,double bx,double by,double bz,double width){double dx=ax-bx;if(width>0)dx-=Math.rint(dx/width)*width;double dy=ay-by,dz=az-bz;return dx*dx+dy*dy+dz*dz;}
 public static boolean reaches(double squared,double range){return Double.isFinite(squared)&&squared>=0&&Double.isFinite(range)&&range>0&&squared<=range*range;}
 public static double effectiveRange(double normal,double first,double second,boolean sameFrame){return sameFrame?Math.max(normal,Math.max(first,second)):normal;}
 private RadioMath(){}
}
