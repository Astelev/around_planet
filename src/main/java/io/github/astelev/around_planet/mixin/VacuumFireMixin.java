package io.github.astelev.around_planet.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BaseFireBlock.class)
public abstract class VacuumFireMixin {
  @Inject(method = "onPlace", at = @At("HEAD"), cancellable = true)
  private void around_planet$oxygen(
      BlockState state,
      Level level,
      BlockPos pos,
      BlockState old,
      boolean moving,
      CallbackInfo ci) {
    if (level instanceof ServerLevel server
        && io.github.astelev.around_planet.lifesupport.VacuumBlocks.blocked(server, pos, state)) {
      server.removeBlock(pos, false);
      ci.cancel();
    }
  }
}
