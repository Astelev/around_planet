package io.github.astelev.around_planet.radio;
import net.neoforged.neoforge.registries.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
public final class RadioRegistry {
 private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("around_planet");private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("around_planet");private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,"around_planet");private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,"around_planet");
 public static final DeferredBlock<RadioRelayBlock> BLOCK=BLOCKS.registerBlock("radio_relay",RadioRelayBlock::new,net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(3).noOcclusion());
 public static final java.util.function.Supplier<BlockEntityType<RadioRelayBlockEntity>> TYPE=TYPES.register("radio_relay",()->BlockEntityType.Builder.of(RadioRelayBlockEntity::new,BLOCK.get()).build(null));
 public static final java.util.function.Supplier<MenuType<RadioMenu>> MENU=MENUS.register("radio_relay",()->net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(RadioMenu::new));
 public static void register(net.neoforged.bus.api.IEventBus bus){net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(RadioRuntime::tick);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(RadioRuntime::stop);BLOCKS.register(bus);ITEMS.registerSimpleBlockItem(BLOCK);ITEMS.register(bus);TYPES.register(bus);MENUS.register(bus);bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.REDSTONE_BLOCKS))e.accept(BLOCK);});}
 public static void open(net.minecraft.server.level.ServerPlayer p,RadioRelayBlockEntity be){p.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,pl)->new RadioMenu(id,inv,be),net.minecraft.network.chat.Component.translatable("block.around_planet.radio_relay")),b->b.writeBlockPos(be.getBlockPos()));}
}
