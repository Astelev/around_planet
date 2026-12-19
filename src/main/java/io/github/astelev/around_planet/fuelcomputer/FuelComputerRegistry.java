package io.github.astelev.around_planet.fuelcomputer;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.*;

public final class FuelComputerRegistry {
  public static final DeferredRegister.Blocks BLOCKS =
      DeferredRegister.createBlocks("around_planet");
  public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("around_planet");
  public static final DeferredBlock<FuelComputerBlock> BLOCK =
      BLOCKS.registerBlock(
          "fuel_computer",
          FuelComputerBlock::new,
          BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3).noOcclusion());
  public static final DeferredItem<FuelComputerItem> ITEM =
      ITEMS.register(
          "fuel_computer",
          () ->
              new FuelComputerItem(
                  BLOCK.get(), new net.minecraft.world.item.Item.Properties().stacksTo(1)));
  public static final DeferredRegister<BlockEntityType<?>> TYPES =
      DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "around_planet");
  public static final java.util.function.Supplier<BlockEntityType<FuelComputerBlockEntity>> TYPE =
      TYPES.register(
          "fuel_computer",
          () -> BlockEntityType.Builder.of(FuelComputerBlockEntity::new, BLOCK.get()).build(null));

  public static void register(net.neoforged.bus.api.IEventBus bus) {
    BLOCKS.register(bus);
    ITEMS.register(bus);
    TYPES.register(bus);
    bus.addListener(FuelComputerPayload::register);
    bus.addListener(
        (net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
          if (e.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.REDSTONE_BLOCKS))
            e.accept(ITEM.get());
        });
  }

  private FuelComputerRegistry() {}
}
