package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.fuel.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class LiquefactionGameTests {
 @GameTest(template="empty",templateNamespace="around_planet",batch="liquefaction",timeoutTicks=100)
 public static void recipeProcessingReloadBackpressureAndControls(GameTestHelper h){
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(1,3,1));l.setBlockAndUpdate(p,LiquefactionRegistry.BLOCK.get().defaultBlockState());
   var be=(LiquefierBlockEntity)l.getBlockEntity(p);boolean old=PlanetConfig.LIQUEFIER_ENABLED.get(),built=PlanetConfig.BUILTIN_LIQUEFACTION.get();
   try{PlanetConfig.LIQUEFIER_ENABLED.set(true);PlanetConfig.BUILTIN_LIQUEFACTION.set(true);
     h.assertTrue(l.getRecipeManager().getAllRecipesFor(LiquefactionRegistry.RECIPE.get()).size()==2,"Missing JSON recipes");
     h.assertTrue(be.fluids.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000),FluidAction.EXECUTE)==0,"Liquefier accepted water");
     h.assertTrue(be.fluids.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),800),FluidAction.EXECUTE)==800,"Tagged hydrogen rejected");be.energy.receiveEnergy(10000,false);
     for(int i=0;i<10;i++)be.process();h.assertTrue(be.input.getFluidAmount()==800&&be.output.isEmpty()&&be.progress==10&&be.energy.getEnergyStored()==9200,"Partial work lost mass/FE");
     var saved=be.saveWithFullMetadata(l.registryAccess());l.removeBlock(p,false);l.setBlockAndUpdate(p,LiquefactionRegistry.BLOCK.get().defaultBlockState());be=(LiquefierBlockEntity)l.getBlockEntity(p);be.loadWithComponents(saved,l.registryAccess());for(int i=0;i<10;i++)be.process();
     h.assertTrue(be.input.isEmpty()&&be.output.getFluid().is(CryogenicFluids.HYDROGEN.get())&&be.output.getFluidAmount()==100&&be.energy.getEnergyStored()==8400,"Saved processing changed yield/energy");
     be.input.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),800),FluidAction.EXECUTE);be.output.setFluid(new FluidStack(CryogenicFluids.HYDROGEN.get(),15950));be.process();h.assertTrue(be.progress==0&&be.input.getFluidAmount()==800&&be.energy.getEnergyStored()==8400,"Full output wasted input/FE");
     be.output.setFluid(FluidStack.EMPTY);PlanetConfig.LIQUEFIER_ENABLED.set(false);be.process();h.assertTrue(be.energy.getEnergyStored()==8400&&be.progress==0,"Disabled machine ran");PlanetConfig.LIQUEFIER_ENABLED.set(true);
     PlanetConfig.BUILTIN_LIQUEFACTION.set(false);be.process();h.assertTrue(be.input.getFluidAmount()==800&&be.energy.getEnergyStored()==8400,"Disabled builtin recipe ran");
     PlanetConfig.BUILTIN_LIQUEFACTION.set(true);l.setBlockAndUpdate(p.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());be.process();h.assertTrue(be.progress==0,"Redstone pause failed");l.removeBlock(p.east(),false);
     var recipe=l.getRecipeManager().getAllRecipesFor(LiquefactionRegistry.RECIPE.get()).getFirst().value();var custom=new LiquefactionRecipe(recipe.input(),recipe.output(),5,3,false);PlanetConfig.BUILTIN_LIQUEFACTION.set(false);h.assertTrue(custom.enabled(),"Custom recipe disabled with builtins");
     var buf=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),l.registryAccess());try{var codec=LiquefactionRegistry.SERIALIZER.get().streamCodec();codec.encode(buf,custom);var copy=codec.decode(buf);h.assertTrue(copy.ticks()==5&&copy.energy()==3&&!copy.builtin()&&FluidStack.matches(copy.output(),custom.output())&&buf.readableBytes()==0,"Recipe network roundtrip failed");}finally{buf.release();}
     // A pack can replace the defaults entirely with a different input/output and FE cost.
     var originals=new java.util.ArrayList<>(l.getRecipeManager().getRecipes());
     try{
       var replacement=new LiquefactionRecipe(net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient.of(net.minecraft.world.level.material.Fluids.WATER,50),new FluidStack(CryogenicFluids.HYDROGEN.get(),7),2,3,false);
       l.getRecipeManager().replaceRecipes(java.util.List.of(new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceLocation.parse("around_planet:test_custom_liquefaction"),replacement)));
       be.input.setFluid(FluidStack.EMPTY);be.output.setFluid(FluidStack.EMPTY);
       h.assertTrue(be.fluids.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,50),FluidAction.EXECUTE)==50,"Replacement recipe input was not accepted");be.process();be.process();
       h.assertTrue(be.input.isEmpty()&&be.output.getFluidAmount()==7&&be.energy.getEnergyStored()==8394,"Replacement recipe did not run with builtins disabled");
     }finally{l.getRecipeManager().replaceRecipes(originals);}
     h.succeed();
   }finally{PlanetConfig.LIQUEFIER_ENABLED.set(old);PlanetConfig.BUILTIN_LIQUEFACTION.set(built);l.removeBlock(p,false);}
 }
}
