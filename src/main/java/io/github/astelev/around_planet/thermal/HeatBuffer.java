package io.github.astelev.around_planet.thermal;
/** Signed heat units use the Celsius reference: one unit changes this buffer by one degree. */
public final class HeatBuffer implements ThermalContact {
 private double heat=23;
 public double value(){return heat;}
 public void set(double value){heat=Double.isFinite(value)?Math.clamp(value,-273.15,100000):23;}
 public double remove(double amount,double floor){double q=Math.min(Math.max(0,amount),Math.max(0,heat-floor));heat-=q;return q;}
 /** Analytical cooling into flowing propellant: substeps cannot multiply the available heat. */
 public double exhaustImpulse(double mass,double specificHeat,double efficiency){return exhaustImpulse(mass,specificHeat,efficiency,1);}
 public double exhaustImpulse(double mass,double specificHeat,double efficiency,double heatCost){if(!(mass>0)||!Double.isFinite(mass)||heat<=23)return 0;if(!Double.isFinite(heatCost)||heatCost<=0)return 0;double excess=heat-23,speed=ThermalMath.exhaust(heat,specificHeat,efficiency);heat=23+excess*Math.exp(-mass*heatCost);return 2*speed/heatCost*(-Math.expm1(-mass*heatCost/2));}
 public static double transfer(HeatBuffer hot,HeatBuffer cold,double conductance,double efficiency){if(hot==cold||hot.heat<=cold.heat)return 0;double q=(hot.heat-cold.heat)*Math.clamp(conductance,0,.5);hot.heat-=q;cold.heat+=q*(1-Math.clamp(efficiency,0,1));return q;}
}
