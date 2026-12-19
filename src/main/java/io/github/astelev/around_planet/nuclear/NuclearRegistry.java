package io.github.astelev.around_planet.nuclear;
import net.neoforged.neoforge.registries.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
public final class NuclearRegistry {
 private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("around_planet");private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("around_planet");private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE,"around_planet");
 public static final DeferredBlock<Block> ORE=ore("uranium_ore",Blocks.STONE),DEEPSLATE_ORE=ore("deepslate_uranium_ore",Blocks.DEEPSLATE),LUNAR_ORE=ore("lunar_uranium_ore",Blocks.STONE),MARTIAN_ORE=ore("martian_uranium_ore",Blocks.STONE);
 private static DeferredBlock<Block> ore(String id,Block original){return BLOCKS.register(id,()->new DropExperienceBlock(net.minecraft.util.valueproviders.UniformInt.of(1,3),BlockBehaviour.Properties.ofFullCopy(original).strength(4).requiresCorrectToolForDrops()));}
 public static final DeferredBlock<FuelRodBlock> ROD=BLOCKS.register("nuclear_fuel_rod",()->new FuelRodBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.NETHERITE_BLOCK).strength(6)));
 public static final DeferredItem<net.minecraft.world.item.Item> RAW=ITEMS.registerSimpleItem("raw_uranium"),ENRICHED=ITEMS.register("enriched_uranium",()->new EnrichedUraniumItem(new net.minecraft.world.item.Item.Properties()));
 public static final java.util.function.Supplier<BlockEntityType<FuelRodBlockEntity>> ROD_TYPE=TYPES.register("nuclear_fuel_rod",()->BlockEntityType.Builder.of(FuelRodBlockEntity::new,ROD.get()).build(null));
 public static void register(net.neoforged.bus.api.IEventBus bus){BLOCKS.register(bus);for(var ore:java.util.List.of(ORE,DEEPSLATE_ORE,LUNAR_ORE,MARTIAN_ORE))ITEMS.registerSimpleBlockItem(ore);ITEMS.register("nuclear_fuel_rod",()->new FuelRodItem(ROD.get(),new net.minecraft.world.item.Item.Properties().stacksTo(1).fireResistant()));ITEMS.register(bus);TYPES.register(bus);bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.REDSTONE_BLOCKS))e.accept(ROD);if(io.github.astelev.around_planet.compat.CreateNuclearIntegration.replacesUranium())return;if(e.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS))for(var ore:java.util.List.of(ORE,DEEPSLATE_ORE,LUNAR_ORE,MARTIAN_ORE))e.accept(ore);if(e.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.INGREDIENTS)){e.accept(RAW);e.accept(ENRICHED);}});}
 public static java.util.List<net.minecraft.world.item.ItemStack> legacyStacks(){return java.util.List.of(new net.minecraft.world.item.ItemStack(ORE.get()),new net.minecraft.world.item.ItemStack(DEEPSLATE_ORE.get()),new net.minecraft.world.item.ItemStack(LUNAR_ORE.get()),new net.minecraft.world.item.ItemStack(MARTIAN_ORE.get()),new net.minecraft.world.item.ItemStack(RAW.get()),new net.minecraft.world.item.ItemStack(ENRICHED.get()));}
 private NuclearRegistry(){}
}
