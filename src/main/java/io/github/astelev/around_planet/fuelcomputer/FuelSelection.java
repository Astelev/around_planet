package io.github.astelev.around_planet.fuelcomputer;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

/** Selection identity and displayed geometry share the native multiblock controller. */
public final class FuelSelection {
  public static BlockEntity root(BlockEntity be) {
    if (be == null || be.getLevel() == null || be.isRemoved()) return null;
    return net.neoforged.fml.ModList.get().isLoaded("create")
        ? io.github.astelev.around_planet.compat.FuelComputerTanks.root(be)
        : be;
  }

  public static AABB bounds(BlockEntity be) {
    var root = root(be);
    if (root == null) return null;
    if (net.neoforged.fml.ModList.get().isLoaded("create"))
      return io.github.astelev.around_planet.compat.FuelComputerTanks.bounds(root);
    return new AABB(root.getBlockPos());
  }

  private FuelSelection() {}
}
