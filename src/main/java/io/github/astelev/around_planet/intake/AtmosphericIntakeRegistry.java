package io.github.astelev.around_planet.intake;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.*;
public final class AtmosphericIntakeRegistry {
 private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("around_planet");private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("around_planet");private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,"around_planet");
 public static final DeferredBlock<AtmosphericIntakeBlock> BLOCK=BLOCKS.register("atmospheric_intake",()->new AtmosphericIntakeBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));
 public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<AtmosphericIntakeBlockEntity>> TYPE=TYPES.register("atmospheric_intake",()->BlockEntityType.Builder.of(AtmosphericIntakeBlockEntity::new,BLOCK.get()).build(null));
 public static void register(net.neoforged.bus.api.IEventBus bus){BLOCKS.register(bus);ITEMS.registerSimpleBlockItem(BLOCK);ITEMS.register(bus);TYPES.register(bus);bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,TYPE.get(),(be,side)->be.output));bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.FUNCTIONAL_BLOCKS))e.accept(BLOCK);});}
 private AtmosphericIntakeRegistry(){}
}
