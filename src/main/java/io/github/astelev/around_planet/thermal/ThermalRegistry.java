package io.github.astelev.around_planet.thermal;
import net.neoforged.neoforge.registries.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
public final class ThermalRegistry {
 private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("around_planet");private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("around_planet");private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE,"around_planet");
 public static final DeferredBlock<ThermalConductorBlock> CONDUCTOR=BLOCKS.register("heat_conductor",()->new ThermalConductorBlock(BlockBehaviour.Properties.of().strength(3).noOcclusion().randomTicks().requiresCorrectToolForDrops()));
 public static final DeferredBlock<PeltierBlock> PELTIER=BLOCKS.register("peltier_generator",()->new PeltierBlock(BlockBehaviour.Properties.of().strength(3).randomTicks().requiresCorrectToolForDrops()));
 public static final DeferredBlock<RadiatorBlock> RADIATOR=BLOCKS.register("radiator",()->new RadiatorBlock(BlockBehaviour.Properties.of().strength(3).noOcclusion().requiresCorrectToolForDrops()));
 public static final DeferredBlock<ThermalAccumulatorBlock> ACCUMULATOR=BLOCKS.register("thermal_accumulator",()->new ThermalAccumulatorBlock(BlockBehaviour.Properties.of().strength(4).noOcclusion().requiresCorrectToolForDrops()));
 public static final java.util.function.Supplier<BlockEntityType<ThermalAccumulatorBlockEntity>> ACCUMULATOR_TYPE=TYPES.register("thermal_accumulator",()->BlockEntityType.Builder.of(ThermalAccumulatorBlockEntity::new,ACCUMULATOR.get()).build(null));
 public static final java.util.function.Supplier<BlockEntityType<RadiatorBlockEntity>> RADIATOR_TYPE=TYPES.register("radiator",()->BlockEntityType.Builder.of(RadiatorBlockEntity::new,RADIATOR.get()).build(null));
 public static final java.util.function.Supplier<BlockEntityType<PeltierBlockEntity>> PELTIER_TYPE=TYPES.register("peltier_generator",()->BlockEntityType.Builder.of(PeltierBlockEntity::new,PELTIER.get()).build(null));
 public static void register(net.neoforged.bus.api.IEventBus bus){BLOCKS.register(bus);ITEMS.registerSimpleBlockItem(CONDUCTOR);ITEMS.registerSimpleBlockItem(PELTIER);ITEMS.registerSimpleBlockItem(RADIATOR);ITEMS.registerSimpleBlockItem(ACCUMULATOR);ITEMS.register(bus);TYPES.register(bus);bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->{e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,PELTIER_TYPE.get(),(be,side)->be.energy);e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,ACCUMULATOR_TYPE.get(),(be,side)->be.energy);});bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.REDSTONE_BLOCKS)){e.accept(CONDUCTOR);e.accept(PELTIER);e.accept(RADIATOR);e.accept(ACCUMULATOR);}});}
 private ThermalRegistry(){}
}
