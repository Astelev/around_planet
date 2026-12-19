package io.github.astelev.around_planet.mixin;

import dev.nonamecrackers2.simpleclouds.client.renderer.pipeline.CloudsRenderPipeline;
import io.github.astelev.around_planet.compat.CloudPipelineState;
import org.spongepowered.asm.mixin.*;

@Pseudo
@Mixin(
    targets = "dev.nonamecrackers2.simpleclouds.client.renderer.SimpleCloudsRenderer",
    remap = false)
public abstract class CloudPipelineStateMixin implements CloudPipelineState {
  @Shadow private CloudsRenderPipeline renderPipelineThisPass;

  @Override
  public boolean around_planet$hasCloudPipeline() {
    return renderPipelineThisPass != null;
  }
}
