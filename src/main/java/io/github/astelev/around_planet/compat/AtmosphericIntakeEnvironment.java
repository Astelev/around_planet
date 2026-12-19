package io.github.astelev.around_planet.compat;
import io.github.astelev.around_planet.space.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
public final class AtmosphericIntakeEnvironment {
 public static double pressure(ServerLevel level,BlockPos pos){
  var world=net.neoforged.fml.ModList.get().isLoaded("sable")?VacuumSable.worldPosition(level,pos):new org.joml.Vector3d(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5);
  if(level.dimension().equals(MoonSurface.dimension())||level.dimension().equals(Level.OVERWORLD)&&(world.y>=io.github.astelev.around_planet.PlanetConfig.SPACE_ENTRY.get()||SpaceCells.contains(level,world.x,world.y,world.z)))return 0;
  if(net.neoforged.fml.ModList.get().isLoaded("sable"))return Math.max(0,dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData.getAirPressure(level,world));
  return level.dimension().equals(MarsSurface.dimension())?.1:level.dimension().equals(Level.OVERWORLD)?1:0;
 }
 public static boolean exposed(ServerLevel level,BlockPos pos,Direction face){var mouth=pos.relative(face);if(!level.hasChunkAt(mouth)||!level.getFluidState(mouth).isEmpty()||level.getBlockState(mouth).isFaceSturdy(level,mouth,face.getOpposite()))return false;
  return !net.neoforged.fml.ModList.get().isLoaded("create_submarine")||!DeepSeasAir.breathable(level,pos,true)&&!DeepSeasAir.breathable(level,mouth,true);
 }
 private AtmosphericIntakeEnvironment(){}
}
