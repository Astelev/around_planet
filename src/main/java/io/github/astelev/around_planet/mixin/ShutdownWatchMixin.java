package io.github.astelev.around_planet.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(MinecraftServer.class)
public abstract class ShutdownWatchMixin {
  @WrapMethod(method = "stopServer")
  private void around_planet$watchShutdown(Operation<Void> original) {
    AutoCloseable watch = null;
    try {
      watch = io.github.astelev.around_planet.diagnostics.ShutdownWatch.start();
    } catch (RuntimeException e) {
      io.github.astelev.around_planet.AroundPlanet.LOGGER.warn(
          "Could not start shutdown sampler; saving will continue", e);
    }
    try {
      original.call();
    } finally {
      try {
        if (watch != null) watch.close();
      } catch (Exception e) {
        io.github.astelev.around_planet.AroundPlanet.LOGGER.warn(
            "Could not close shutdown sampler", e);
      }
    }
  }
}
