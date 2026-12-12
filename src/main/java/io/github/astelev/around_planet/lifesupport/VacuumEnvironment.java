package io.github.astelev.around_planet.lifesupport;

import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.space.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Physical cell addresses are service coordinates, not atmospheric altitude. */
public final class VacuumEnvironment {
  public static boolean outside(
      net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
    return PlanetConfig.VACUUM.get() && naturallyAirless(level, pos);
  }

  /** Region classification independent of oxygenators and the breathing-damage switch. */
  public static boolean naturallyAirless(Level level, net.minecraft.core.BlockPos pos) {
    if ((level.dimension().equals(MoonSurface.dimension())||level.dimension().equals(MarsSurface.dimension()))) return true;
    if (!level.dimension().equals(Level.OVERWORLD)) return false;
    if (SpaceCells.contains(level, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5)) return true;
    double y = pos.getY() + .5;
    if (net.neoforged.fml.ModList.get().isLoaded("sable")) {
      var world = io.github.astelev.around_planet.compat.VacuumSable.worldPosition(level, pos);
      if (SpaceCells.contains(level, world.x, world.y, world.z)) return true;
      y = world.y;
    }
    return y >= PlanetConfig.SPACE_ENTRY.get();
  }

  public static boolean vacuum(
      net.minecraft.server.level.ServerLevel level,
      net.minecraft.core.BlockPos pos,
      boolean adjacentAir) {
    return outside(level, pos)
        && !(net.neoforged.fml.ModList.get().isLoaded("create_submarine")
            && io.github.astelev.around_planet.compat.DeepSeasAir.breathable(
                level, pos, adjacentAir));
  }

  public static boolean outside(Entity entity) {
    if (!PlanetConfig.VACUUM.get()) return false;
    if ((entity.level().dimension().equals(MoonSurface.dimension())||entity.level().dimension().equals(MarsSurface.dimension()))) return true;
    if (!entity.level().dimension().equals(Level.OVERWORLD)) return false;
    if (SpaceCells.contains(entity)) return true;
    double eye = entity.getEyeY();
    if (net.neoforged.fml.ModList.get().isLoaded("sable"))
      eye = io.github.astelev.around_planet.compat.VacuumSable.worldEye(entity).y;
    return eye >= PlanetConfig.SPACE_ENTRY.get();
  }

  private VacuumEnvironment() {}
}
