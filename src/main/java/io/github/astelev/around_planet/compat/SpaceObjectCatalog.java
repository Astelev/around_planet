package io.github.astelev.around_planet.compat;
import io.github.astelev.around_planet.space.*;
import net.minecraft.server.level.ServerLevel;
import java.util.*;
/** Physical ownership, not merely a leftover trajectory, makes an object selectable. */
public final class SpaceObjectCatalog {
  private static final Map<ServerLevel,Set<UUID>> removed=new WeakHashMap<>();
  public static boolean backed(ServerLevel level,UUID id){return SpaceCells.get(level).all().stream().anyMatch(c->c.id().equals(id))||SpaceDormantData.get(level.getServer()).get(id)!=null;}
  public static void removed(ServerLevel level,UUID ship){removed.computeIfAbsent(level,l->new HashSet<>()).add(ship);}
  public static void tick(ServerLevel level){var gone=removed.remove(level);if(gone==null)return;
    var cells=SpaceCells.get(level);var orbits=SpaceOrbitData.get(level.getServer());var cargo=SpaceCargoData.get(level.getServer());var c=dev.ryanhcode.sable.api.sublevel.SubLevelContainer.getContainer(level);
    // Dimensional moves/splits can replace native objects within the same operation.
    gone.removeIf(id->c.getSubLevel(id)!=null&&!c.getSubLevel(id).isRemoved());
    for(var ship:gone)cargo.remove(ship);
    for(var cell:cells.all()){
      var keep=cell.ships().stream().filter(id->!gone.contains(id)).toList();if(keep.size()==cell.ships().size())continue;
      if(keep.isEmpty())keep=c.getAllSubLevels().stream().filter(s->!s.isRemoved()&&!gone.contains(s.getUniqueId())&&SpaceLocalPhysics.inCell(s,cell)).map(dev.ryanhcode.sable.sublevel.SubLevel::getUniqueId).toList();
      if(keep.isEmpty()){cells.remove(level,cell);orbits.remove(cell.id());}
      else cells.add(level,new SpaceCells.Cell(cell.id(),cell.slot(),cell.x(),cell.y(),cell.z(),cell.originX(),cell.originY(),cell.originZ(),keep));
    }
    var dormant=SpaceDormantData.get(level.getServer());for(var b:dormant.all()){
      var keep=b.members().stream().filter(m->!gone.contains(m.ship())).toList();if(keep.size()==b.members().size())continue;
      if(keep.isEmpty()){dormant.remove(b.orbit());orbits.remove(b.orbit());}else dormant.put(new SpaceDormantData.Binding(b.orbit(),b.name(),b.anchor(),b.returnAltitude(),keep));
    }
  }
  private SpaceObjectCatalog(){}
}
