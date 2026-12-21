package io.github.astelev.around_planet.mixin;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ServerPlayer.class)
public interface OrbitalBedAccess {
  @Invoker("bedInRange")
  boolean planet$bedInRange(BlockPos pos, Direction direction);

  @Invoker("bedBlocked")
  boolean planet$bedBlocked(BlockPos pos, Direction direction);
}
