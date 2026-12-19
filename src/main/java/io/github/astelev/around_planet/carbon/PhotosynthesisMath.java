package io.github.astelev.around_planet.carbon;

/** Vanilla-compatible sky attenuation from the cosine of solar elevation. */
public final class PhotosynthesisMath {
    public static int skyDarken(double sunHeight){double brightness=.5+2*Math.clamp(sunHeight,-.25,.25);return (int)((1-brightness)*11);}
    private PhotosynthesisMath(){}
}
