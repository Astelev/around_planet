package io.github.astelev.around_planet.solar;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SolarPanelRegistry {
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("around_planet");
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("around_planet");
    private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,"around_planet");
    public static final net.neoforged.neoforge.registries.DeferredBlock<SolarPanelBlock> BLOCK=BLOCKS.register("solar_panel",
            ()->new SolarPanelBlock(BlockBehaviour.Properties.of().strength(2).noOcclusion()));
    public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.BlockItem> ITEM=
            ITEMS.registerSimpleBlockItem(BLOCK);
    public static final java.util.function.Supplier<BlockEntityType<SolarPanelEntity>> TYPE=TYPES.register("solar_panel",
            ()->BlockEntityType.Builder.of(SolarPanelEntity::new,BLOCK.get()).build(null));

    public static void register(IEventBus bus){
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener((RegisterCapabilitiesEvent event)->event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,TYPE.get(),(panel,side)->panel.port));
        bus.addListener((BuildCreativeModeTabContentsEvent event)->{
            if(event.getTabKey().equals(CreativeModeTabs.REDSTONE_BLOCKS))event.accept(ITEM);
        });
    }

    private SolarPanelRegistry(){}
}
