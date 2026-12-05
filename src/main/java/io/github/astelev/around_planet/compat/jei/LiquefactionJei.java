package io.github.astelev.around_planet.compat.jei;

import io.github.astelev.around_planet.fuel.*;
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
public final class LiquefactionJei implements IModPlugin {
 public static final mezz.jei.api.recipe.RecipeType<RecipeHolder<LiquefactionRecipe>> TYPE=mezz.jei.api.recipe.RecipeType.createRecipeHolderType(ResourceLocation.parse("around_planet:liquefaction"));
 public ResourceLocation getPluginUid(){return ResourceLocation.parse("around_planet:liquefaction");}
 public void registerCategories(IRecipeCategoryRegistration r){r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper().createDrawableItemStack(new ItemStack(LiquefactionRegistry.BLOCK.get()))));}
 public void registerRecipes(IRecipeRegistration r){var l=Minecraft.getInstance().level;if(l!=null)r.addRecipes(TYPE,l.getRecipeManager().getAllRecipesFor(LiquefactionRegistry.RECIPE.get()).stream().filter(h->h.value().enabled()).toList());}
 public void registerRecipeCatalysts(IRecipeCatalystRegistration r){r.addRecipeCatalyst(new ItemStack(LiquefactionRegistry.BLOCK.get()),TYPE);}
 private record Category(IDrawable icon) implements IRecipeCategory<RecipeHolder<LiquefactionRecipe>> {
   public mezz.jei.api.recipe.RecipeType<RecipeHolder<LiquefactionRecipe>> getRecipeType(){return TYPE;}
   public Component getTitle(){return Component.translatable("block.around_planet.liquefier");}
   public IDrawable getIcon(){return icon;}public int getWidth(){return 162;}public int getHeight(){return 65;}
   public ResourceLocation getRegistryName(RecipeHolder<LiquefactionRecipe> r){return r.id();}
   public void setRecipe(IRecipeLayoutBuilder b,RecipeHolder<LiquefactionRecipe> h,IFocusGroup f){var r=h.value();b.addInputSlot(24,5).addIngredients(mezz.jei.api.neoforge.NeoForgeTypes.FLUID_STACK,java.util.Arrays.asList(r.input().getFluids())).setFluidRenderer(r.input().amount(),false,16,32);b.addOutputSlot(119,5).addIngredient(mezz.jei.api.neoforge.NeoForgeTypes.FLUID_STACK,r.output()).setFluidRenderer(r.output().getAmount(),false,16,32);}
   public void draw(RecipeHolder<LiquefactionRecipe> h,IRecipeSlotsView slots,GuiGraphics g,double x,double y){var r=h.value();g.drawString(Minecraft.getInstance().font,"→",76,14,0xff555555,false);g.drawString(Minecraft.getInstance().font,Component.translatable("around_planet.manufacturing.jei_cost",r.ticks()/20d,r.energy(),(long)r.ticks()*r.energy()),2,45,0xff555555,false);}
 }
}
