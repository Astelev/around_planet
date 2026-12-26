package io.github.astelev.around_planet.gas;

/** Bucket equivalents at 1 atm, 1 m³ and 23 °C; absolute temperatures internally. */
public final class GasThermodynamics {
 public static final double REFERENCE_K=296.15,MIN_K=1;
 public static double pressure(double millibuckets,double volumeM3,double kelvin){
   if(!Double.isFinite(millibuckets)||!Double.isFinite(volumeM3)||!Double.isFinite(kelvin)||millibuckets<0||volumeM3<=0||kelvin<=0)throw new IllegalArgumentException("Invalid gas state");
   return millibuckets/1000*kelvin/(REFERENCE_K*volumeM3);
 }
 public static double adiabatic(double kelvin,double oldVolume,double newVolume,double gamma){
   if(kelvin<=0||oldVolume<=0||newVolume<=0||gamma<=1||!Double.isFinite(kelvin+oldVolume+newVolume+gamma))throw new IllegalArgumentException("Invalid adiabat");
   return Math.clamp(kelvin*Math.pow(oldVolume/newVolume,gamma-1),MIN_K,1e6);
 }
 public static long convertedAmount(int input,int outputPerBucket){return (long)input*outputPerBucket/1000;}
 public static boolean exactBatch(int input,int outputPerBucket){return (long)input*outputPerBucket%1000==0;}
 private GasThermodynamics(){}
}
