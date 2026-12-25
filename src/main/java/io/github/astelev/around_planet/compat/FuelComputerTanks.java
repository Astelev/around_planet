package io.github.astelev.around_planet.compat;

import dev.ryanhcode.sable.Sable;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Optional Create classes stay outside the standalone block and item classes. */
public final class FuelComputerTanks {
  public static BlockEntity root(BlockEntity be) {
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
    return root;
  }

  public static net.minecraft.world.phys.AABB bounds(BlockEntity be) {
    var root = root(be);
    if (root == null) return null;
    int width = 1, height = 1;
    var axis = net.minecraft.core.Direction.Axis.Y;
    if (root instanceof com.simibubi.create.content.fluids.tank.FluidTankBlockEntity tank) {
      width = tank.getWidth();
      height = tank.getHeight();
      axis = tank.getMainConnectionAxis();
    } else if (root instanceof io.github.astelev.around_planet.gas.PressureTankBlockEntity tank) {
      width = tank.getWidth();
      height = tank.getHeight();
    }
    var p = root.getBlockPos();
    return new net.minecraft.world.phys.AABB(
        p.getX(),
        p.getY(),
        p.getZ(),
        p.getX() + (axis == net.minecraft.core.Direction.Axis.X ? height : width),
        p.getY() + (axis == net.minecraft.core.Direction.Axis.Y ? height : width),
        p.getZ() + (axis == net.minecraft.core.Direction.Axis.Z ? height : width));
  }

  public static BlockEntity controller(BlockEntity be) {
    var root = root(be);
    if (root == null) return null;
    var box = bounds(root);
    int sizeX = (int) box.getXsize(), sizeY = (int) box.getYsize(), sizeZ = (int) box.getZsize();
    var level = root.getLevel();
    var ship = Sable.HELPER.getContaining(level, be.getBlockPos());
    for (int x = 0; x < sizeX; x++)
      for (int y = 0; y < sizeY; y++)
        for (int z = 0; z < sizeZ; z++) {
          var p = root.getBlockPos().offset(x, y, z);
          if (!level.hasChunkAt(p)
              || level.getBlockEntity(p) == null
              || Sable.HELPER.getContaining(level, p) != ship) return null;
        }
    return root;
  }

  private FuelComputerTanks() {}
}
