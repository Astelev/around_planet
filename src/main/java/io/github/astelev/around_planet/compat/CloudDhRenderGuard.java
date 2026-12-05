package io.github.astelev.around_planet.compat;

import dev.nonamecrackers2.simpleclouds.client.compat.SimpleCloudsCompatHelper;
import dev.nonamecrackers2.simpleclouds.client.dh.SimpleCloudsDhCompatHandler;
import dev.nonamecrackers2.simpleclouds.client.renderer.SimpleCloudsRenderer;
import io.github.astelev.around_planet.client.SpaceRenderView;
import net.minecraft.client.Minecraft;

/**
 * Called only by optional SC/DH listeners. Skips cloud work without cancelling the DH render event.
 */
public final class CloudDhRenderGuard {
  public static long skipped, allowed;

  public static boolean skip() {
    var mc = Minecraft.getInstance();
    boolean skip =
        mc.level == null
            || SpaceRenderView.noWeather()
            || !SimpleCloudsRenderer.canRenderInDimension(mc.level)
            || !SimpleCloudsCompatHelper.renderThisPass()
            || SimpleCloudsRenderer.getOptionalInstance()
                .map(r -> !((CloudPipelineState) r).around_planet$hasCloudPipeline())
                .orElse(true);
    if (skip) {
      skipped++;
      SimpleCloudsDhCompatHandler._markPassComplete(true);
    } else allowed++;
    return skip;
  }

  private CloudDhRenderGuard() {}
}
