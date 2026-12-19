package io.github.astelev.around_planet.lifesupport;

import io.github.astelev.around_planet.PlanetConfig;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

/** Checks only configured blocks; never scans chunks or forces loading. */
public final class VacuumBlocks {
  private static final ResourceLocation DECORATIVE_FLAME =
      ResourceLocation.fromNamespaceAndPath("create", "lit_blaze_burner");
  private static List<? extends String> config;
  private static final Map<BlockEntity, BlockState> SUSPENDED = new WeakHashMap<>();
  private static final Set<Block> BLOCKS = Collections.newSetFromMap(new IdentityHashMap<>());
  private static final List<TagKey<Block>> TAGS = new ArrayList<>();

  public static boolean requiresOxygen(BlockState state) {
    if (!PlanetConfig.SPEC.isLoaded() || !PlanetConfig.VACUUM.get()) return false;
    var current = PlanetConfig.OXYGEN_BLOCKS.get();
    if (current != config) {
      BLOCKS.clear();
      TAGS.clear();
      for (var id : current) {
        if (id.startsWith("#"))
          TAGS.add(TagKey.create(Registries.BLOCK, ResourceLocation.parse(id.substring(1))));
        else {
          var key = ResourceLocation.parse(id);
          if (BuiltInRegistries.BLOCK.containsKey(key))
            BLOCKS.add(BuiltInRegistries.BLOCK.get(key));
        }
      }
      config = current;
    }
    if (BLOCKS.contains(state.getBlock())) return true;
    for (var tag : TAGS) if (state.is(tag)) return true;
    return false;
  }

  public static boolean blocked(ServerLevel level, BlockPos pos, BlockState state) {
    return requiresOxygen(state) && VacuumEnvironment.vacuum(level, pos, true);
  }

  public static boolean pollingFlame(BlockState state) {
    return state.getBlock() instanceof SoulFireBlock
        || BuiltInRegistries.BLOCK
            .getKey(state.getBlock())
            .toString()
            .equals("create:lit_blaze_burner");
  }

  public static void extinguish(ServerLevel level, BlockPos pos, BlockState state) {
    if (state.getBlock() instanceof BaseFireBlock) {
      level.removeBlock(pos, false);
      return;
    }
    if (net.neoforged.fml.ModList.get().isLoaded("create")
        && io.github.astelev.around_planet.compat.VacuumCreateMachines.extinguishFlame(
            level, pos, state)) return;
    var off = state;
    if (off.hasProperty(BlockStateProperties.LIT))
      off = off.setValue(BlockStateProperties.LIT, false);
    for (Property<?> property : state.getProperties())
      if (property.getName().equals("blaze") || property.getName().equals("heat_level"))
        off = clearHeat(off, property);
    if (off != state) level.setBlock(pos, off, 3);
  }

  private static <T extends Comparable<T>> BlockState clearHeat(
      BlockState state, Property<T> property) {
    for (T value : property.getPossibleValues())
      if (property.getName(value).equals("none")) return state.setValue(property, value);
    return state;
  }

  public static boolean pause(BlockEntity entity) {
    if (!(entity.getLevel() instanceof ServerLevel level) || entity.isRemoved()) return false;
    var state = entity.getBlockState();
    if (!blocked(level, entity.getBlockPos(), state)) {
      var old = SUSPENDED.remove(entity);
      var restored = state;
      for (Property<?> property : state.getProperties())
        if (isHeat(property)) restored = restoreHeat(entity, restored, property);
      if (restored != state) level.setBlock(entity.getBlockPos(), restored, 3);
      if ((old != null || restored != state) && net.neoforged.fml.ModList.get().isLoaded("create"))
        io.github.astelev.around_planet.compat.VacuumCreateMachines.resume(entity);
      return false;
    }
    if (!SUSPENDED.containsKey(entity)) {
      SUSPENDED.put(entity, state);
      if (net.neoforged.fml.ModList.get().isLoaded("create"))
        io.github.astelev.around_planet.compat.VacuumCreateMachines.stop(entity);
    }
    for (Property<?> property : state.getProperties())
      if (isHeat(property)) rememberHeat(entity, state, property);
    extinguish(level, entity.getBlockPos(), state);
    return true;
  }

  private static boolean isHeat(Property<?> property) {
    return property.getName().equals("blaze") || property.getName().equals("heat_level");
  }

  private static <T extends Comparable<T>> void rememberHeat(
      BlockEntity entity, BlockState state, Property<T> property) {
    if (clearHeat(state, property) == state) return;
    String key = "around_planet:vacuum_heat_" + property.getName();
    var data = entity.getPersistentData();
    if (!data.contains(key)) {
      data.putString(key, property.getName(state.getValue(property)));
      entity.setChanged();
    }
  }

  private static <T extends Comparable<T>> BlockState restoreHeat(
      BlockEntity entity, BlockState state, Property<T> property) {
    String key = "around_planet:vacuum_heat_" + property.getName();
    var data = entity.getPersistentData();
    if (!data.contains(key)) return state;
    var value = property.getValue(data.getString(key));
    data.remove(key);
    entity.setChanged();
    return property.getName(state.getValue(property)).equals("none") && value.isPresent()
        ? state.setValue(property, value.get())
        : state;
  }

  private VacuumBlocks() {}
}
