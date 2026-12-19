package io.github.astelev.around_planet.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.astelev.around_planet.lifesupport.WaterSourceRules;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FlowingFluid.class)
public abstract class FiniteWaterSourcesMixin {
  // NeoForge's event receives each neighbouring source position, not the destination.
  // Retain the native event/rule, but apply our local veto to the actual destination.
  @WrapOperation(
      method = "getNewLiquid",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/neoforged/neoforge/event/EventHooks;canCreateFluidSource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z",
              remap = false))
  private boolean around_planet$localSources(
      Level neighborLevel,
      BlockPos neighbor,
      BlockState neighborState,
      Operation<Boolean> original,
      Level level,
      BlockPos target,
      BlockState targetState) {
    return original.call(neighborLevel, neighbor, neighborState)
        && (!neighborState.getFluidState().is(FluidTags.WATER)
            || !WaterSourceRules.restricted(level, target));
  }
}
