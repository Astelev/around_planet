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
 public static MoonLandingData get(MinecraftServer server){return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(MoonLandingData::new,MoonLandingData::load),"around_planet_moon_landings");}
 public boolean containsKey(UUID id){return states.containsKey(id);}public SpaceState get(UUID id){return states.get(id);}public void put(UUID id,SpaceState state){states.put(id,state);setDirty();}public void put(UUID id,SpaceState state,PlanetSpin spin){put(id,state);spins.put(id,spin);setDirty();}public PlanetSpin spin(UUID id,PlanetSpin fallback){var saved=spins.get(id);if(saved!=null)return saved;spins.put(id,fallback);setDirty();return fallback;}public void remove(UUID id){spins.remove(id);if(states.remove(id)!=null)setDirty();}public void retain(Set<UUID> live){if(states.keySet().retainAll(live))setDirty();spins.keySet().retainAll(live);}
 public CompoundTag save(CompoundTag tag,HolderLookup.Provider provider){var list=new ListTag();states.forEach((id,s)->{var t=new CompoundTag();t.putUUID("id",id);var spin=spins.get(id);if(spin!=null){t.putDouble("spinAngle",spin.angle());t.putDouble("spinOmega",spin.omega());}t.putDouble("x",s.position().x());t.putDouble("y",s.position().y());t.putDouble("z",s.position().z());t.putDouble("vx",s.velocity().x());t.putDouble("vy",s.velocity().y());t.putDouble("vz",s.velocity().z());list.add(t);});tag.put("entries",list);return tag;}
 public static MoonLandingData load(CompoundTag tag,HolderLookup.Provider provider){var data=new MoonLandingData();for(var entry:tag.getList("entries",Tag.TAG_COMPOUND)){var t=(CompoundTag)entry;if(t.contains("spinAngle"))data.spins.put(t.getUUID("id"),new PlanetSpin(t.getDouble("spinAngle"),t.getDouble("spinOmega")));data.states.put(t.getUUID("id"),new SpaceState(new SpaceVector(t.getDouble("x"),t.getDouble("y"),t.getDouble("z")),new SpaceVector(t.getDouble("vx"),t.getDouble("vy"),t.getDouble("vz"))));}return data;}
}
