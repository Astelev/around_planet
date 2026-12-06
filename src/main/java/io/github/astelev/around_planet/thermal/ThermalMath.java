package io.github.astelev.around_planet.thermal;
/** Isothermal heat sources; useful exhaust energy is measured above ambient, never from free ambient heat. */
public final class ThermalMath {
 public static final double AMBIENT=23,HEAT_SCALE=(1500-23)/18d;
 public static double source(double heat,double cooling){return Math.clamp(AMBIENT+Math.max(0,heat)*HEAT_SCALE-Math.max(0,cooling),-272.15,100000);}
 public static double exhaust(double celsius,double specificHeat,double efficiency){if(!Double.isFinite(celsius)||!Double.isFinite(specificHeat)||!Double.isFinite(efficiency))return 0;return Math.sqrt(2*Math.max(0,specificHeat)*Math.clamp(efficiency,0,1)*Math.max(0,celsius-AMBIENT));}
 public static double generation(double a,double b,double perDegree,double limit){if(!Double.isFinite(a)||!Double.isFinite(b))return 0;return Math.min(Math.max(0,limit),Math.abs(a-b)*Math.max(0,perDegree));}
 private ThermalMath(){}
}
