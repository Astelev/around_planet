package io.github.astelev.around_planet.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.level.chunk.LevelChunk$BoundTickingBlockEntity")
public abstract class VacuumBlockEntityMixin {
  @Shadow @Final private BlockEntity blockEntity;

  @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
  private void around_planet$oxygen(CallbackInfo ci) {
    if (io.github.astelev.around_planet.lifesupport.VacuumBlocks.pause(blockEntity)) ci.cancel();
  }
}
