package io.github.astelev.around_planet.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {
      "dev.nonamecrackers2.simpleclouds.client.dh.event.SimpleCloudsBeforeDhRenderHandler",
      "dev.nonamecrackers2.simpleclouds.client.dh.event.SimpleCloudsAfterDhRenderHandler"
    },
    remap = false)
public abstract class CloudDhEventsMixin {
  @Inject(
      method = {"beforeRender", "afterRender"},
      at = @At("HEAD"),
      cancellable = true,
      require = 0)
  private void around_planet$guardCloudCallback(CallbackInfo ci) {
    if (io.github.astelev.around_planet.compat.CloudDhRenderGuard.skip()) ci.cancel();
  }
}
