package io.github.astelev.around_planet.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** AeroEngine gearboxes query combustion commands outside the combustor's own ticker. */
@Pseudo
@Mixin(
    targets = "com.cxw.aeroengineering.content.blockentity.EngineCombustorBlockEntity",
    remap = false)
public abstract class VacuumAeroCombustorMixin {
  @Unique
  private boolean around_planet$vacuum() {
    var be = (BlockEntity) (Object) this;
    return be.getLevel() instanceof ServerLevel level
        && io.github.astelev.around_planet.lifesupport.VacuumBlocks.blocked(
            level, be.getBlockPos(), be.getBlockState());
  }

  @Inject(method = "getRedstoneStrength", at = @At("HEAD"), cancellable = true)
  private void around_planet$noCombustion(CallbackInfoReturnable<Integer> cir) {
    if (around_planet$vacuum()) cir.setReturnValue(0);
  }

  @Inject(method = "isStartModeActive", at = @At("HEAD"), cancellable = true)
  private void around_planet$noStart(CallbackInfoReturnable<Boolean> cir) {
    if (around_planet$vacuum()) cir.setReturnValue(false);
  }
}
