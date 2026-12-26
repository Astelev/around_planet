package io.github.astelev.around_planet.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class VacuumBlockTicksMixin {
  @Inject(method = "onPlace", at = @At("TAIL"))
  private void around_planet$trackFlame(
      net.minecraft.world.level.Level level,
      BlockPos pos,
      BlockState old,
      boolean moved,
      CallbackInfo ci) {
    var state = (BlockState) (Object) this;
    if (level instanceof ServerLevel server
        && io.github.astelev.around_planet.lifesupport.VacuumBlocks.pollingFlame(state)
        && io.github.astelev.around_planet.lifesupport.VacuumBlocks.requiresOxygen(state))
      server.scheduleTick(pos, state.getBlock(), 1);
  }

  @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
  private void around_planet$plants(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
    var state = (BlockState) (Object) this;
    if (io.github.astelev.around_planet.lifesupport.VacuumPlantGrowth.plant(state)
        && io.github.astelev.around_planet.lifesupport.VacuumPlantGrowth.blocked(level, pos)) ci.cancel();
  }

  @Inject(
      method = {"tick", "randomTick"},
      at = @At("HEAD"),
      cancellable = true)
  private void around_planet$oxygen(
      ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
    var state = (BlockState) (Object) this;
    if (io.github.astelev.around_planet.lifesupport.VacuumBlocks.blocked(level, pos, state)) {
      io.github.astelev.around_planet.lifesupport.VacuumBlocks.extinguish(level, pos, state);
      if (level.getBlockState(pos).is(state.getBlock()))
        level.scheduleTick(pos, state.getBlock(), 20);
      ci.cancel();
    } else if (io.github.astelev.around_planet.lifesupport.VacuumBlocks.pollingFlame(state)
        && io.github.astelev.around_planet.lifesupport.VacuumBlocks.requiresOxygen(state)) {
      level.scheduleTick(pos, state.getBlock(), 20);
    }
  }
}
