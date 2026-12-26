package io.github.astelev.around_planet.fuel;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.astelev.around_planet.PlanetConfig;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/** Native data-driven fluid recipe: accepts exact fluids or conventional c: gas tags. */
public record LiquefactionRecipe(SizedFluidIngredient input,FluidStack output,int ticks,int energy,boolean builtin) implements Recipe<SingleRecipeInput>{
 public static final MapCodec<LiquefactionRecipe> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
   SizedFluidIngredient.FLAT_CODEC.fieldOf("ingredient").forGetter(LiquefactionRecipe::input),
   FluidStack.CODEC.fieldOf("result").forGetter(LiquefactionRecipe::output),
   Codec.intRange(1,72000).optionalFieldOf("processingTime",20).forGetter(LiquefactionRecipe::ticks),
   Codec.intRange(1,200000).optionalFieldOf("energy_per_tick",80).forGetter(LiquefactionRecipe::energy),
   Codec.BOOL.optionalFieldOf("builtin",false).forGetter(LiquefactionRecipe::builtin)).apply(i,LiquefactionRecipe::new));
 public LiquefactionRecipe{output=output.copy();if(output.isEmpty()||output.getAmount()>16000||input.amount()>16000)throw new IllegalArgumentException("Liquefaction batch must fit 16000 mB tanks");}
 public boolean enabled(){return !builtin||PlanetConfig.BUILTIN_LIQUEFACTION.get();}
 public boolean matches(SingleRecipeInput input,Level level){return false;}
 public ItemStack assemble(SingleRecipeInput input,HolderLookup.Provider r){return ItemStack.EMPTY;}
 public ItemStack getResultItem(HolderLookup.Provider r){return ItemStack.EMPTY;}
 public boolean canCraftInDimensions(int w,int h){return false;}
 public boolean isSpecial(){return true;}
 public RecipeSerializer<?> getSerializer(){return LiquefactionRegistry.SERIALIZER.get();}
 public RecipeType<?> getType(){return LiquefactionRegistry.RECIPE.get();}
}
