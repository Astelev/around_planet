package io.github.astelev.around_planet.mixin;
@org.spongepowered.asm.mixin.Mixin(net.minecraft.client.player.LocalPlayer.class)
public abstract class SpaceTransferHoldMixin {
  @org.spongepowered.asm.mixin.injection.Inject(method="aiStep",at=@org.spongepowered.asm.mixin.injection.At("HEAD"),cancellable=true)
  private void around_planet$waitForFrame(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){if(io.github.astelev.around_planet.client.SpaceTransferHold.active())ci.cancel();}
}
