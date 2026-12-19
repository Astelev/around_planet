package io.github.astelev.around_planet.mixin;
@org.spongepowered.asm.mixin.Mixin(net.minecraft.client.multiplayer.ClientPacketListener.class)
public abstract class SpaceTransferArrivalMixin {
  @org.spongepowered.asm.mixin.injection.Inject(method="handleMovePlayer",at=@org.spongepowered.asm.mixin.injection.At("RETURN"))
  private void around_planet$frameArrived(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){io.github.astelev.around_planet.client.SpaceTransferHold.arrived();}
}
