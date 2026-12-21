package io.github.astelev.around_planet.radiation;

import it.unimi.dsi.fastutil.longs.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Loaded full sources only; incremental chunk discovery and six-face connected components. */
@EventBusSubscriber(modid = "around_planet")
public final class CoriumRadiation {
  private static final Map<ServerLevel, Data> LEVELS = new IdentityHashMap<>();

  private static final class Scan {
    final LevelChunk chunk;
    final int section;
    int cursor;

    Scan(LevelChunk c, int i) {
      chunk = c;
      section = i;
    }
  }

  private static final class Data {
    final LongOpenHashSet sources = new LongOpenHashSet();
    final Map<Long, LongOpenHashSet> chunks = new HashMap<>();
    final ArrayDeque<Scan> scans = new ArrayDeque<>();
    List<long[]> groups = List.of();
    Builder builder;
    boolean dirty;
    long workTick = Long.MIN_VALUE;

    void put(BlockPos pos, boolean source) {
      long key = pos.asLong(),
          chunk = net.minecraft.world.level.ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
      if (source) {
        if (sources.add(key)) {
          chunks.computeIfAbsent(chunk, k -> new LongOpenHashSet()).add(key);
          dirty = true;
        }
      } else if (sources.remove(key)) {
        var set = chunks.get(chunk);
        if (set != null) {
          set.remove(key);
          if (set.isEmpty()) chunks.remove(chunk);
        }
        dirty = true;
      }
    }
  }

  private static final class Builder {
    final LongOpenHashSet remaining;
    final ArrayDeque<Long> queue = new ArrayDeque<>();
    final List<long[]> result = new ArrayList<>();
    LongArrayList component = new LongArrayList();

    Builder(LongOpenHashSet source) {
      remaining = new LongOpenHashSet(source);
    }

    boolean advance(int budget) {
      while (budget-- > 0) {
        if (queue.isEmpty()) {
          if (!component.isEmpty()) {
            result.add(component.toLongArray());
            component = new LongArrayList();
          }
          if (remaining.isEmpty()) return true;
          long key = remaining.iterator().nextLong();
          remaining.remove(key);
          queue.add(key);
        }
        long key = queue.removeFirst();
        component.add(key);
        var p = BlockPos.of(key);
        for (var direction : Direction.values()) {
          long next = p.relative(direction).asLong();
          if (remaining.remove(next)) queue.addLast(next);
        }
      }
      return false;
    }
  }

  public static boolean source(BlockState state) {
    if (state == null) return false;
    var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
    return id.getNamespace().equals("crowns")
        && (id.getPath().equals("solid_corium")
            || id.getPath().equals("corium") && state.getFluidState().isSource());
  }

  public static void changed(ServerLevel level, BlockPos pos, BlockState old, BlockState next) {
    if (!level.getServer().isSameThread()) {
      var stable = pos.immutable();
      level
          .getServer()
          .execute(
              () -> {
                if (level.hasChunkAt(stable))
                  changed(level, stable, old, level.getBlockState(stable));
              });
      return;
    }
    if (old == null || !source(old) && !source(next)) return;
    LEVELS.computeIfAbsent(level, l -> new Data()).put(pos, source(next));
  }

  private static void main(ServerLevel level, Runnable task) {
    if (level.getServer().isSameThread()) task.run();
    else level.getServer().execute(task);
  }

  @SubscribeEvent
  public static void load(net.neoforged.neoforge.event.level.ChunkEvent.Load event) {
    if (!(event.getLevel() instanceof ServerLevel level)
        || !(event.getChunk() instanceof LevelChunk chunk)) return;
    main(
        level,
        () -> {
          var data = LEVELS.computeIfAbsent(level, l -> new Data());
          for (int i = 0; i < chunk.getSections().length; i++)
            if (chunk.getSection(i).maybeHas(CoriumRadiation::source))
              data.scans.addLast(new Scan(chunk, i));
        });
  }

  @SubscribeEvent
  public static void unload(net.neoforged.neoforge.event.level.ChunkEvent.Unload event) {
    if (!(event.getLevel() instanceof ServerLevel level)) return;
    main(
        level,
        () -> {
          var data = LEVELS.get(level);
          if (data == null) return;
          data.scans.removeIf(scan -> scan.chunk == event.getChunk());
          var cp = event.getChunk().getPos();
          var current = level.getChunkSource().getChunkNow(cp.x, cp.z);
          if (current != null && current != event.getChunk()) return;
          var set = data.chunks.remove(event.getChunk().getPos().toLong());
          if (set != null) {
            data.sources.removeAll(set);
            data.dirty = true;
          }
        });
  }

  @SubscribeEvent
  public static void close(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
    if (event.getLevel() instanceof ServerLevel level) LEVELS.remove(level);
  }

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) {
    if (event.getLevel() instanceof ServerLevel level) update(level);
  }

  public static void update(ServerLevel level) {
    var data = LEVELS.get(level);
    if (data == null || data.workTick == level.getGameTime()) return;
    data.workTick = level.getGameTime();
    int budget = 4096;
    while (budget > 0 && !data.scans.isEmpty()) {
      var scan = data.scans.peekFirst();
      var chunk = scan.chunk;
      var cp = chunk.getPos();
      if (level.getChunkSource().getChunkNow(cp.x, cp.z) != chunk) {
        data.scans.removeFirst();
        continue;
      }
      var section = chunk.getSection(scan.section);
      int y0 = chunk.getSectionYFromSectionIndex(scan.section) << 4;
      while (budget > 0 && scan.cursor < 4096) {
        int k = scan.cursor++;
        int x = k & 15, z = (k >> 4) & 15, y = k >> 8;
        budget--;
        if (source(section.getBlockState(x, y, z)))
          data.put(new BlockPos(cp.getMinBlockX() + x, y0 + y, cp.getMinBlockZ() + z), true);
      }
      if (scan.cursor == 4096) data.scans.removeFirst();
    }
    if (data.builder == null && data.dirty) {
      data.builder = new Builder(data.sources);
      data.dirty = false;
    }
    if (data.builder != null && data.builder.advance(512)) {
      data.groups = List.copyOf(data.builder.result);
      data.builder = null;
    }
  }

  public static double activity(
      net.minecraft.world.level.Level world, Vec3 center, double ignoredRadius) {
    if (!(world instanceof ServerLevel level)) return 0;
    update(level);
    var data = LEVELS.get(level);
    if (data == null) return 0;
    double total = 0;
    for (var group : data.groups) {
      int count = 0;
      double effective = 0;
      double distance = Double.POSITIVE_INFINITY;
      for (long key : group)
        if (data.sources.contains(key)) {
          var p = BlockPos.of(key);
          if (!level.hasChunkAt(p)) continue;
          if (!source(level.getBlockState(p))) {
            data.put(p, false);
            continue;
          }
          count++;
          var worldPoint = RadiationSources.center(level, p);
          effective += RadiationShielding.sourceFactor(worldPoint);
          distance = Math.min(distance, worldPoint.distanceTo(center));
        }
      double radius =
          CoriumFalloff.radius(
              count, RadiationConfig.CORIUM_RADIUS.get(), RadiationConfig.CORIUM_MAX_RADIUS.get());
      total +=
          CoriumFalloff.activity(
                  count,
                  RadiationConfig.CORIUM_ACTIVITY.get(),
                  RadiationConfig.CORIUM_MAX_ACTIVITY.get(),
                  distance,
                  radius)
              * (count > 0 ? effective / count : 1);
    }
    return total;
  }

  private CoriumRadiation() {}
}
