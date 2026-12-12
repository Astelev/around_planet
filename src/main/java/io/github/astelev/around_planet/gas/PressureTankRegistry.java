package io.github.astelev.around_planet.gas;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.*;

/** This integration is bootstrapped only when Create is installed. */
public final class PressureTankRegistry {
 private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("around_planet");
 private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("around_planet");
 private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,"around_planet");
 private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,"around_planet");
 public static final DeferredBlock<PressureTankBlock> BLOCK=BLOCKS.registerBlock("pressure_tank",PressureTankBlock::new,net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(3.5f).noOcclusion().requiresCorrectToolForDrops());
 public static final java.util.function.Supplier<BlockItem> ITEM=ITEMS.registerSimpleBlockItem(BLOCK);
 public static final java.util.function.Supplier<BlockEntityType<PressureTankBlockEntity>> TYPE=TYPES.register("pressure_tank",()->BlockEntityType.Builder.of(PressureTankBlockEntity::new,BLOCK.get()).build(null));
 public static final java.util.function.Supplier<net.minecraft.world.inventory.MenuType<PressureTankMenu>> MENU=MENUS.register("pressure_tank",()->net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(PressureTankMenu::client));
 public static final DeferredBlock<TankGaugeBlock> BAROMETER=BLOCKS.registerBlock("barometer",p->new TankGaugeBlock(p,GaugeKind.BAROMETER),net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(1.5f).noOcclusion());
 public static final DeferredBlock<TankGaugeBlock> THERMOMETER=BLOCKS.registerBlock("thermometer",p->new TankGaugeBlock(p,GaugeKind.THERMOMETER),net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(1.5f).noOcclusion());
 public static final DeferredBlock<TankGaugeBlock> DOSIMETER=BLOCKS.registerBlock("dosimeter",p->new TankGaugeBlock(p,GaugeKind.DOSIMETER),net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(1.5f).noOcclusion());
 public static final java.util.function.Supplier<BlockItem> DOSIMETER_ITEM=ITEMS.registerSimpleBlockItem(DOSIMETER);
 public static final java.util.function.Supplier<BlockItem> BAROMETER_ITEM=ITEMS.registerSimpleBlockItem(BAROMETER);
 public static final java.util.function.Supplier<BlockItem> THERMOMETER_ITEM=ITEMS.registerSimpleBlockItem(THERMOMETER);
 public static final java.util.function.Supplier<BlockEntityType<TankGaugeBlockEntity>> GAUGE_TYPE=TYPES.register("tank_gauge",()->BlockEntityType.Builder.of(TankGaugeBlockEntity::new,BAROMETER.get(),THERMOMETER.get(),DOSIMETER.get()).build(null));
 public static final java.util.function.Supplier<net.minecraft.world.inventory.MenuType<TankGaugeMenu>> GAUGE_MENU=MENUS.register("tank_gauge",()->net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(TankGaugeMenu::client));
 public static void register(net.neoforged.bus.api.IEventBus bus){BLOCKS.register(bus);ITEMS.register(bus);TYPES.register(bus);MENUS.register(bus);
   bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,TYPE.get(),(be,side)->be.fluids));
   bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(CreativeModeTabs.REDSTONE_BLOCKS)){e.accept(ITEM.get());e.accept(BAROMETER_ITEM.get());e.accept(THERMOMETER_ITEM.get());e.accept(DOSIMETER_ITEM.get());}});
   bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e)->e.enqueueWork(()->com.simibubi.create.api.stress.BlockStressValues.IMPACTS.register(BLOCK.get(),()->16.0)));
 }
 private PressureTankRegistry(){}
}
