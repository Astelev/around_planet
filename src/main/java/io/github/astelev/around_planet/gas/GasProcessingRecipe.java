package io.github.astelev.around_planet.gas;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;

/** Whole-vessel conversion; temperature in °C, absolute pressure in atmospheres. */
public record GasProcessingRecipe(FluidIngredient input,double minPressure,double maxPressure,double minTemperature,double maxTemperature,FluidStack output,int ticks,boolean builtin) implements Recipe<SingleRecipeInput>{
 public static final MapCodec<GasProcessingRecipe> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
   FluidIngredient.CODEC_NON_EMPTY.fieldOf("ingredient").forGetter(GasProcessingRecipe::input),
   Codec.doubleRange(0,1e9).fieldOf("min_pressure").forGetter(GasProcessingRecipe::minPressure),
   Codec.doubleRange(0,1e9).fieldOf("max_pressure").forGetter(GasProcessingRecipe::maxPressure),
   Codec.doubleRange(-272.15,1e6).fieldOf("min_temperature").forGetter(GasProcessingRecipe::minTemperature),
   Codec.doubleRange(-272.15,1e6).fieldOf("max_temperature").forGetter(GasProcessingRecipe::maxTemperature),
   FluidStack.CODEC.fieldOf("result_per_bucket").forGetter(GasProcessingRecipe::output),
   Codec.intRange(1,72000).optionalFieldOf("processingTime",20).forGetter(GasProcessingRecipe::ticks),
   Codec.BOOL.optionalFieldOf("builtin",false).forGetter(GasProcessingRecipe::builtin)).apply(i,GasProcessingRecipe::new));
 public GasProcessingRecipe{output=output.copy();if(output.isEmpty()||output.getAmount()>1000000||minPressure>maxPressure||minTemperature>maxTemperature)throw new IllegalArgumentException("Invalid gas processing recipe");}
 public boolean accepts(FluidStack fluid,double p,double c){return (!builtin||io.github.astelev.around_planet.PlanetConfig.GAS_RECIPES.get())&&input.test(fluid)&&p>=minPressure&&p<=maxPressure&&c>=minTemperature&&c<=maxTemperature;}
 public boolean matches(SingleRecipeInput in,Level l){return false;}
 public ItemStack assemble(SingleRecipeInput in,HolderLookup.Provider r){return ItemStack.EMPTY;}
 public ItemStack getResultItem(HolderLookup.Provider r){return ItemStack.EMPTY;}
 public boolean canCraftInDimensions(int w,int h){return false;}
 public boolean isSpecial(){return true;}
 public RecipeSerializer<?> getSerializer(){return GasRecipeRegistry.SERIALIZER.get();}
 public RecipeType<?> getType(){return GasRecipeRegistry.TYPE.get();}
}
