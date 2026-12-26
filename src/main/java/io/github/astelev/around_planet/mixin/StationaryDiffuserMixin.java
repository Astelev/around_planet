package io.github.astelev.around_planet.mixin;

import com.maxenonyme.createsubmarine.submarine.block.entity.OxygeneDiffuserBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = "com.maxenonyme.createsubmarine.submarine.block.entity.OxygeneDiffuserBlockEntity",
    remap = false)
public abstract class StationaryDiffuserMixin {
  @Inject(method = "tick", at = @At("RETURN"))
  private static void around_planet$worldRoom(
      Level level,
      BlockPos pos,
      BlockState state,
      OxygeneDiffuserBlockEntity source,
      CallbackInfo ci) {
    io.github.astelev.around_planet.compat.StationaryAir.sourceTick(source);
    ((io.github.astelev.around_planet.carbon.CarbonCycle)source).around_planet$carbon().tick();
  }
}
