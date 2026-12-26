package io.github.astelev.around_planet.chlorella;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.*;

public final class ChlorellaRegistry {
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("around_planet");
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("around_planet");
    private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,"around_planet");
    public static final DeferredBlock<ChlorellaBlock> BLOCK=BLOCKS.register("chlorella",()->new ChlorellaBlock(BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.PLANT).noCollission().noOcclusion().instabreak().sound(SoundType.WET_GRASS).replaceable().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).noLootTable()));
    public static final DeferredItem<ChlorellaBucketItem> BUCKET=ITEMS.register("chlorella_bucket",()->new ChlorellaBucketItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Feature<?>,ChlorellaPatchFeature> PATCH=FEATURES.register("chlorella_patch",ChlorellaPatchFeature::new);
    public static void register(net.neoforged.bus.api.IEventBus bus){BLOCKS.register(bus);ITEMS.register(bus);FEATURES.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(CreativeModeTabs.NATURAL_BLOCKS))e.accept(BUCKET);});
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e)->e.enqueueWork(()->DispenserBlock.registerBehavior(BUCKET.get(),DispenserBlock.DISPENSER_REGISTRY.get(Items.WATER_BUCKET))));
    }
    private ChlorellaRegistry(){}
}
