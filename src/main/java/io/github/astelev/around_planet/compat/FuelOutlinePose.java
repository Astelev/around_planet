package io.github.astelev.around_planet.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.*;

/** Transform around a nearby center, preserving precision at remote plot coordinates. */
public final class FuelOutlinePose {
  public static boolean apply(
      PoseStack pose, BlockEntity be, Vec3 center, Vec3 camera, float partial) {
    var ship = Sable.HELPER.getContaining(be.getLevel(), be.getBlockPos());
    if (ship instanceof ClientSubLevel body) {
      if (body.isRemoved()) return false;
      var transform = body.renderPose(partial);
      var world = transform.transformPosition(new Vector3d(center.x, center.y, center.z));
      if (!world.isFinite()
          || world.distanceSquared(new Vector3d(camera.x, camera.y, camera.z)) > 256 * 256)
        return false;
      pose.translate(world.x - camera.x, world.y - camera.y, world.z - camera.z);
      pose.mulPose(new Quaternionf(transform.orientation()));
      return true;
    }
    if (center.distanceToSqr(camera) > 256 * 256) return false;
    pose.translate(center.x - camera.x, center.y - camera.y, center.z - camera.z);
    return true;
  }

  private FuelOutlinePose() {}
}
