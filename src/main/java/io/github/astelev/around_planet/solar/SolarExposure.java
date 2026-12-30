package io.github.astelev.around_planet.solar;

import dev.ryanhcode.sable.Sable;
import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.compat.AtmosphericIntakeEnvironment;
import io.github.astelev.around_planet.space.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import org.joml.Vector3d;

final class SolarExposure {
    private static final double REFERENCE_OUTPUT=16;
    private static final double ATMOSPHERIC_LOSS=0.30;

    static double output(ServerLevel level,BlockPos pos,Direction face){
        var point=new Vector3d(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5);
        var normal=new Vector3d(face.getStepX(),face.getStepY(),face.getStepZ());
        SpaceCells.Cell cell=null;
        if(ModList.get().isLoaded("sable")){
            var ship=Sable.HELPER.getContaining(level,pos);
            if(ship!=null){
                ship.logicalPose().transformPosition(point);
                ship.logicalPose().orientation().transform(normal);
                if(SpaceCells.hasCells(level))cell=SpaceCells.get(level).forShip(ship.getUniqueId());
            }
        }
        var data=SpaceOrbitData.get(level.getServer());
        var system=data.system();
        var tick=level.getGameTime();
        var facing=vector(normal);
        if(cell!=null){
            var nav=data.navigation(cell.id()).orElse(null);
            var orbit=data.get(cell.id()).orElse(null);
            if(nav==null || orbit==null || system==null)return 0;
            var anchor=new SpaceVector(cell.x(),cell.y(),cell.z());
            var relative=data.sample(cell.id(),tick).position().add(nav.frame().toCosmic(vector(point).subtract(anchor)));
            var global=system.global(orbit.primary(),new SpaceState(relative,SpaceVector.ZERO),tick).position();
            double distance=global.length();
            if(distance<=system.sunRadius())return 0;
            var sunward=global.scale(-1/distance);
            double visibility=1;
            double sunAngle=Math.asin(system.sunRadius()/distance);
            for(var id:CelestialSystem.bodyIds()){
                var body=CelestialSystem.primary(id);
                if(CelestialSystem.SUN.equals(body))continue;
                var toBody=system.origin(body,tick).position().subtract(global);
                visibility*=SpaceIllumination.visibility(toBody,system.radius(body),sunward,distance,sunAngle);
            }
            return rate(nav.frame().toCosmic(facing).dot(sunward),system.earthDistance()/distance,0)*visibility;
        }

        if(!level.dimensionType().hasSkyLight())return 0;
        var body=PlanetDaylight.primary(level);
        var earth=new PlanetScale(PlanetConfig.PLANET_SIZE.get()).geometry();
        var geometry=CelestialSystem.MARS.equals(body)?MarsSurface.geometryForEarth(earth.radius()*2*Math.PI)
                :CelestialSystem.MOON.equals(body)?MoonScale.fromEarthRadius(earth.radius()).geometry():earth;
        var spin=PlanetDaylight.spin(level);
        var relative=spin.position(geometry,point.x,point.y,point.z);
        var sun=system==null?SpaceEnvironment.SUN_DIRECTION:system.sunlight(body,relative,tick);
        var local=spin.frame(geometry,point.x,point.z).toLocal(sun);
        if(local.y()<=0)return 0;
        // The column above the world-space panel must be open to the sky.
        var worldPos=BlockPos.containing(point.x,point.y,point.z);
        if(!level.hasChunkAt(worldPos) || !level.canSeeSky(worldPos.above()))return 0;
        double ratio=system==null?1:system.earthDistance()/system.global(body,
                new SpaceState(relative,SpaceVector.ZERO),tick).position().length();
        return rate(facing.dot(local),ratio,AtmosphericIntakeEnvironment.pressure(level,pos));
    }

    private static double rate(double incidence,double distanceRatio,double pressure){
        return REFERENCE_OUTPUT*Math.max(0,incidence)*Math.min(64,distanceRatio*distanceRatio)
                *Math.max(0,1-ATMOSPHERIC_LOSS*pressure);
    }

    private static SpaceVector vector(Vector3d vector){return new SpaceVector(vector.x,vector.y,vector.z);}
    private SolarExposure(){}
}
