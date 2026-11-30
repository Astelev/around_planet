package io.github.astelev.around_planet.fuel;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.*;

public final class LiquefactionRegistry {
 private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("around_planet");
 private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("around_planet");
 private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,"around_planet");
 private static final DeferredRegister<RecipeType<?>> RECIPES=DeferredRegister.create(Registries.RECIPE_TYPE,"around_planet");
 private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS=DeferredRegister.create(Registries.RECIPE_SERIALIZER,"around_planet");
 private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,"around_planet");
 public static final java.util.function.Supplier<net.minecraft.world.inventory.MenuType<LiquefierMenu>> MENU=MENUS.register("liquefier",()->net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(LiquefierMenu::client));
 public static final DeferredBlock<LiquefierBlock> BLOCK=BLOCKS.registerBlock("liquefier",LiquefierBlock::new,net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(3.5f).requiresCorrectToolForDrops());
 public static final java.util.function.Supplier<BlockItem> ITEM=ITEMS.registerSimpleBlockItem(BLOCK);
 public static final java.util.function.Supplier<BlockEntityType<LiquefierBlockEntity>> TYPE=TYPES.register("liquefier",()->BlockEntityType.Builder.of(LiquefierBlockEntity::new,BLOCK.get()).build(null));
 public static final java.util.function.Supplier<RecipeType<LiquefactionRecipe>> RECIPE=RECIPES.register("liquefaction",()->new RecipeType<>(){public String toString(){return "around_planet:liquefaction";}});
 public static final java.util.function.Supplier<RecipeSerializer<LiquefactionRecipe>> SERIALIZER=SERIALIZERS.register("liquefaction",()->new RecipeSerializer<>(){
   public com.mojang.serialization.MapCodec<LiquefactionRecipe> codec(){return LiquefactionRecipe.CODEC;}
   public net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,LiquefactionRecipe> streamCodec(){return net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(LiquefactionRecipe.CODEC.codec());}
 });
 public static void register(net.neoforged.bus.api.IEventBus bus){BLOCKS.register(bus);ITEMS.register(bus);TYPES.register(bus);RECIPES.register(bus);SERIALIZERS.register(bus);MENUS.register(bus);
   bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->{
     e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,TYPE.get(),(be,side)->be.energy);
     e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,TYPE.get(),(be,side)->be.fluids);
   });
   bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(CreativeModeTabs.REDSTONE_BLOCKS))e.accept(ITEM.get());});
 }
 private LiquefactionRegistry(){}
}
