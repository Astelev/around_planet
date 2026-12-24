package io.github.astelev.around_planet.radio;
import java.util.*;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.joml.Vector3d;
/** Loaded relays only; movement updates positions, never requests chunks or loads ships. */
public final class RadioRuntime {
 public record Site(Vector3d point,UUID frame){}
 private record Entry(RadioRelayBlockEntity be,Site site){}
 private static final class State {final Set<RadioRelayBlockEntity> loaded=Collections.newSetFromMap(new IdentityHashMap<>());Map<Couple<Frequency>,List<Entry>> index=Map.of();}
 private static final Map<ServerLevel,State> STATES=new IdentityHashMap<>();
 private static final Map<UUID,RadioRelayBlockEntity> LIVE=new HashMap<>();
 public static boolean valid(RadioRelayBlockEntity be){return !be.isRemoved()&&be.getLevel() instanceof ServerLevel l&&l.hasChunkAt(be.getBlockPos())&&l.getBlockEntity(be.getBlockPos())==be;}
 public static void add(RadioRelayBlockEntity be){if(!(be.getLevel() instanceof ServerLevel l))return;var old=LIVE.get(be.id());if(old!=null&&old!=be&&valid(old))be.freshId();LIVE.put(be.id(),be);STATES.computeIfAbsent(l,k->new State()).loaded.add(be);io.github.astelev.around_planet.fuel.FuelMassBridge.registerContainerDefault(be.getBlockState(),8);changed(be);}
 public static void changed(RadioRelayBlockEntity be){if(!(be.getLevel() instanceof ServerLevel l)||be.isRemoved())return;STATES.computeIfAbsent(l,k->new State()).loaded.add(be);rebuild(l);updateMarker(l,be);RadioPayload.sync(l.getServer());}
 public static void remove(RadioRelayBlockEntity be,boolean broken){if(!(be.getLevel() instanceof ServerLevel l))return;var owner=LIVE.get(be.id());if(owner==be)LIVE.remove(be.id());var state=STATES.get(l);if(state!=null){state.loaded.remove(be);rebuild(l);}if(broken&&(owner==null||owner==be))RadioCatalog.get(l.getServer()).remove(be.id());RadioPayload.sync(l.getServer());}
 public static void removedShip(ServerLevel level,dev.ryanhcode.sable.sublevel.SubLevel ship){var catalog=RadioCatalog.get(level.getServer());var ids=catalog.forShip(ship.getUniqueId());var state=STATES.get(level);if(state!=null)for(var be:List.copyOf(state.loaded))if(ids.contains(be.id())||dev.ryanhcode.sable.Sable.HELPER.getContaining(level,be.getBlockPos())==ship)remove(be,true);catalog.removeShip(ship.getUniqueId());RadioPayload.sync(level.getServer());}
 public static boolean online(UUID id){var be=LIVE.get(id);return be!=null&&valid(be);}
 public static Couple<Frequency> key(RadioRelayBlockEntity be,int pair){var a=be.frequency(pair*2);var b=be.frequency(pair*2+1);return a.isEmpty()&&b.isEmpty()?null:Couple.create(Frequency.of(a),Frequency.of(b));}
 public static boolean interested(ServerLevel l,Couple<Frequency> key){var s=STATES.get(l);return s!=null&&s.index.containsKey(key);}
 private static void rebuild(ServerLevel l){var state=STATES.get(l);if(state==null)return;var keys=new HashSet<>(state.index.keySet());var index=new HashMap<Couple<Frequency>,List<Entry>>();
  state.loaded.removeIf(be->{if(valid(be))return false;LIVE.remove(be.id(),be);return true;});for(var be:state.loaded){var site=site(l,be.getBlockPos());for(int i=0;i<RadioConfig.CHANNELS.get();i++){var key=key(be,i);if(key!=null)index.computeIfAbsent(key,k->new ArrayList<>()).add(new Entry(be,site));}}
  state.index=index;keys.addAll(index.keySet());for(var key:keys)RadioNetwork.refresh(l,key);
 }
 public static Site site(ServerLevel l,BlockPos pos){
  var p=io.github.astelev.around_planet.compat.SpaceSensorNavigation.worldPoint(l,pos);UUID frame=null;
  if(io.github.astelev.around_planet.space.SpaceCells.hasCells(l)){
   var ship=dev.ryanhcode.sable.Sable.HELPER.getContaining(l,pos);var cells=io.github.astelev.around_planet.space.SpaceCells.get(l);var cell=ship==null?null:cells.forShip(ship.getUniqueId());
   if(cell==null)cell=cells.all().stream().filter(c->c.contains(p.x,p.y,p.z)).findFirst().orElse(null);if(cell!=null)frame=cell.id();
  }return new Site(p,frame);
 }
 public static double distanceSquared(ServerLevel l,Site a,Site b){var topology=io.github.astelev.around_planet.border.PlanetBorders.get(l.getWorldBorder());double width=a.frame()==null&&b.frame()==null&&topology!=null?topology.width():0;var p=a.point();var q=b.point();return RadioMath.distanceSquared(p.x,p.y,p.z,q.x,q.y,q.z,width);}
 public static int boost(ServerLevel l,Couple<Frequency> key,Site site){var state=STATES.get(l);if(state==null)return 0;int range=0;for(var entry:state.index.getOrDefault(key,List.of()))if(valid(entry.be())&&Objects.equals(site.frame(),entry.site().frame())&&RadioMath.reaches(distanceSquared(l,site,entry.site()),RadioConfig.LOCAL_RADIUS.get()))range=Math.max(range,entry.be().range());return range;}
 private static void updateMarker(ServerLevel l,RadioRelayBlockEntity be){if(!valid(be))return;var catalog=RadioCatalog.get(l.getServer());var site=site(l,be.getBlockPos());if(be.hidden()||site.frame()!=null){catalog.remove(be.id());return;}var p=site.point();var ship=dev.ryanhcode.sable.Sable.HELPER.getContaining(l,be.getBlockPos());catalog.put(new RadioCatalog.Marker(be.id(),l.dimension().location(),be.label(),p.x,p.y,p.z),ship==null?null:ship.getUniqueId());}
 public static void tick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post e){var server=e.getServer();RadioNetwork.flush();if(server.getTickCount()%5==0)for(var l:List.copyOf(STATES.keySet())){rebuild(l);for(var be:List.copyOf(STATES.get(l).loaded))updateMarker(l,be);}if(server.getTickCount()%20==0)RadioPayload.sync(server);}
 public static void stop(net.neoforged.neoforge.event.server.ServerStoppedEvent e){STATES.clear();LIVE.clear();RadioNetwork.clear();RadioPayload.clear();}
 private RadioRuntime(){}
}
