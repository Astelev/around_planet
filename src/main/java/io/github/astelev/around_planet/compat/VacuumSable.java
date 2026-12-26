package io.github.astelev.around_planet.compat;

import dev.ryanhcode.sable.Sable;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3d;

public final class VacuumSable {
  public static boolean isShip(
      net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
    return Sable.HELPER.getContaining(level, pos) != null;
  }

  public static Vector3d worldPosition(
      net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
    var ship = Sable.HELPER.getContaining(level, pos);
    var v = new Vector3d(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
    return ship == null ? v : ship.logicalPose().transformPosition(v);
  }

  public static Vector3d worldEye(Entity entity) {
    var p = entity.getEyePosition();
    var ship =
        Sable.HELPER.getContaining(entity.level(), net.minecraft.core.BlockPos.containing(p));
    var v = new Vector3d(p.x, p.y, p.z);
    return ship == null ? v : ship.logicalPose().transformPosition(v);
  }

  private VacuumSable() {}
}
