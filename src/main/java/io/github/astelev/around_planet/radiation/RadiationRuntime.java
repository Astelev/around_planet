package io.github.astelev.around_planet.radiation;

import io.github.astelev.around_planet.nuclear.FuelRodBlockEntity;
import java.util.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Independent of thermal networks: unconnected fuel rods still emit radiation. */
@EventBusSubscriber(modid = "around_planet")
public final class RadiationRuntime {
  private static final Map<Level, Set<FuelRodBlockEntity>> SOURCES = new WeakHashMap<>();

  public static void add(FuelRodBlockEntity rod) {
    var l = rod.getLevel();
    if (l != null && !l.isClientSide && !rod.isRemoved())
      SOURCES.computeIfAbsent(l, k -> Collections.newSetFromMap(new IdentityHashMap<>())).add(rod);
  }

  public static void remove(FuelRodBlockEntity rod) {
    var set = SOURCES.get(rod.getLevel());
    if (set != null) {
      set.remove(rod);
      if (set.isEmpty()) SOURCES.remove(rod.getLevel());
    }
  }

  public static List<FuelRodBlockEntity> loaded(Level level) {
    var set = SOURCES.get(level);
    if (set == null) return List.of();
    set.removeIf(
        be ->
            be.isRemoved()
                || !level.hasChunkAt(be.getBlockPos())
                || level.getBlockEntity(be.getBlockPos()) != be);
    return List.copyOf(set);
  }

  @SubscribeEvent
  public static void unload(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
    SOURCES.remove(event.getLevel());
  }

  private RadiationRuntime() {}
}
