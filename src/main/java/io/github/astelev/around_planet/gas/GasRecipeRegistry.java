package io.github.astelev.around_planet.gas;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Recipes remain registered without Create, so datapack IDs are stable in optional installs. */
public final class GasRecipeRegistry {
 private static final DeferredRegister<RecipeType<?>> TYPES=DeferredRegister.create(Registries.RECIPE_TYPE,"around_planet");
 private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS=DeferredRegister.create(Registries.RECIPE_SERIALIZER,"around_planet");
 public static final java.util.function.Supplier<RecipeType<GasProcessingRecipe>> TYPE=TYPES.register("gas_processing",()->new RecipeType<>(){public String toString(){return "around_planet:gas_processing";}});
 public static final java.util.function.Supplier<RecipeSerializer<GasProcessingRecipe>> SERIALIZER=SERIALIZERS.register("gas_processing",()->new RecipeSerializer<>(){
   public com.mojang.serialization.MapCodec<GasProcessingRecipe> codec(){return GasProcessingRecipe.CODEC;}
   public net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,GasProcessingRecipe> streamCodec(){return net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(GasProcessingRecipe.CODEC.codec());}
 });
 public static void register(net.neoforged.bus.api.IEventBus bus){TYPES.register(bus);SERIALIZERS.register(bus);}
 private GasRecipeRegistry(){}
}
