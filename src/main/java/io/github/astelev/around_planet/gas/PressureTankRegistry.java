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
 public static void register(net.neoforged.bus.api.IEventBus bus){BLOCKS.register(bus);ITEMS.register(bus);TYPES.register(bus);MENUS.register(bus);
   bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,TYPE.get(),(be,side)->be.fluids));
   bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(CreativeModeTabs.REDSTONE_BLOCKS))e.accept(ITEM.get());});
   bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e)->e.enqueueWork(()->com.simibubi.create.api.stress.BlockStressValues.IMPACTS.register(BLOCK.get(),()->16.0)));
 }
 private PressureTankRegistry(){}
}
