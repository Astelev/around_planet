package io.github.astelev.around_planet.radio;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.saveddata.SavedData;
/** Public last-known locations survive chunk unloading. Hidden relays never enter this catalog. */
public final class RadioCatalog extends SavedData {
 public record Marker(UUID id,ResourceLocation dimension,String name,double x,double y,double z){}
 private final Map<UUID,Marker> markers=new LinkedHashMap<>();private final Map<UUID,UUID> ships=new HashMap<>();
 public static RadioCatalog get(net.minecraft.server.MinecraftServer s){return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(RadioCatalog::new,RadioCatalog::load),"around_planet_radio_relays");}
 public List<Marker> all(){return List.copyOf(markers.values());}
 public void put(Marker marker){put(marker,null);}
 public void put(Marker marker,UUID ship){var old=ships.get(marker.id());if(ship==null)ships.remove(marker.id());else ships.put(marker.id(),ship);if(!marker.equals(markers.put(marker.id(),marker))||!Objects.equals(old,ship))setDirty();}
 public Set<UUID> forShip(UUID ship){return ships.entrySet().stream().filter(e->e.getValue().equals(ship)).map(Map.Entry::getKey).collect(java.util.stream.Collectors.toSet());}
 public void removeShip(UUID ship){for(var id:forShip(ship))remove(id);}
 public void remove(UUID id){ships.remove(id);if(markers.remove(id)!=null)setDirty();}
 public static RadioCatalog load(CompoundTag n,HolderLookup.Provider r){var data=new RadioCatalog();for(var tag:n.getList("Relays",Tag.TAG_COMPOUND)){var t=(CompoundTag)tag;var dimension=ResourceLocation.tryParse(t.getString("Dimension"));if(!t.hasUUID("Id")||dimension==null)continue;double x=t.getDouble("X"),y=t.getDouble("Y"),z=t.getDouble("Z");if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))continue;String name=t.getString("Name");if(name.length()>64)name=name.substring(0,64);var m=new Marker(t.getUUID("Id"),dimension,name,x,y,z);data.markers.put(m.id(),m);if(t.hasUUID("Ship"))data.ships.put(m.id(),t.getUUID("Ship"));}return data;}
 @Override public CompoundTag save(CompoundTag n,HolderLookup.Provider r){var list=new ListTag();for(var m:markers.values()){var t=new CompoundTag();t.putUUID("Id",m.id());if(ships.containsKey(m.id()))t.putUUID("Ship",ships.get(m.id()));t.putString("Dimension",m.dimension().toString());t.putString("Name",m.name());t.putDouble("X",m.x());t.putDouble("Y",m.y());t.putDouble("Z",m.z());list.add(t);}n.put("Relays",list);return n;}
}
