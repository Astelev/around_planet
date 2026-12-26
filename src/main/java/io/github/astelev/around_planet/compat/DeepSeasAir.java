package io.github.astelev.around_planet.compat;

import com.maxenonyme.createsubmarine.CreateSubmarine;
import com.maxenonyme.createsubmarine.submarine.block.entity.HullControllerBlockEntity;
import com.maxenonyme.createsubmarine.submarine.block.entity.OxygeneDiffuserBlockEntity;
import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/**
 * Native ship-room bridge plus bounded world-room adapter. Deep Seas owns ship topology and tanks.
 */
public final class DeepSeasAir {
  private record Emitters(long tick, List<BlockPos> positions) {}

  private static final Map<ServerLevel, Map<UUID, Emitters>> CACHE = new WeakHashMap<>();

  public static boolean breathable(LivingEntity entity) {
    if (!(entity.level() instanceof ServerLevel level)) return false;
    return breathableWorld(level, VacuumSable.worldEye(entity), false);
  }

  public static boolean breathable(ServerLevel level, BlockPos pos, boolean adjacentAir) {
    return breathableWorld(level, VacuumSable.worldPosition(level, pos), adjacentAir);
  }

  private static boolean breathableWorld(
      ServerLevel level, org.joml.Vector3d world, boolean adjacentAir) {
    if (StationaryAir.breathable(
        level, BlockPos.containing(world.x, world.y, world.z), adjacentAir)) return true;
    var container = SubLevelContainer.getContainer(level);
    if (container == null) return false;
    for (var ship : container.getAllSubLevels()) {
      if (ship.isRemoved()) continue;
      var bounds = ship.boundingBox();
      if (world.x < bounds.minX()
          || world.x > bounds.maxX()
          || world.y < bounds.minY()
          || world.y > bounds.maxY()
          || world.z < bounds.minZ()
          || world.z > bounds.maxZ()) continue;
      var id = ship.getUniqueId();
      var local = ship.logicalPose().transformPositionInverse(new org.joml.Vector3d(world));
      var eye = BlockPos.containing(local.x, local.y, local.z);
      for (var room : CompartmentTracker.getCompartments(id)) {
        boolean inside = room.internal().contains(eye);
        if (!inside && adjacentAir)
          for (var side : net.minecraft.core.Direction.values())
            if (room.internal().contains(eye.relative(side))) {
              inside = true;
              break;
            }
        if (!room.sealed() || !inside || CompartmentTracker.isBreached(id, room)) continue;
        if(supplied(level,ship,room))return true;
      }
    }
    return false;
  }

  public static io.github.astelev.around_planet.radiation.RadiationRoom radiationRoom(ServerLevel level,net.minecraft.world.phys.Vec3 point){
    var stationary=StationaryAir.radiationRoom(level,BlockPos.containing(point));if(stationary!=null)return stationary;
    var container=SubLevelContainer.getContainer(level);if(container==null)return null;
    for(var ship:container.getAllSubLevels()){
      if(ship.isRemoved())continue;var bounds=ship.boundingBox();if(point.x<bounds.minX()||point.x>bounds.maxX()||point.y<bounds.minY()||point.y>bounds.maxY()||point.z<bounds.minZ()||point.z>bounds.maxZ())continue;
      var local=ship.logicalPose().transformPositionInverse(new org.joml.Vector3d(point.x,point.y,point.z));var pos=BlockPos.containing(local.x,local.y,local.z);
      for(var room:CompartmentTracker.getCompartments(ship.getUniqueId()))if(room.sealed()&&room.internal().contains(pos)&&supplied(level,ship,room)){
        return new io.github.astelev.around_planet.radiation.RadiationRoom(room.internal(),0,room.hull(),room.internal()::contains,p->{var v=ship.logicalPose().transformPositionInverse(new org.joml.Vector3d(p.x,p.y,p.z));return new net.minecraft.world.phys.Vec3(v.x,v.y,v.z);},p->{var v=ship.logicalPose().transformPosition(new org.joml.Vector3d(p.x,p.y,p.z));return new net.minecraft.world.phys.Vec3(v.x,v.y,v.z);});
      }
    }return null;
  }

  /** Native room topology with a live source check, shared by breathing and hull loading. */
  public static boolean supplied(ServerLevel level,ServerSubLevel ship,com.maxenonyme.createsubmarine.submarine.compartment.CompartmentDetector.Component room){
    if(!room.sealed()||CompartmentTracker.isBreached(ship.getUniqueId(),room))return false;
        for (var pos : emitters(level, ship)) {
          if (!level.hasChunkAt(pos)) continue;
          var source = level.getBlockEntity(pos);
          if (source instanceof HullControllerBlockEntity
              && !source.isRemoved()
              && level.getBlockState(pos).is(CreateSubmarine.CREATIVE_OXYGENATOR.get())) {
            // Creative oxygenators are full cubes. Any face adjoining this room can
            // supply it, including a source mounted in a wall or ceiling.
            if (room.internal().contains(pos)) return true;
            for (var side : net.minecraft.core.Direction.values())
              if (room.internal().contains(pos.relative(side))) return true;
          }
          if (!room.internal().contains(pos) && !room.internal().contains(pos.above())) continue;
          // Live checks also invalidate a cached source immediately after removal,
          // replacement, loss of power or exhaustion of its native oxygen tank.
          if (source instanceof OxygeneDiffuserBlockEntity diffuser
              && !diffuser.isRemoved()
              && diffuser.oxygenTank.getFluidAmount() > 0
              && level.hasNeighborSignal(pos)) return true;
        }
    return false;
  }

  private static List<BlockPos> emitters(ServerLevel level, ServerSubLevel ship) {
    var cache = CACHE.computeIfAbsent(level, k -> new HashMap<>());
    var old = cache.get(ship.getUniqueId());
    long now = level.getGameTime();
    if (old != null && now - old.tick() < 5) return old.positions();
    cache.keySet().removeIf(id -> SubLevelContainer.getContainer(level).getSubLevel(id) == null);
    var positions = new ArrayList<BlockPos>();
    for (var holder : ship.getPlot().getLoadedChunks())
      for (var be : holder.getChunk().getBlockEntities().values())
        if ((be instanceof OxygeneDiffuserBlockEntity || be instanceof HullControllerBlockEntity)
            && !be.isRemoved()) positions.add(be.getBlockPos().immutable());
    var sample = new Emitters(now, List.copyOf(positions));
    cache.put(ship.getUniqueId(), sample);
    return sample.positions();
  }

  public static void clear(ServerLevel level) {
    CACHE.remove(level);
  }

  private DeepSeasAir() {}
}
