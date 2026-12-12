package io.github.astelev.around_planet.space;
import io.github.astelev.around_planet.PlanetConfig;
import net.minecraft.world.level.*;
/** Position-aware daylight without rewriting chunk skylight arrays. */
public final class PlanetDaylight {
    public static boolean enabled(LevelReader level){return level instanceof Level l && (l.dimension().equals(Level.OVERWORLD)||l.dimension().equals(MoonSurface.dimension())||l.dimension().equals(MarsSurface.dimension())) && PlanetConfig.SPEC.isLoaded() && PlanetConfig.ENABLED.getAsBoolean();}
    public static double periodSeconds(){return PlanetConfig.SPEC.isLoaded()?PlanetDayLength.seconds(PlanetConfig.PLANET_SIZE.get(),PlanetConfig.SPACE_GRAVITY.get(),PlanetConfig.ATMOSPHERE_TOP.get(),PlanetConfig.DAY_LENGTH_MINUTES.get()):1200;}
    public static PlanetSpin spin(Level level){return spin(level,0);}
    public static String primary(Level level){return level.dimension().equals(MoonSurface.dimension())?CelestialSystem.MOON:level.dimension().equals(MarsSurface.dimension())?CelestialSystem.MARS:CelestialSystem.EARTH;}
    public static PlanetSpin bodySpin(Level level,String primary,double tick){return BodyRotation.secondary(primary)?BodyRotation.at(system(level),primary,tick):earthSpin(level,(float)(tick-level.getGameTime()));}
    public static PlanetSpin spin(Level level,float partial){return bodySpin(level,primary(level),level.getGameTime()+partial);}
    private static PlanetSpin earthSpin(Level level,float partial){boolean moving=level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);var daily=PlanetSpin.at(level.getDayTime()+(moving?partial:0),moving,periodSeconds());var system=system(level);return system==null?daily:new PlanetSpin(daily.angle()+system.solarAngle(level.getGameTime()+partial),daily.omega()+system.solarMotion());}
    public static CelestialSystem system(Level level){return level instanceof net.minecraft.server.level.ServerLevel server?SpaceOrbitData.get(server.getServer()).system():io.github.astelev.around_planet.client.CelestialSky.current();}
    public static SpaceVector sunlight(Level level){var system=system(level);return system==null?SpaceEnvironment.SUN_DIRECTION:system.sunlight(CelestialSystem.EARTH,SpaceVector.ZERO,level.getGameTime());}
    public static double time(Level level,double x,float partial){return time(level,x,0,partial);}
    public static double time(Level level,double x,double z,float partial){if(BodyRotation.secondary(primary(level))){var sun=localSun(level,x,z,partial);double phase=Math.atan2(-sun.x(),sun.y())/(2*Math.PI);return phase-Math.floor(phase);}return PlanetSpin.localTime(level.getDayTime()+(level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)?partial:0),x,PlanetConfig.PLANET_SIZE.get(),periodSeconds());}
    public static double worldX(Level level,net.minecraft.core.BlockPos pos){return net.neoforged.fml.ModList.get().isLoaded("sable")?io.github.astelev.around_planet.compat.SableDaylight.worldX(level,pos):pos.getX();}
    public static SpaceVector localSun(Level level,double x,double z,float partial){var sys=system(level);var body=primary(level);var chart=CelestialSystem.MARS.equals(body)?MarsSurface.geometryForEarth(PlanetConfig.PLANET_SIZE.get()):MoonScale.fromEarthCircumference(PlanetConfig.PLANET_SIZE.get()).geometry();var spin=spin(level,partial);var sunlight=sys==null?SpaceEnvironment.SUN_DIRECTION:sys.sunlight(body,spin.position(chart,x,0,z),level.getGameTime());return spin.frame(chart,x,z).toLocal(sunlight);}
    public static int darken(Level level,double x){return darken(level,x,0);}
    public static int darken(Level level,double x,double z){if(BodyRotation.secondary(primary(level)))return io.github.astelev.around_planet.carbon.PhotosynthesisMath.skyDarken(localSun(level,x,z,0).y());return PlanetSpin.skyDarken(time(level,x,0),level.getRainLevel(1),level.getThunderLevel(1));}
    public static int darken(Level level,net.minecraft.core.BlockPos pos){if(net.neoforged.fml.ModList.get().isLoaded("sable")){var p=io.github.astelev.around_planet.compat.VacuumSable.worldPosition(level,pos);return darken(level,p.x,p.z);}return darken(level,pos.getX()+.5,pos.getZ()+.5);}
    private record Position(Level level,double x,double z){}
    private static final ThreadLocal<Position> POSITION=new ThreadLocal<>();
    public static Double scopedX(Level level){var p=POSITION.get();return p!=null && p.level==level?p.x:null;}
    public static Double scopedZ(Level level){var p=POSITION.get();return p!=null && p.level==level?p.z:null;}
    public static Scope scope(Level level,net.minecraft.core.BlockPos pos){if(net.neoforged.fml.ModList.get().isLoaded("sable")){var p=io.github.astelev.around_planet.compat.VacuumSable.worldPosition(level,pos);return scope(level,p.x,p.z);}return scope(level,pos.getX()+.5,pos.getZ()+.5);}
    public static Scope scope(Level level,double x){return scope(level,x,0);}
    public static Scope scope(Level level,double x,double z){var old=POSITION.get();if(enabled(level))POSITION.set(new Position(level,x,z));return new Scope(old);}
    public static final class Scope implements AutoCloseable {private final Position old;private Scope(Position old){this.old=old;}public void close(){if(old==null)POSITION.remove();else POSITION.set(old);}}
    private PlanetDaylight(){}
}
