package io.github.astelev.around_planet.lifesupport;

import io.github.astelev.around_planet.PlanetConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public final class WaterSourceRules {
  public static boolean restricted(Level level, BlockPos target) {
    if (PlanetConfig.FINITE_WATER_DIMENSIONS
        .get()
        .contains(level.dimension().location().toString())) return true;
    return PlanetConfig.FINITE_WATER_SPACE.get()
        && level.dimension().equals(Level.OVERWORLD)
        && VacuumEnvironment.naturallyAirless(level, target);
  }

  private WaterSourceRules() {}
}
