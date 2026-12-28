package io.github.astelev.around_planet.space;
import net.minecraft.nbt.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;
/** Captured entry state survives a save while destination chunks are still preparing. */
public final class MoonLandingData extends SavedData {
 private final Map<UUID,SpaceState> states=new HashMap<>();
 private final Map<UUID,PlanetSpin> spins=new HashMap<>();
 private final Set<UUID> legacyContacts=new HashSet<>();
 public static MoonLandingData get(MinecraftServer server){return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(MoonLandingData::new,MoonLandingData::load),"around_planet_moon_landings");}
 public boolean containsKey(UUID id){return states.containsKey(id);}
 public SpaceState get(UUID id){
  var state=states.get(id);
  return legacyContacts.contains(id) ? new SpaceState(reorient(state.position()),reorient(state.velocity())) : state;
 }
 /** Return the contact basis in the same inertial axes as the stored ship attitude. */
 public SpaceFrame destinationFrame(UUID id,SpaceFrame frame){
  return legacyContacts.contains(id)
      ? new SpaceFrame(reorient(frame.east()),reorient(frame.up()),reorient(frame.south()))
      : frame;
 }
 // A half turn about +Y maps the old chart to the new one and reverses the axial rotation.
 private static SpaceVector reorient(SpaceVector vector){return new SpaceVector(-vector.x(),vector.y(),-vector.z());}
 public void put(UUID id,SpaceState state){legacyContacts.remove(id);states.put(id,state);setDirty();}public void put(UUID id,SpaceState state,PlanetSpin spin){put(id,state);spins.put(id,spin);setDirty();}public PlanetSpin spin(UUID id,PlanetSpin fallback){var saved=spins.get(id);if(saved!=null)return saved;spins.put(id,fallback);setDirty();return fallback;}public void remove(UUID id){legacyContacts.remove(id);spins.remove(id);if(states.remove(id)!=null)setDirty();}public void retain(Set<UUID> live){if(states.keySet().retainAll(live))setDirty();spins.keySet().retainAll(live);legacyContacts.retainAll(live);}
 public CompoundTag save(CompoundTag tag,HolderLookup.Provider provider){var list=new ListTag();states.forEach((id,s)->{var t=new CompoundTag();t.putUUID("id",id);t.putBoolean("legacyChart",legacyContacts.contains(id));var spin=spins.get(id);if(spin!=null){t.putDouble("spinAngle",spin.angle());t.putDouble("spinOmega",spin.omega());}t.putDouble("x",s.position().x());t.putDouble("y",s.position().y());t.putDouble("z",s.position().z());t.putDouble("vx",s.velocity().x());t.putDouble("vy",s.velocity().y());t.putDouble("vz",s.velocity().z());list.add(t);});tag.put("entries",list);return tag;}
 public static MoonLandingData load(CompoundTag tag,HolderLookup.Provider provider){var data=new MoonLandingData();for(var entry:tag.getList("entries",Tag.TAG_COMPOUND)){var t=(CompoundTag)entry;if(t.contains("spinAngle")){
   data.spins.put(t.getUUID("id"),new PlanetSpin(t.getDouble("spinAngle"),t.getDouble("spinOmega")));
   if(!t.contains("legacyChart")||t.getBoolean("legacyChart"))data.legacyContacts.add(t.getUUID("id"));
  }data.states.put(t.getUUID("id"),new SpaceState(new SpaceVector(t.getDouble("x"),t.getDouble("y"),t.getDouble("z")),new SpaceVector(t.getDouble("vx"),t.getDouble("vy"),t.getDouble("vz"))));}return data;}
}
