package io.github.astelev.around_planet.carbon;

import io.github.astelev.around_planet.space.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;

/** Moon sunlight follows the same ephemeris and surface chart as the rendered sky, not Earth's clock. */
public final class PhotosynthesisLight {
    public static int at(ServerLevel level,BlockPos pos){
        boolean mars=level.dimension().equals(MarsSurface.dimension());if(!mars&&!level.dimension().equals(MoonSurface.dimension()))return level.getMaxLocalRawBrightness(pos);
        var system=SpaceOrbitData.get(level.getServer()).system();if(system==null)return level.getMaxLocalRawBrightness(pos);
        double x=pos.getX()+.5,z=pos.getZ()+.5,y=pos.getY()+.5;
        if(net.neoforged.fml.ModList.get().isLoaded("sable")){var world=io.github.astelev.around_planet.compat.VacuumSable.worldPosition(level,pos);x=world.x;y=world.y;z=world.z;}
        var chart=mars?MarsSurface.geometry(system):MoonSurface.geometry(system);var spin=BodyRotation.at(system,mars?CelestialSystem.MARS:CelestialSystem.MOON,level.getGameTime());var sun=system.sunlight(mars?CelestialSystem.MARS:CelestialSystem.MOON,spin.position(chart,x,y,z),level.getGameTime());
        int sky=Math.max(0,level.getBrightness(LightLayer.SKY,pos)-PhotosynthesisMath.skyDarken(spin.frame(chart,x,z).up().dot(sun)));
        return Math.max(level.getBrightness(LightLayer.BLOCK,pos),sky);
    }
    private PhotosynthesisLight(){}
}
