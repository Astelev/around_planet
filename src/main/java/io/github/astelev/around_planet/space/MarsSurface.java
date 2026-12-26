package io.github.astelev.around_planet.space;

import net.minecraft.resources.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;

public final class MarsSurface {
    public static final double RADIUS_RATIO=.532, MASS_RATIO=.107, GRAVITY_RATIO=MASS_RATIO/(RADIUS_RATIO*RADIUS_RATIO);
    private static final ResourceKey<Level> DIMENSION=ResourceKey.create(Registries.DIMENSION,ResourceLocation.parse("around_planet:mars"));
    public static ResourceKey<Level> dimension(){return DIMENSION;}
    public static int circumference(double earth){return MarsScale.fromEarthCircumference(earth).circumference();}
    public static PlanetGeometry geometry(CelestialSystem system){return geometryForEarth(system.earthRadius()*2*Math.PI);}
    public static PlanetGeometry geometryForEarth(double circumference){int width=circumference(circumference);return new PlanetGeometry(width/2,width/4);}
    private MarsSurface(){}
}
