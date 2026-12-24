package io.github.astelev.around_planet.turbopump;
import net.neoforged.neoforge.registries.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
public final class TurbopumpRegistry {
 private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("around_planet");
 private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("around_planet");
 private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,"around_planet");
 public static final DeferredBlock<TurbopumpBlock> BLOCK=BLOCKS.registerBlock("turbopump",TurbopumpBlock::new,net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(4).noOcclusion());
 public static final java.util.function.Supplier<BlockEntityType<TurbopumpBlockEntity>> TYPE=TYPES.register("turbopump",()->BlockEntityType.Builder.of(TurbopumpBlockEntity::new,BLOCK.get()).build(null));
 public static void register(net.neoforged.bus.api.IEventBus bus){BLOCKS.register(bus);ITEMS.registerSimpleBlockItem(BLOCK);ITEMS.register(bus);TYPES.register(bus);bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,TYPE.get(),(be,side)->be.port(side)));bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.REDSTONE_BLOCKS))e.accept(BLOCK);});}
 private TurbopumpRegistry(){}
}
