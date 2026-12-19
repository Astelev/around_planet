package io.github.astelev.around_planet.gas;

public enum GaugeKind {
    BAROMETER("barometer",12,false,0,1_000_000,"atm"),
    THERMOMETER("thermometer",-120,true,-272.15,1_000_000,"celsius"),
    DOSIMETER("dosimeter",1e12,false,0,1e30,"Bq");
    public final String id,unit;
    public final double defaultThreshold,min,max;
    public final boolean defaultBelow;
    GaugeKind(String id,double threshold,boolean below,double min,double max,String unit){this.id=id;this.defaultThreshold=threshold;this.defaultBelow=below;this.min=min;this.max=max;this.unit=unit;}
    public boolean valid(double threshold){return Double.isFinite(threshold)&&threshold>=min&&threshold<=max;}
    public static boolean validRange(double zero,double full){return DOSIMETER.valid(zero)&&DOSIMETER.valid(full)&&zero!=full;}
    public static int rangeSignal(double value,double zero,double full){if(!Double.isFinite(value)||!validRange(zero,full))return 0;double scaled=Math.clamp((value-zero)/(full-zero),0,1)*15;return (int)Math.floor(scaled+8*Math.ulp(scaled));}
    public boolean active(double reading,double threshold,boolean below){
        if(!Double.isFinite(reading)||!valid(threshold))return false;
        // pV/nT arithmetic can produce 12.499999999999998 for an exact 12.5-atm setpoint.
        double epsilon=8*Math.ulp(Math.max(Math.abs(reading),Math.abs(threshold)));
        return below?reading<=threshold+epsilon:reading+epsilon>=threshold;
    }
}
