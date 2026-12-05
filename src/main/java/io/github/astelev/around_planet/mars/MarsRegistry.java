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
 public static void register(net.neoforged.bus.api.IEventBus bus){BLOCKS.register(bus);ITEMS.registerSimpleBlockItem(STONE);ITEMS.registerSimpleBlockItem(DRY_ICE);ITEMS.register(bus);GENERATORS.register("mars",()->MarsChunkGenerator.CODEC);BIOMES.register("mars",()->MarsBiomeSource.CODEC);GENERATORS.register(bus);BIOMES.register(bus);bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS)){e.accept(STONE);e.accept(DRY_ICE);}});}
 private MarsRegistry(){}
}
