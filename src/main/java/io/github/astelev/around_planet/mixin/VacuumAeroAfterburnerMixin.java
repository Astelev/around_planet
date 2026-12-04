package io.github.astelev.around_planet.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
    targets = "com.cxw.aeroengineering.content.blockentity.EngineAfterburnerBlockEntity",
    remap = false)
public abstract class VacuumAeroAfterburnerMixin implements io.github.astelev.around_planet.carbon.OxygenMachineActivity {
  @Shadow public abstract boolean isFlameVisible();
  public boolean around_planet$usingOxygen(){return isFlameVisible();}
  @Inject(
      method = {"isAfterburnerSignalActive", "isFlameVisible"},
      at = @At("HEAD"),
      cancellable = true)
  private void around_planet$noAfterburner(CallbackInfoReturnable<Boolean> cir) {
    var be = (BlockEntity) (Object) this;
    if (be.getLevel() instanceof ServerLevel level
        && io.github.astelev.around_planet.lifesupport.VacuumBlocks.blocked(
            level, be.getBlockPos(), be.getBlockState())) cir.setReturnValue(false);
  }
}
