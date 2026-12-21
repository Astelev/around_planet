package io.github.astelev.around_planet.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.datafixers.util.Either;
import io.github.astelev.around_planet.space.OrbitalSleep;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ServerPlayer.class)
public abstract class OrbitalSleepPlayerMixin {
  @WrapMethod(method = "startSleepInBed")
  private Either<Player.BedSleepingProblem, Unit> planet$nap(
      BlockPos pos, Operation<Either<Player.BedSleepingProblem, Unit>> original) {
    var p = (ServerPlayer) (Object) this;
    try (var scope = OrbitalSleep.starting(p)) {
      var result = original.call(pos);
      if (result.right().isPresent()) OrbitalSleep.started(p);
      return result;
    } catch (RuntimeException | Error e) {
      throw e;
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  @WrapMethod(method = "setRespawnPosition")
  private void planet$keepSpawn(
      ResourceKey<Level> dimension,
      BlockPos pos,
      float angle,
      boolean forced,
      boolean notify,
      Operation<Void> original) {
    if (!OrbitalSleep.suppressRespawn((ServerPlayer) (Object) this))
      original.call(dimension, pos, angle, forced, notify);
  }
}
