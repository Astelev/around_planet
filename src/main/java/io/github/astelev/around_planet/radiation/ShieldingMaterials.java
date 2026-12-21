package io.github.astelev.around_planet.radiation;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class ShieldingMaterials {
  public static final List<String> DEFAULTS =
      List.of(
          "minecraft:iron_block=0.6",
          "minecraft:gold_block=1.4",
          "minecraft:netherite_block=1.5",
          "minecraft:copper_block=0.6",
          "minecraft:glass=0.03",
          "minecraft:tinted_glass=0.03",
          "minecraft:stone=0.3",
          "#c:storage_blocks/netherite=1.5",
          "#c:storage_blocks/lead=1.2",
          "#c:storage_blocks/gold=1.4",
          "#c:storage_blocks/iron=0.6",
          "#c:storage_blocks/copper=0.6",
          "#c:glass_blocks=0.03",
          "#minecraft:base_stone_overworld=0.3",
          "#minecraft:base_stone_nether=0.3",
          "#minecraft:planks=0.08",
          "#minecraft:leaves=0.015",
          "around_planet:martian_stone=0.3");

  private record Entry(ResourceLocation id, TagKey<Block> tag, double value) {}

  private static List<? extends String> configuration;
  private static List<Entry> entries = List.of();

  public static boolean valid(Object value) {
    if (!(value instanceof String text)) return false;
    int n = text.lastIndexOf('=');
    if (n < 1) return false;
    try {
      var id = text.substring(0, n).trim();
      double d = Double.parseDouble(text.substring(n + 1));
      return ResourceLocation.tryParse(id.startsWith("#") ? id.substring(1) : id) != null
          && Double.isFinite(d)
          && d >= 0
          && d <= 100;
    } catch (RuntimeException e) {
      return false;
    }
  }

  public static double optical(ServerLevel level, BlockPos p, BlockState state) {
    var config = RadiationConfig.SHIELD_MATERIALS.get();
    if (config != configuration) {
      configuration = config;
      var next = new ArrayList<Entry>();
      for (var text : config) {
        int split = text.lastIndexOf('=');
        var key = text.substring(0, split).trim();
        var id = ResourceLocation.parse(key.startsWith("#") ? key.substring(1) : key);
        next.add(
            new Entry(
                id,
                key.startsWith("#") ? TagKey.create(Registries.BLOCK, id) : null,
                Double.parseDouble(text.substring(split + 1))));
      }
      entries = List.copyOf(next);
    }
    double optical = 0;
    if (!state
        .getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
        .isEmpty()) {
      optical = RadiationConfig.SHIELD_DEFAULT.get();
      var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
      for (var e : entries)
        if (e.tag() == null ? id.equals(e.id()) : state.is(e.tag())) {
          optical = e.value();
          break;
        }
      if (!state.isCollisionShapeFullBlock(
          net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) optical *= .25;
    }
    var f = state.getFluidState();
    if (!f.isEmpty())
      optical +=
          RadiationConfig.SHIELD_LIQUID.get()
              * Math.clamp(f.getFluidType().getDensity() / 1000d, 0, 10)
              * f.getAmount()
              / 8d;
    return optical;
  }

  private ShieldingMaterials() {}
}
