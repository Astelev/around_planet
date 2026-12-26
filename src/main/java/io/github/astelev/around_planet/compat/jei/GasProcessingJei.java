package io.github.astelev.around_planet.compat.jei;

import io.github.astelev.around_planet.gas.*;
import mezz.jei.api.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

@JeiPlugin
public final class GasProcessingJei implements IModPlugin{
 public static final mezz.jei.api.recipe.RecipeType<RecipeHolder<GasProcessingRecipe>> TYPE=mezz.jei.api.recipe.RecipeType.createRecipeHolderType(ResourceLocation.parse("around_planet:gas_processing"));
 private static boolean create(){return net.neoforged.fml.ModList.get().isLoaded("create");}
 public ResourceLocation getPluginUid(){return ResourceLocation.parse("around_planet:gas_processing");}
 public void registerCategories(IRecipeCategoryRegistration r){if(create())r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper().createDrawableItemStack(new ItemStack(PressureTankRegistry.BLOCK.get()))));}
 public void registerRecipes(IRecipeRegistration r){var l=Minecraft.getInstance().level;if(create()&&l!=null)r.addRecipes(TYPE,l.getRecipeManager().getAllRecipesFor(GasRecipeRegistry.TYPE.get()).stream().filter(h->!h.value().builtin()||io.github.astelev.around_planet.PlanetConfig.GAS_RECIPES.get()).toList());}
 public void registerRecipeCatalysts(IRecipeCatalystRegistration r){if(create())r.addRecipeCatalyst(new ItemStack(PressureTankRegistry.BLOCK.get()),TYPE);}
 private record Category(IDrawable icon)implements IRecipeCategory<RecipeHolder<GasProcessingRecipe>>{
   public mezz.jei.api.recipe.RecipeType<RecipeHolder<GasProcessingRecipe>> getRecipeType(){return TYPE;}
   public Component getTitle(){return Component.translatable("block.around_planet.pressure_tank");}
   public IDrawable getIcon(){return icon;}public int getWidth(){return 170;}public int getHeight(){return 88;}
   public ResourceLocation getRegistryName(RecipeHolder<GasProcessingRecipe> h){return h.id();}
   public void setRecipe(IRecipeLayoutBuilder b,RecipeHolder<GasProcessingRecipe> h,IFocusGroup f){var r=h.value();b.addInputSlot(22,4).addIngredients(mezz.jei.api.neoforge.NeoForgeTypes.FLUID_STACK,java.util.Arrays.stream(r.input().getStacks()).map(s->s.copyWithAmount(1000)).toList()).setFluidRenderer(1000,false,16,24);b.addOutputSlot(126,4).addIngredient(mezz.jei.api.neoforge.NeoForgeTypes.FLUID_STACK,r.output()).setFluidRenderer(r.output().getAmount(),false,16,24);}
   public void draw(RecipeHolder<GasProcessingRecipe> h,IRecipeSlotsView slots,GuiGraphics g,double mx,double my){var r=h.value();var font=Minecraft.getInstance().font;g.drawString(font,"→",80,12,0xff555555,false);g.drawString(font,String.format(java.util.Locale.ROOT,"p: %.3f…%.3f atm",r.minPressure(),r.maxPressure()),2,36,0xff555555,false);g.drawString(font,String.format(java.util.Locale.ROOT,"T: %.2f…%.2f °C",r.minTemperature(),r.maxTemperature()),2,50,0xff555555,false);g.drawString(font,Component.translatable("around_planet.gas.jei_time",r.ticks()/20d),2,66,0xff555555,false);}
 }
}
