package io.github.astelev.around_planet.space;
/** Chunk-aligned planetary chart, independent of Minecraft runtime classes. */
public record MarsScale(int circumference){
 public static MarsScale fromEarthCircumference(double earth){if(!Double.isFinite(earth)||earth<=0)throw new IllegalArgumentException("Earth circumference");return new MarsScale((int)Math.max(512,Math.round(earth*.532/32)*32));}
 public static MarsScale fromEarthRadius(double radius){return fromEarthCircumference(radius*2*Math.PI);}
 public MarsScale{if(circumference<512||circumference>59000000||circumference%32!=0)throw new IllegalArgumentException("Mars circumference");}
 public double radius(){return circumference/(2*Math.PI);}
 public PlanetGeometry geometry(){return new PlanetGeometry(circumference/2,circumference/4);}
}
