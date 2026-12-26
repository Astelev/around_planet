package io.github.astelev.around_planet.radiation;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * Cached vertical overburden, counting material rather than air gaps. Only observed loaded columns.
 */
@EventBusSubscriber(modid = "around_planet")
public final class RadiationDepth {
  private static final Map<ServerLevel, Data> LEVELS = new IdentityHashMap<>();

  private static final class Entry {
    final BlockPos pos;
    long used, finished = Long.MIN_VALUE;
    int cursor;
    double optical, depth;
    boolean queued;

    Entry(BlockPos p) {
      pos = p;
    }
  }

  private static final class Data {
    final Map<BlockPos, Entry> entries = new HashMap<>();
    final ArrayDeque<Entry> queue = new ArrayDeque<>();
  }

  public static double factor(ServerLevel level, Vec3 point) {
    if (io.github.astelev.around_planet.space.SpaceCells.contains(level, point.x, point.y, point.z)
        || level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)
            && point.y >= io.github.astelev.around_planet.PlanetConfig.SPACE_ENTRY.get()) return 1;
    if (!level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)
        && !level.dimension().equals(io.github.astelev.around_planet.space.MoonSurface.dimension())
        && !level.dimension().equals(io.github.astelev.around_planet.space.MarsSurface.dimension()))
      return 1;
    var data = LEVELS.computeIfAbsent(level, l -> new Data());
    var e = data.entries.computeIfAbsent(BlockPos.containing(point), Entry::new);
    e.used = level.getGameTime();
    if (!e.queued
        && (e.finished == Long.MIN_VALUE
            || e.used - e.finished >= RadiationConfig.SHIELD_REFRESH.get())) {
      e.cursor = 0;
      e.optical = 0;
      e.queued = true;
      data.queue.addLast(e);
    }
    return ShieldingMath.backgroundDepth(e.depth, RadiationConfig.DEPTH_HALF.get());
  }

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) {
    if (!(event.getLevel() instanceof ServerLevel level)) return;
    var data = LEVELS.get(level);
    if (data == null) return;
    data.entries.values().removeIf(e -> level.getGameTime() - e.used > 200);
    int budget = RadiationConfig.COVER_BUDGET.get();
    while (budget-- > 0 && !data.queue.isEmpty()) {
      var e = data.queue.removeFirst();
      if (data.entries.get(e.pos) != e) continue;
      var p = e.pos.above(++e.cursor);
      if (!level.isOutsideBuildHeight(p) && level.hasChunkAt(p))
        e.optical += ShieldingMaterials.optical(level, p, level.getBlockState(p));
      if (e.cursor >= RadiationConfig.COVER_STEPS.get() || p.getY() >= level.getMaxBuildHeight()) {
        e.depth = e.optical / .3;
        e.finished = level.getGameTime();
        e.queued = false;
      } else data.queue.addLast(e);
    }
  }

  @SubscribeEvent
  public static void close(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
    LEVELS.remove(event.getLevel());
  }

  private RadiationDepth() {}
}
