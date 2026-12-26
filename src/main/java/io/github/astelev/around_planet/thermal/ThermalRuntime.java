package io.github.astelev.around_planet.thermal;
import java.util.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
/** Only loaded thermal machines; no chunk scans, work threads or pipe energy stores. */
@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet")
public final class ThermalRuntime {
 private static final Map<Level,Set<BlockEntity>> LOADED=new WeakHashMap<>();
 public static void add(BlockEntity be){if(be.getLevel()==null||be.getLevel().isClientSide)return;var set=LOADED.computeIfAbsent(be.getLevel(),k->Collections.newSetFromMap(new IdentityHashMap<>()));if(set.add(be))ThermalNetworks.invalidate(be.getLevel());}
 public static void remove(BlockEntity be){var set=LOADED.get(be.getLevel());if(set!=null){set.remove(be);if(set.isEmpty())LOADED.remove(be.getLevel());}if(be.getLevel()!=null)ThermalNetworks.invalidate(be.getLevel());}
 public static List<BlockEntity> loaded(Level level){var set=LOADED.get(level);return set==null?List.of():set.stream().filter(be->!be.isRemoved()&&level.hasChunkAt(be.getBlockPos())&&level.getBlockEntity(be.getBlockPos())==be).toList();}
 public static void step(Level level){synchronized(ThermalNetworks.class){stepLocked(level);}}
 private static void stepLocked(Level level){var machines=loaded(level);ThermalNetworks.balance(level,machines);for(var be:machines)if(be instanceof RadiatorBlockEntity r)r.cool();for(var be:machines)if(be instanceof PeltierBlockEntity p)p.transferHeat();ThermalNetworks.equalize(level,machines);for(var be:machines){if(be instanceof PeltierBlockEntity p){p.a=p.hot.value();p.b=p.cold.value();}be.setChanged();}}
 @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.event.tick.LevelTickEvent.Post e){if(!e.getLevel().isClientSide)step(e.getLevel());}
 @net.neoforged.bus.api.SubscribeEvent public static void unload(net.neoforged.neoforge.event.level.LevelEvent.Unload e){if(e.getLevel() instanceof Level level){LOADED.remove(level);ThermalNetworks.invalidate(level);}}
 @net.neoforged.bus.api.SubscribeEvent public static void chunkLoad(net.neoforged.neoforge.event.level.ChunkEvent.Load e){if(e.getLevel() instanceof Level l)ThermalNetworks.invalidate(l);}
 @net.neoforged.bus.api.SubscribeEvent public static void chunkUnload(net.neoforged.neoforge.event.level.ChunkEvent.Unload e){if(e.getLevel() instanceof Level l)ThermalNetworks.invalidate(l);}
 private ThermalRuntime(){}
}
