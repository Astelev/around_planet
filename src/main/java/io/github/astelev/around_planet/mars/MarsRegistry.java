package io.github.astelev.around_planet.mars;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.*;
public final class MarsRegistry {
 private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("around_planet");
 private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("around_planet");
 private static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.chunk.ChunkGenerator>> GENERATORS=DeferredRegister.create(Registries.CHUNK_GENERATOR,"around_planet");
 private static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.biome.BiomeSource>> BIOMES=DeferredRegister.create(Registries.BIOME_SOURCE,"around_planet");
 public static final DeferredBlock<Block> STONE=BLOCKS.register("martian_stone",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(net.minecraft.world.level.material.MapColor.TERRACOTTA_ORANGE)));
 public static final DeferredBlock<Block> DRY_ICE=BLOCKS.register("dry_ice",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.PACKED_ICE).strength(.5f).mapColor(net.minecraft.world.level.material.MapColor.QUARTZ)));
 public static final DeferredBlock<Block> ANCIENT_ORGANIC_ORE=BLOCKS.register("ancient_organic_ore",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.ANCIENT_DEBRIS).strength(6f,6f).mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)));
 public static final DeferredBlock<Block> DESH_BLOCK=BLOCKS.register("desh_block",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)));
 public static final DeferredItem<net.minecraft.world.item.Item> ANCIENT_ORGANIC_MINERAL=ITEMS.registerSimpleItem("ancient_organic_mineral");
 public static final DeferredItem<net.minecraft.world.item.Item> DESH_INGOT=ITEMS.registerSimpleItem("desh_ingot",new net.minecraft.world.item.Item.Properties().fireResistant());
 public static final java.util.Map<String,DeferredBlock<Block>> ORES=new java.util.LinkedHashMap<>();
 static {
  ore("iron",Blocks.IRON_ORE,0,0);ore("copper",Blocks.COPPER_ORE,0,0);ore("gold",Blocks.GOLD_ORE,0,0);ore("lapis",Blocks.LAPIS_ORE,2,5);ore("emerald",Blocks.EMERALD_ORE,3,7);
  ORES.put("redstone",BLOCKS.register("martian_redstone_ore",()->new RedStoneOreBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.REDSTONE_ORE).mapColor(net.minecraft.world.level.material.MapColor.TERRACOTTA_ORANGE))));
 }
 private static void ore(String name,Block original,int minXp,int maxXp){ORES.put(name,BLOCKS.register("martian_"+name+"_ore",()->new DropExperienceBlock(net.minecraft.util.valueproviders.UniformInt.of(minXp,maxXp),BlockBehaviour.Properties.ofFullCopy(original).mapColor(net.minecraft.world.level.material.MapColor.TERRACOTTA_ORANGE))));}
 public static void register(net.neoforged.bus.api.IEventBus bus){BLOCKS.register(bus);ITEMS.registerSimpleBlockItem(STONE);ORES.values().forEach(ITEMS::registerSimpleBlockItem);ITEMS.registerSimpleBlockItem(DRY_ICE);ITEMS.registerSimpleBlockItem(ANCIENT_ORGANIC_ORE);ITEMS.registerSimpleBlockItem(DESH_BLOCK,new net.minecraft.world.item.Item.Properties().fireResistant());ITEMS.register(bus);GENERATORS.register("mars",()->MarsChunkGenerator.CODEC);BIOMES.register("mars",()->MarsBiomeSource.CODEC);GENERATORS.register(bus);BIOMES.register(bus);bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS)){e.accept(STONE);e.accept(DRY_ICE);e.accept(ANCIENT_ORGANIC_ORE);ORES.values().forEach(e::accept);}if(e.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.INGREDIENTS)){e.accept(ANCIENT_ORGANIC_MINERAL);e.accept(DESH_INGOT);}if(e.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.BUILDING_BLOCKS))e.accept(DESH_BLOCK);});}
 private MarsRegistry(){}
}
