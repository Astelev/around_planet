package io.github.astelev.around_planet.compat;

import dev.ryanhcode.sable.Sable;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Optional Create classes stay outside the standalone block and item classes. */
public final class FuelComputerTanks {
  public static BlockEntity controller(BlockEntity be) {
    BlockEntity root = be;
    int width = 1, height = 1;
    if (be instanceof com.simibubi.create.content.fluids.tank.FluidTankBlockEntity tank) {
      var controller = tank.getControllerBE();
      if (controller == null) return null;
      root = controller;
      width = controller.getWidth();
      height = controller.getHeight();
    } else if (be instanceof io.github.astelev.around_planet.gas.PressureTankBlockEntity tank) {
      var controller = tank.getControllerBE();
      if (controller == null) return null;
      root = controller;
      width = controller.getWidth();
      height = controller.getHeight();
    }
    if (width <= 0 || height <= 0 || (long) width * width * height > 4096) return null;
    var level = root.getLevel();
    var ship = Sable.HELPER.getContaining(level, be.getBlockPos());
    for (int x = 0; x < width; x++)
      for (int y = 0; y < height; y++)
        for (int z = 0; z < width; z++) {
          var p = root.getBlockPos().offset(x, y, z);
          if (!level.hasChunkAt(p)
              || level.getBlockEntity(p) == null
              || Sable.HELPER.getContaining(level, p) != ship) return null;
        }
    return root;
  }

  private FuelComputerTanks() {}
}
