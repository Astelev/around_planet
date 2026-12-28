package io.github.astelev.around_planet.space;

/** Stable block-light palette and angular eclipses in the celestial reference frame. */
public final class SpaceIllumination {
    private static final int[] BLOCK_LIGHT = new int[16];

    static {
        for (int level=0; level<16; level++) {
            double light = level / 15.0;
            int r = (int)Math.round(255*Math.max(.20,Math.pow(light,1.35)));
            int g = (int)Math.round(255*Math.max(.22,Math.pow(light,1.65)));
            int b = (int)Math.round(255*Math.max(.25,Math.pow(light,2.1)));
            BLOCK_LIGHT[level] = 0xff000000 | b<<16 | g<<8 | r;
        }
    }

    public static int blockLight(int level) {
        return BLOCK_LIGHT[Math.clamp(level,0,15)];
    }

    /** Fraction of the solar disk visible past one foreground body, softened across the penumbra. */
    public static double visibility(SpaceVector toBody, double radius, SpaceVector sunward, double sunDistance, double sunAngle) {
        double distance = toBody.length();
        double along = toBody.dot(sunward);
        if (along <= 0 || distance >= sunDistance || distance <= radius) return 1;
        double separation = Math.atan2(toBody.cross(sunward).length(), along);
        double angularRadius = Math.asin(radius/distance);
        if (separation >= angularRadius+sunAngle) return 1;
        if (angularRadius >= separation+sunAngle) return 0;
        double solarArea = Math.PI*sunAngle*sunAngle;
        if (sunAngle >= separation+angularRadius)
            return 1-Math.PI*angularRadius*angularRadius/solarArea;
        double d2=separation*separation, p2=angularRadius*angularRadius, s2=sunAngle*sunAngle;
        double sunArc=Math.acos(Math.clamp((d2+s2-p2)/(2*separation*sunAngle),-1,1));
        double planetArc=Math.acos(Math.clamp((d2+p2-s2)/(2*separation*angularRadius),-1,1));
        double triangle = .5*Math.sqrt(Math.max(0,(-separation+sunAngle+angularRadius)
                *(separation+sunAngle-angularRadius)*(separation-sunAngle+angularRadius)*(separation+sunAngle+angularRadius)));
        return Math.clamp(1-(s2*sunArc+p2*planetArc-triangle)/solarArea,0,1);
    }

    private SpaceIllumination() {}
}
