package io.github.astelev.around_planet.mixin;
@org.spongepowered.asm.mixin.Pseudo
@org.spongepowered.asm.mixin.Mixin(targets="dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer",remap=false)
public abstract class SpaceObjectRemovalMixin {
  @org.spongepowered.asm.mixin.injection.Inject(method="removeSubLevel",at=@org.spongepowered.asm.mixin.injection.At("HEAD"))
  private void around_planet$removed(int x,int z,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason reason,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
    if(reason!=dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED)return;
    var c=(dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer)(Object)this;var ship=c.getSubLevel(x,z);
    if(ship!=null&&net.neoforged.fml.ModList.get().isLoaded("create"))io.github.astelev.around_planet.radio.RadioRuntime.removedShip(c.getLevel(),ship);
    if(ship!=null&&c.getLevel().dimension().equals(net.minecraft.world.level.Level.OVERWORLD))io.github.astelev.around_planet.compat.SpaceObjectCatalog.removed(c.getLevel(),ship.getUniqueId());
  }
}
