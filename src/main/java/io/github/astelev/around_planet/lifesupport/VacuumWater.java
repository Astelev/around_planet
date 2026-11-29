package io.github.astelev.around_planet.lifesupport;

import io.github.astelev.around_planet.PlanetConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class VacuumWater {
  /** Called at the real bucket placement, including dispensers; RNG runs only on the server. */
  public static boolean place(Level level, BlockPos pos, BlockState water, int flags) {
    if (!VacuumWaterTicker.sourceWater(water)
        || !PlanetConfig.VACUUM_WATER.get()
        || !VacuumEnvironment.outside(level, pos)) return level.setBlock(pos, water, flags);
    if (!(level instanceof ServerLevel server)) return true;
    if (!VacuumEnvironment.vacuum(server, pos, false)) return level.setBlock(pos, water, flags);
    if (server.random.nextInt(5) == 0)
      return server.setBlock(pos, Blocks.ICE.defaultBlockState(), flags);
    server.sendParticles(
        ParticleTypes.CLOUD,
        pos.getX() + .5,
        pos.getY() + .5,
        pos.getZ() + .5,
        8,
        .25,
        .25,
        .25,
        .025);
    server.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .5f, 1.8f);
    return true;
  }

  /** Re-check placed water sources after pressure or dimension changes. */
  public static boolean expose(ServerLevel level, BlockPos pos, BlockState state) {
    if (!VacuumWaterTicker.sourceWater(state)
        || !PlanetConfig.VACUUM_WATER.get()
        || !VacuumEnvironment.vacuum(level, pos, true)) return false;
    boolean ice = level.random.nextInt(5) == 0;
    level.setBlock(pos, ice ? Blocks.ICE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
    if (!ice)
      level.sendParticles(
          ParticleTypes.CLOUD,
          pos.getX() + .5,
          pos.getY() + .5,
          pos.getZ() + .5,
          3,
          .2,
          .2,
          .2,
          .02);
    return true;
  }

  private VacuumWater() {}
}
