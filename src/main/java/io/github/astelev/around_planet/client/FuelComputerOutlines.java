package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.fuelcomputer.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.core.BlockPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid = "around_planet", value = Dist.CLIENT)
public final class FuelComputerOutlines {
  public static long boxesDrawn;

  @SubscribeEvent
  public static void render(RenderLevelStageEvent event) {
    if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
    var mc = Minecraft.getInstance();
    if (mc.level == null || mc.player == null) return;
    var pose = event.getPoseStack();
    var camera = event.getCamera().getPosition();
    float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
    var buffers = mc.renderBuffers().bufferSource();
    var seen = new HashSet<BlockPos>();
    boolean drew = false;
    for (var hand : net.minecraft.world.InteractionHand.values()) {
      var item = mc.player.getItemInHand(hand);
      if (!(item.getItem() instanceof FuelComputerItem)) continue;
      var data = FuelComputerItem.data(item);
      if (!mc.level.dimension().location().toString().equals(data.getString("Dimension"))) continue;
      UUID expected = data.hasUUID("Ship") ? data.getUUID("Ship") : null;
      for (var p : FuelComputerItem.targets(item)) {
        if (!mc.level.hasChunkAt(p)) continue;
        var root = FuelSelection.root(mc.level.getBlockEntity(p));
        if (root == null
            || !Objects.equals(expected, FuelComputerItem.structure(root))
            || !seen.add(root.getBlockPos())) continue;
        var box = FuelSelection.bounds(root);
        if (box == null) continue;
        box = box.inflate(.006);
        var center = box.getCenter();
        pose.pushPose();
        boolean visible;
        if (net.neoforged.fml.ModList.get().isLoaded("sable"))
          visible =
              io.github.astelev.around_planet.compat.FuelOutlinePose.apply(
                  pose, root, center, camera, partial);
        else {
          visible = center.distanceToSqr(camera) <= 256 * 256;
          pose.translate(center.x - camera.x, center.y - camera.y, center.z - camera.z);
        }
        if (visible) {
          LevelRenderer.renderLineBox(
              pose,
              buffers.getBuffer(RenderType.lines()),
              box.move(-center.x, -center.y, -center.z),
              .25f,
              1f,
              .68f,
              1f);
          boxesDrawn++;
          drew = true;
        }
        pose.popPose();
      }
    }
    if (drew) buffers.endBatch(RenderType.lines());
  }

  private FuelComputerOutlines() {}
}
