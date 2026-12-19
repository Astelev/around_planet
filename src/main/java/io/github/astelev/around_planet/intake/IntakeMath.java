package io.github.astelev.around_planet.intake;
/** Normalized pressure comes directly from Sable/Aeronautics; 64 rpm is nominal throughput. */
public final class IntakeMath {
 public static double rate(double rpm,double pressure,double nominal){return Double.isFinite(rpm)&&Double.isFinite(pressure)&&Double.isFinite(nominal)?Math.clamp(Math.abs(rpm)/64,0,4)*Math.max(0,pressure)*Math.max(0,nominal):0;}
 private IntakeMath(){}
}
