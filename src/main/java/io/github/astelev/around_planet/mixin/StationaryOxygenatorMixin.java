package io.github.astelev.around_planet.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = "com.maxenonyme.createsubmarine.submarine.block.entity.HullControllerBlockEntity",
    remap = false)
public abstract class StationaryOxygenatorMixin {
  @Inject(method = "tick", at = @At("RETURN"))
  private void around_planet$worldRoom(CallbackInfo ci) {
    io.github.astelev.around_planet.compat.StationaryAir.sourceTick(
        (net.minecraft.world.level.block.entity.BlockEntity) (Object) this);
  }
}
