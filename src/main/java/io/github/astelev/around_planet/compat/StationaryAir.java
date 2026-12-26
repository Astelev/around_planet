package io.github.astelev.around_planet.compat;

import com.maxenonyme.createsubmarine.submarine.block.entity.HullControllerBlockEntity;
import com.maxenonyme.createsubmarine.submarine.block.entity.OxygeneDiffuserBlockEntity;
import com.maxenonyme.createsubmarine.submarine.compartment.HullSeal;
import dev.ryanhcode.sable.Sable;
import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.lifesupport.VacuumEnvironment;
import it.unimi.dsi.fastutil.longs.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Optional world-room adapter. Deep Seas supplies shape/connectivity and its actual oxygen tank.
 */
public final class StationaryAir {
  private static final ResourceLocation CREATIVE =
      ResourceLocation.fromNamespaceAndPath("create_submarine", "creative_oxygenator");
  private static final Map<ServerLevel, Manager> LEVELS = new WeakHashMap<>();
  public static long processedCells, completedRooms, rejectedRegions;

  /** Called by native oxygenator tick hooks, never by a global block/chunk scan. */
  public static void sourceTick(BlockEntity be) {
    if (!(be.getLevel() instanceof ServerLevel level)
        || be.isRemoved()
        || !PlanetConfig.STATIONARY_AIR.get()) return;
    boolean carbonRoom=be instanceof OxygeneDiffuserBlockEntity diffuser
        && PlanetConfig.CARBON_CYCLE.get() && level.hasNeighborSignal(be.getBlockPos())
        && (diffuser.oxygenTank.getFluidAmount()>0 || ((io.github.astelev.around_planet.carbon.CarbonCycle)be).around_planet$carbon().carbon.getFluidAmount()>0);
    if(!carbonRoom&&!io.github.astelev.around_planet.radiation.RadiationConfig.ENABLED.get()&&!VacuumEnvironment.outside(level,be.getBlockPos()))return;
    if (Sable.HELPER.getContaining(level, be.getBlockPos()) != null) return;
    boolean creative =
        be instanceof HullControllerBlockEntity
            && BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock()).equals(CREATIVE);
    if (!creative && !(be instanceof OxygeneDiffuserBlockEntity)) return;
    var manager = LEVELS.computeIfAbsent(level, k -> new Manager());
    var source = manager.sources.get(be.getBlockPos());
    if (source == null || source.entity != be) {
      if (source != null){StationaryHullPressure.forget(level,source.pos);manager.remove(source);}
      source = new Source(be, creative);
      manager.sources.put(source.pos, source);
      manager.index(source, true);
    }
    source.lastTick = level.getGameTime();
    StationaryHullPressure.tick(level,source.pos,source.revision,source.pressureWalls,!source.dirty&&source.live(level));
    if (!creative && source.live(level) && level.getGameTime() % 20 == 0) {
      ((io.github.astelev.around_planet.carbon.CarbonCycle)be).around_planet$carbon().consume(50, IFluidHandler.FluidAction.EXECUTE);
      be.setChanged();
    }
    manager.enqueue(source);
  }

  /** Geometry remains available to a powered greenhouse when its oxygen output is being extracted. */
  public static DiffuserPlantRooms.Geometry plantRoom(BlockEntity be) {
    if (!(be.getLevel() instanceof ServerLevel level)) return null;
    var manager=LEVELS.get(level);if(manager==null)return null;
    var source=manager.sources.get(be.getBlockPos());
    if(source==null||source.entity!=be||source.dirty||source.rooms.isEmpty()||!source.scanReady(level))return null;
    int size=0;for(var room:source.rooms)size+=room.size();
    var rooms=java.util.List.copyOf(source.rooms);
    return new DiffuserPlantRooms.Geometry(source,source.revision,size,()->rooms.stream().flatMap(room->java.util.stream.StreamSupport.stream(room.spliterator(),false).map(BlockPos::of)).iterator());
  }

  public static io.github.astelev.around_planet.radiation.RadiationRoom radiationRoom(ServerLevel level,BlockPos pos){
    var manager=LEVELS.get(level);if(manager==null||!PlanetConfig.STATIONARY_AIR.get())return null;
    var candidates=manager.chunks.get(ChunkPos.asLong(pos));if(candidates==null)return null;
    for(var source:candidates){if(source.dirty||!source.live(level))continue;for(var room:source.rooms)if(room.contains(pos.asLong())){
      var walls=source.roomWalls.get(room);if(walls==null)return null;
      Iterable<BlockPos> hull=()->walls.longStream().mapToObj(BlockPos::of).iterator();
      return new io.github.astelev.around_planet.radiation.RadiationRoom(room,source.revision,hull,p->room.contains(p.asLong()),p->p,p->p);
    }}return null;
  }

  public static boolean breathable(ServerLevel level, BlockPos pos, boolean adjacent) {
    if (!PlanetConfig.STATIONARY_AIR.get()) return false;
    var manager = LEVELS.get(level);
    if (manager == null) return false;
    var candidates = manager.chunks.get(ChunkPos.asLong(pos));
    if (candidates == null) return false;
    for (var source : candidates) {
      if (source.dirty || !source.live(level)) continue;
      for (var room : source.rooms) {
        if (room.contains(pos.asLong())) return true;
        if (adjacent)
          for (var side : Direction.values())
            if (room.contains(pos.relative(side).asLong())) return true;
      }
    }
    return false;
  }

  public static void tick(ServerLevel level) {
    var manager = LEVELS.get(level);
    if (manager == null) return;
    if (!PlanetConfig.STATIONARY_AIR.get()
        || manager.radius != PlanetConfig.AIR_SCAN_RADIUS.get()
        || manager.limit != PlanetConfig.AIR_ROOM_LIMIT.get()) {
      LEVELS.remove(level);StationaryHullPressure.clear(level);
      return;
    }
    for (var source : new ArrayList<>(manager.sources.values()))
      if (!source.present(level)) {
        StationaryHullPressure.forget(level,source.pos);manager.remove(source);
      }
    int budget = PlanetConfig.AIR_SCAN_BUDGET.get();
    long deadline = System.nanoTime() + 2_000_000;
    while (budget > 0 && !manager.ready.isEmpty() && System.nanoTime() < deadline) {
      var source = manager.ready.removeFirst();
      source.queued = false;
      if (manager.sources.get(source.pos) != source || !source.scanReady(level)) continue;
      int used = source.step(level, manager.radius, manager.limit, Math.min(128, budget), deadline);
      budget -= used;
      manager.enqueue(source);
    }
  }

  /** Shape changes invalidate nearby rooms before another player/machine can use old air. */
  public static void changed(ServerLevel level, BlockPos pos, BlockState old, BlockState state) {
    if (old == null || old == state) return;
    var manager = LEVELS.get(level);
    if (manager == null) return;
    var sources = manager.chunks.get(ChunkPos.asLong(pos));
    if (sources == null) return;
    if (HullSeal.same(HullSeal.of(old), HullSeal.of(state))) return;
    for (var source : sources)
      if (source.inRange(pos, manager.radius + 1)) {
        source.invalidate();
        manager.enqueue(source);
      }
  }

  public static void chunkChanged(ServerLevel level, ChunkPos pos) {
    var manager = LEVELS.get(level);
    if (manager == null) return;
    var sources = manager.chunks.get(pos.toLong());
    if (sources != null)
      for (var source : sources) {
        source.invalidate();
        manager.enqueue(source);
      }
  }

  public static void clear(ServerLevel level) {
    LEVELS.remove(level);StationaryHullPressure.clear(level);
  }

  private static HullSeal.Shape shape(ServerLevel level, BlockPos pos) {
    if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)) return null;
    return HullSeal.of(level.getBlockState(pos));
  }

  private static final class Manager {
    final int radius = PlanetConfig.AIR_SCAN_RADIUS.get(),
        limit = PlanetConfig.AIR_ROOM_LIMIT.get();
    final Map<BlockPos, Source> sources = new LinkedHashMap<>();
    final Long2ObjectOpenHashMap<Set<Source>> chunks = new Long2ObjectOpenHashMap<>();
    final ArrayDeque<Source> ready = new ArrayDeque<>();

    void enqueue(Source source) {
      if (!source.queued && (source.dirty || !source.jobs.isEmpty() || !source.seeds.isEmpty())) {
        source.queued = true;
        ready.addLast(source);
      }
    }

    void index(Source source, boolean add) {
      int r = radius + 1;
      for (int x = (source.pos.getX() - r) >> 4; x <= (source.pos.getX() + r) >> 4; x++)
        for (int z = (source.pos.getZ() - r) >> 4; z <= (source.pos.getZ() + r) >> 4; z++) {
          long key = ChunkPos.asLong(x, z);
          if (add) chunks.computeIfAbsent(key, k -> new HashSet<>()).add(source);
          else {
            var set = chunks.get(key);
            if (set != null) {
              set.remove(source);
              if (set.isEmpty()) chunks.remove(key);
            }
          }
        }
    }

    void remove(Source source) {
      sources.remove(source.pos);
      index(source, false);
      ready.remove(source);
      source.queued = false;
    }
  }

  private static final class Source {
    final BlockEntity entity;
    final BlockPos pos;
    final boolean creative;
    final List<LongOpenHashSet> rooms = new ArrayList<>();
    final LongOpenHashSet pressureWalls=new LongOpenHashSet();
    final Map<LongOpenHashSet,LongOpenHashSet> roomWalls=new IdentityHashMap<>();
    final LongOpenHashSet covered = new LongOpenHashSet();
    final ArrayDeque<BlockPos> seeds = new ArrayDeque<>();
    long lastTick,revision;
    boolean dirty = true, queued;
    final ArrayDeque<Job> jobs = new ArrayDeque<>();

    Source(BlockEntity entity, boolean creative) {
      this.entity = entity;
      this.pos = entity.getBlockPos().immutable();
      this.creative = creative;
    }

    boolean present(ServerLevel level) {
      return level.getGameTime() - lastTick <= 40
          && level.hasChunkAt(pos)
          && !entity.isRemoved()
          && level.getBlockEntity(pos) == entity;
    }

    boolean scanReady(ServerLevel level) {return present(level)&&(creative||level.hasNeighborSignal(pos));}

    boolean live(ServerLevel level) {
      return present(level)
          && (creative
              ? BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).equals(CREATIVE)
              : level.hasNeighborSignal(pos)
                  && ((OxygeneDiffuserBlockEntity) entity).oxygenTank.getFluidAmount() > 0);
    }

    boolean inRange(BlockPos p, int radius) {
      return Math.abs((long) p.getX() - pos.getX()) <= radius
          && Math.abs((long) p.getY() - pos.getY()) <= radius
          && Math.abs((long) p.getZ() - pos.getZ()) <= radius;
    }

    void invalidate() {
      revision++;
      dirty = true;
      rooms.clear();pressureWalls.clear();roomWalls.clear();
      covered.clear();
      seeds.clear();
      jobs.clear();
    }

    int step(ServerLevel level, int radius, int limit, int budget, long deadline) {
      if (dirty) {
        dirty = false;
        if (creative) for (var side : Direction.values()) seeds.add(pos.relative(side));
        else seeds.add(pos.above());
      }
      int used = 0;
      while (used < budget && System.nanoTime() < deadline) {
        if (!seeds.isEmpty()) {
          var seed = seeds.removeFirst();
          used++;
          if (covered.contains(seed.asLong())) continue;
          var shape = shape(level, seed);
          if (shape != null && shape.passable()) jobs.addLast(new Job(seed));
          continue;
        }
        if (jobs.isEmpty()) break;
        var job = jobs.removeFirst();
        if (covered.contains(job.root)) continue;
        int slice = Math.min(budget, used + 32);
        while (used < slice
            && !job.queue.isEmpty()
            && !job.failed
            && System.nanoTime() < deadline) {
          var p = BlockPos.of(job.queue.dequeueLong());
          var from = shape(level, p);
          used++;
          processedCells++;
          if (from == null) {
            job.failed = true;
          } else
            for (var side : Direction.values()) {
              if (!HullSeal.connects(from, side, HullSeal.OPEN)) continue;
              var next = p.relative(side);
              if (!inRange(next, radius)) {
                job.failed = true;
                break;
              }
              var to = shape(level, next);
              if (to == null) {
                job.failed = true;
                break;
              }
              if (!to.passable() || !HullSeal.connects(from, side, to)){job.walls.add(next.asLong());continue;}
              if (job.cells.add(next.asLong())) {
                if (job.cells.size() > limit) {
                  job.failed = true;
                  break;
                }
                job.queue.enqueue(next.asLong());
              }
            }
        }
        // Seeds reached by this search belong to the same connected region.
        jobs.removeIf(other -> job.cells.contains(other.root));
        if (job.failed || job.queue.isEmpty()) {
          covered.addAll(job.cells);
          if (job.failed) rejectedRegions++;
          else {
            rooms.add(job.cells);pressureWalls.addAll(job.walls);roomWalls.put(job.cells,job.walls);
            completedRooms++;
          }
        } else jobs.addLast(job);
      }
      return used;
    }
  }

  private static final class Job {
    final LongOpenHashSet cells = new LongOpenHashSet();
    final LongOpenHashSet walls = new LongOpenHashSet();
    final LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
    final long root;
    boolean failed;

    Job(BlockPos seed) {
      root = seed.asLong();
      cells.add(root);
      queue.enqueue(root);
    }
  }

  private StationaryAir() {}
}
