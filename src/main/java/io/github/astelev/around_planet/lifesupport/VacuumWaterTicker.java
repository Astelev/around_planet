package io.github.astelev.around_planet.lifesupport;

import io.github.astelev.around_planet.PlanetConfig;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Bounded, round-robin checks of already loaded water-source sections; never requests chunks. */
@EventBusSubscriber(modid = "around_planet")
public final class VacuumWaterTicker {
  private static final Map<ServerLevel, Manager> LEVELS = new IdentityHashMap<>();

  private static final class Scan {
    final LevelChunk chunk;
    final int section;
    int cursor;
    boolean remaining;
    long next;

    Scan(LevelChunk chunk, int section) {
      this.chunk = chunk;
      this.section = section;
      this.next = chunk.getLevel().getGameTime() + 20;
    }

    long key() {
      return SectionPos.of(chunk.getPos(), chunk.getSectionYFromSectionIndex(section)).asLong();
    }
  }

  private static final class Manager {
    final Map<Long, Scan> sections = new HashMap<>();
    final ArrayDeque<Scan> queue = new ArrayDeque<>();

    void add(LevelChunk chunk, int index) {
      var scan = new Scan(chunk, index);
      var old = sections.get(scan.key());
      if (old != null && old.chunk == chunk) {
        // A new source can appear behind the cursor during an incremental sweep.
        if (old.cursor > 0) old.remaining = true;
        return;
      }
      sections.put(scan.key(), scan);
      queue.addLast(scan);
    }
  }

  public static boolean sourceWater(BlockState state) {
    return state.getBlock() instanceof LiquidBlock
        && state.getFluidState().is(FluidTags.WATER)
        && state.getFluidState().isSource();
  }

  public static void placed(ServerLevel level, BlockPos pos, BlockState state) {
    if (!sourceWater(state)) return;
    var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
    if (chunk != null)
      LEVELS
          .computeIfAbsent(level, k -> new Manager())
          .add(chunk, chunk.getSectionIndex(pos.getY()));
  }

  @SubscribeEvent
  public static void load(net.neoforged.neoforge.event.level.ChunkEvent.Load event) {
    if (!(event.getLevel() instanceof ServerLevel level)
        || !(event.getChunk() instanceof LevelChunk chunk)) return;
    for (int i = 0; i < chunk.getSections().length; i++)
      if (chunk.getSection(i).maybeHas(VacuumWaterTicker::sourceWater))
        LEVELS.computeIfAbsent(level, k -> new Manager()).add(chunk, i);
  }

  @SubscribeEvent
  public static void unload(net.neoforged.neoforge.event.level.ChunkEvent.Unload event) {
    if (!(event.getLevel() instanceof ServerLevel level)) return;
    var manager = LEVELS.get(level);
    if (manager == null) return;
    manager.queue.removeIf(scan -> scan.chunk == event.getChunk());
    for (int i = 0; i < event.getChunk().getSections().length; i++) {
      long key =
          SectionPos.of(event.getChunk().getPos(), event.getChunk().getSectionYFromSectionIndex(i))
              .asLong();
      var scan = manager.sections.get(key);
      if (scan != null && scan.chunk == event.getChunk()) manager.sections.remove(key);
    }
  }

  @SubscribeEvent
  public static void close(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
    if (event.getLevel() instanceof ServerLevel level) LEVELS.remove(level);
  }

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) {
    if (event.getLevel() instanceof ServerLevel level) check(level);
  }

  public static void check(ServerLevel level) {
    var manager = LEVELS.get(level);
    if (manager == null || !PlanetConfig.VACUUM.get() || !PlanetConfig.VACUUM_WATER.get()) return;
    int visits = Math.min(64, manager.queue.size()), cells = 1024, updates = 128;
    long deadline = System.nanoTime() + 1_000_000;
    while (visits-- > 0 && cells > 0 && updates > 0 && System.nanoTime() < deadline) {
      var scan = manager.queue.removeFirst();
      if (manager.sections.get(scan.key()) != scan) continue;
      // A removed Sable plot can reuse the same coordinates. Never act on a retired chunk.
      if (level.getChunkSource().getChunkNow(scan.chunk.getPos().x, scan.chunk.getPos().z)
          != scan.chunk) {
        manager.sections.remove(scan.key());
        continue;
      }
      if (scan.next > level.getGameTime()) {
        manager.queue.addLast(scan);
        continue;
      }
      var section = scan.chunk.getSection(scan.section);
      if (!section.maybeHas(VacuumWaterTicker::sourceWater)) {
        manager.sections.remove(scan.key());
        continue;
      }
      int x = scan.chunk.getPos().getMinBlockX(), z = scan.chunk.getPos().getMinBlockZ();
      int y = scan.chunk.getSectionYFromSectionIndex(scan.section) << 4;
      var top = new BlockPos(x + 8, y + 15, z + 8);
      boolean ship =
          net.neoforged.fml.ModList.get().isLoaded("sable")
              && io.github.astelev.around_planet.compat.VacuumSable.isShip(level, top);
      if (ship || VacuumEnvironment.outside(level, top)) {
        while (scan.cursor < 4096 && cells > 0 && updates > 0 && System.nanoTime() < deadline) {
          int n = scan.cursor++;
          cells--;
          int dx = n & 15, dz = (n >> 4) & 15, dy = n >> 8;
          var state = section.getBlockState(dx, dy, dz);
          if (sourceWater(state)) {
            if (VacuumWater.expose(level, new BlockPos(x + dx, y + dy, z + dz), state)) updates--;
            else scan.remaining = true;
          }
        }
      } else {
        scan.cursor = 4096;
        scan.remaining = true; // Keep surface water enrolled for a later ship/atmosphere change.
      }
      if (scan.cursor == 4096) {
        // Palettes may still contain WATER after the final actual water block is gone.
        if (!scan.remaining) {
          manager.sections.remove(scan.key());
          continue;
        }
        scan.remaining = false;
        scan.cursor = 0;
        scan.next = level.getGameTime() + 20;
      }
      manager.queue.addLast(scan);
    }
  }

  private VacuumWaterTicker() {}
}
