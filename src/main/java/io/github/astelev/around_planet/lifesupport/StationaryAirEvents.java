package io.github.astelev.around_planet.lifesupport;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Vanilla-only event entry point: the optional Deep Seas implementation is loaded lazily. */
@EventBusSubscriber(modid = "around_planet")
public final class StationaryAirEvents {
  private static boolean available() {
    return net.neoforged.fml.ModList.get().isLoaded("create_submarine");
  }

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) {
    if (available() && event.getLevel() instanceof ServerLevel level)
      io.github.astelev.around_planet.compat.StationaryAir.tick(level);
  }

  @SubscribeEvent
  public static void load(net.neoforged.neoforge.event.level.ChunkEvent.Load event) {
    if (available() && event.getLevel() instanceof ServerLevel level)
      io.github.astelev.around_planet.compat.StationaryAir.chunkChanged(
          level, event.getChunk().getPos());
  }

  @SubscribeEvent
  public static void unload(net.neoforged.neoforge.event.level.ChunkEvent.Unload event) {
    if (available() && event.getLevel() instanceof ServerLevel level)
      io.github.astelev.around_planet.compat.StationaryAir.chunkChanged(
          level, event.getChunk().getPos());
  }

  @SubscribeEvent
  public static void close(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
    if (available() && event.getLevel() instanceof ServerLevel level)
      io.github.astelev.around_planet.compat.StationaryAir.clear(level);
  }
}
