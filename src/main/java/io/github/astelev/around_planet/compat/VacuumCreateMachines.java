package io.github.astelev.around_planet.compat;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Remove a configured kinetic source from its network while its own ticker is suspended. */
public final class VacuumCreateMachines {
  public static boolean extinguishFlame(
      net.minecraft.server.level.ServerLevel level,
      net.minecraft.core.BlockPos pos,
      net.minecraft.world.level.block.state.BlockState state) {
    if (!(state.getBlock()
        instanceof com.simibubi.create.content.processing.burner.LitBlazeBurnerBlock)) return false;
    level.setBlockAndUpdate(
        pos,
        net.minecraft.core.registries.BuiltInRegistries.BLOCK
            .get(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    "create", "blaze_burner"))
            .defaultBlockState());
    return true;
  }

  public static void stop(BlockEntity entity) {
    if (entity instanceof GeneratingKineticBlockEntity source) {
      float old = source.getSpeed();
      source.detachKinetics();
      source.setSpeed(0);
      source.onSpeedChanged(old);
      source.sendData();
    }
  }

  public static boolean working(BlockEntity entity) {
    if(entity instanceof com.simibubi.create.content.equipment.armor.BacktankBlockEntity tank&&tank.getComparatorOutput()>=15)return false;
    return entity instanceof com.simibubi.create.content.kinetics.base.KineticBlockEntity kinetic&&kinetic.getSpeed()!=0&&!kinetic.isOverStressed();
  }

  public static void resume(BlockEntity entity) {
    if (entity instanceof GeneratingKineticBlockEntity source) source.updateGeneratedRotation();
  }

  private VacuumCreateMachines() {}
}
