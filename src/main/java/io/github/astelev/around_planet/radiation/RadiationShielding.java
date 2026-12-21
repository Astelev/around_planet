package io.github.astelev.around_planet.radiation;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * Samples existing hull faces incrementally, only for rooms that have observers. No flood fills.
 */
@EventBusSubscriber(modid = "around_planet")
public final class RadiationShielding {
  private static final Map<ServerLevel, Data> LEVELS = new IdentityHashMap<>();
  private static final ThreadLocal<Scope> CURRENT = new ThreadLocal<>();

  private static final class Data {
    final Map<Object, Entry> entries = new IdentityHashMap<>();
    final ArrayDeque<Entry> queue = new ArrayDeque<>();
  }

  private static final class Entry {
    RadiationRoom room;
    long used, finished = Long.MIN_VALUE;
    double transmission = 1;
    Iterator<BlockPos> iterator;
    BlockPos wall;
    int face, layer;
    boolean ray, queued;
    double optical, sum;
    int rays;

    Entry(RadiationRoom room) {
      this.room = room;
    }

    void start() {
      iterator = room.hull().iterator();
      wall = null;
      face = 0;
      layer = 0;
      ray = false;
      optical = 0;
      sum = 0;
      rays = 0;
    }

    int step(ServerLevel level, int budget) {
      int count = 0;
      while (count < budget) {
        count++;
        if (wall == null) {
          if (!iterator.hasNext()) {
            transmission = rays > 0 ? Math.clamp(sum / rays, 0, 1) : 1;
            finished = level.getGameTime();
            iterator = null;
            break;
          }
          wall = iterator.next();
          face = 0;
        }
        if (face == 6) {
          wall = null;
          continue;
        }
        var direction = Direction.values()[face];
        if (!ray) {
          if (!room.internal().test(wall.relative(direction.getOpposite()))) {
            face++;
            continue;
          }
          ray = true;
          layer = 0;
          optical = 0;
        }
        var pos = wall.relative(direction, layer);
        if (layer > 0 && room.internal().test(pos)) {
          ray = false;
          face++;
          continue;
        }
        var sample = material(level, room, pos);
        if (sample == null) {
          sum += ShieldingMath.transmission(optical);
          rays++;
          ray = false;
          face++;
          continue;
        }
        optical += ShieldingMaterials.optical(level, sample.pos(), sample.state());
        if (++layer >= RadiationConfig.SHIELD_LAYERS.get()) {
          sum += ShieldingMath.transmission(optical);
          rays++;
          ray = false;
          face++;
        }
      }
      return count;
    }
  }

  private record Sample(BlockPos pos, BlockState state) {}

  private static Sample material(ServerLevel level, RadiationRoom room, BlockPos local) {
    BlockState state =
        level.hasChunkAt(local)
            ? com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker
                .realBlockState(level, local)
            : null;
    if (state != null && !state.isAir()) return new Sample(local, state);
    var world = BlockPos.containing(room.world().apply(Vec3.atCenterOf(local)));
    if (world.equals(local)) return state == null ? null : new Sample(local, state);
    if (level.hasChunkAt(world)) return new Sample(world, level.getBlockState(world));
    return state == null ? null : new Sample(local, state);
  }

  public static final class Scope implements AutoCloseable {
    private final Scope previous;
    private final RadiationRoom room;
    public final double transmission;

    Scope(RadiationRoom room, double value) {
      this.previous = CURRENT.get();
      this.room = room;
      this.transmission = value;
      CURRENT.set(this);
    }

    public void close() {
      if (previous == null) CURRENT.remove();
      else CURRENT.set(previous);
    }
  }

  public static Scope sample(ServerLevel level, Vec3 point) {
    RadiationRoom room =
        net.neoforged.fml.ModList.get().isLoaded("create_submarine")
            ? io.github.astelev.around_planet.compat.DeepSeasAir.radiationRoom(level, point)
            : null;
    if (room == null) return new Scope(null, 1);
    var data = LEVELS.computeIfAbsent(level, l -> new Data());
    var entry = data.entries.get(room.token());
    if (entry == null || entry.room.revision() != room.revision()) {
      entry = new Entry(room);
      data.entries.put(room.token(), entry);
    }
    entry.room = room;
    entry.used = level.getGameTime();
    if (entry.iterator == null
        && (entry.finished == Long.MIN_VALUE
            || entry.used - entry.finished >= RadiationConfig.SHIELD_REFRESH.get())) entry.start();
    if (entry.iterator != null && !entry.queued) {
      entry.queued = true;
      data.queue.addLast(entry);
    }
    return new Scope(room, RadiationConfig.ROOM_FACTOR.get() * entry.transmission);
  }

  public static double sourceFactor(Vec3 source) {
    var scope = CURRENT.get();
    return scope == null || scope.room == null || scope.room.containsSource(source)
        ? 1
        : scope.transmission;
  }

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) {
    if (!(event.getLevel() instanceof ServerLevel level)) return;
    var data = LEVELS.get(level);
    if (data == null) return;
    data.entries.values().removeIf(e -> level.getGameTime() - e.used > 200);
    int budget = RadiationConfig.SHIELD_BUDGET.get();
    long deadline = System.nanoTime() + 2_000_000;
    while (budget > 0 && !data.queue.isEmpty() && System.nanoTime() < deadline) {
      var e = data.queue.removeFirst();
      e.queued = false;
      if (data.entries.get(e.room.token()) != e || e.iterator == null) continue;
      budget -= e.step(level, Math.min(64, budget));
      if (e.iterator != null) {
        e.queued = true;
        data.queue.addLast(e);
      }
    }
  }

  @SubscribeEvent
  public static void close(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
    LEVELS.remove(event.getLevel());
  }

  private RadiationShielding() {}
}
