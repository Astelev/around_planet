package io.github.astelev.around_planet.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class StationaryAirBlocksMixin {
  @Inject(method = "setBlockState", at = @At("RETURN"))
  private void around_planet$changed(
      BlockPos pos, BlockState state, boolean moving, CallbackInfoReturnable<BlockState> cir) {
    if (((LevelChunk) (Object) this).getLevel() instanceof ServerLevel radiationLevel)
      io.github.astelev.around_planet.radiation.CoriumRadiation.changed(radiationLevel,pos,cir.getReturnValue(),state);
    if (((LevelChunk) (Object) this).getLevel() instanceof ServerLevel server)
      io.github.astelev.around_planet.lifesupport.VacuumWaterTicker.placed(server, pos, state);
    if (net.neoforged.fml.ModList.get().isLoaded("create_submarine")
        && ((LevelChunk) (Object) this).getLevel() instanceof ServerLevel level)
      io.github.astelev.around_planet.compat.StationaryAir.changed(
          level, pos, cir.getReturnValue(), state);
  }
}
