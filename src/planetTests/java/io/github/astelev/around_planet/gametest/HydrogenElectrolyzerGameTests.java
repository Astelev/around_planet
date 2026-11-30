package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.fuel.*;
import com.maxenonyme.createsubmarine.submarine.block.entity.ElectrolyzerBlockEntity;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class HydrogenElectrolyzerGameTests {
 @GameTest(template="empty",templateNamespace="around_planet",batch="hydrogenChain",timeoutTicks=100)
 public static void nativeWaterToBothCryogenicFuelsUsingPipeCapabilities(GameTestHelper h){
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(1,3,1));var hp=p.east(2);var op=p.south(2);
   var oxygen=BuiltInRegistries.FLUID.get(ResourceLocation.parse("create_submarine:oxygen"));
   l.removeBlock(p.above(),false);l.setBlockAndUpdate(p,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create_submarine:electrolyzer")).defaultBlockState());
   l.setBlockAndUpdate(hp,LiquefactionRegistry.BLOCK.get().defaultBlockState());l.setBlockAndUpdate(op,LiquefactionRegistry.BLOCK.get().defaultBlockState());
   boolean gas=PlanetConfig.ELECTROLYZER_HYDROGEN.get(),machine=PlanetConfig.LIQUEFIER_ENABLED.get(),builtin=PlanetConfig.BUILTIN_LIQUEFACTION.get();int yield=PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.get();
   try{PlanetConfig.ELECTROLYZER_HYDROGEN.set(true);PlanetConfig.LIQUEFIER_ENABLED.set(true);PlanetConfig.BUILTIN_LIQUEFACTION.set(true);PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.set(8);
     var cell=(ElectrolyzerBlockEntity)l.getBlockEntity(p);cell.waterTank.fill(new FluidStack(Fluids.WATER,100),FluidAction.EXECUTE);cell.toggleEnabled();for(int i=0;i<10;i++){cell.energyStorage.receiveEnergy(1000,false);cell.tick();}
     var source=l.getCapability(Capabilities.FluidHandler.BLOCK,p,Direction.UP);var hydrogen=l.getCapability(Capabilities.FluidHandler.BLOCK,hp,Direction.NORTH);var oxidizer=l.getCapability(Capabilities.FluidHandler.BLOCK,op,Direction.NORTH);
     h.assertTrue(hydrogen.fill(source.drain(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),1600),FluidAction.EXECUTE),FluidAction.EXECUTE)==1600,"Hydrogen pipeline rejected native gas");
     h.assertTrue(oxidizer.fill(source.drain(new FluidStack(oxygen,800),FluidAction.EXECUTE),FluidAction.EXECUTE)==800,"Deep Seas oxygen did not match c:oxygen");
     var a=(LiquefierBlockEntity)l.getBlockEntity(hp);var b=(LiquefierBlockEntity)l.getBlockEntity(op);a.process();b.process();h.assertTrue(a.output.isEmpty()&&b.output.isEmpty()&&a.input.getFluidAmount()==1600&&b.input.getFluidAmount()==800,"Liquefaction ran without FE");
     a.energy.receiveEnergy(10000,false);b.energy.receiveEnergy(10000,false);for(int i=0;i<40;i++){a.process();b.process();}
     h.assertTrue(a.input.isEmpty()&&b.input.isEmpty()&&a.output.getFluidAmount()==200&&b.output.getFluidAmount()==100,"Complete water/fuel yield mismatch");
     h.assertTrue(hydrogen.drain(200,FluidAction.EXECUTE).is(CryogenicFluids.HYDROGEN.get())&&oxidizer.drain(100,FluidAction.EXECUTE).is(CryogenicFluids.OXYGEN.get()),"Condensate is not extractable engine fuel");
     h.succeed();
   }finally{PlanetConfig.ELECTROLYZER_HYDROGEN.set(gas);PlanetConfig.LIQUEFIER_ENABLED.set(machine);PlanetConfig.BUILTIN_LIQUEFACTION.set(builtin);PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.set(yield);l.removeBlock(p,false);l.removeBlock(hp,false);l.removeBlock(op,false);}
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="hydrogenProduction",timeoutTicks=100)
 public static void pairedNativeProductionBackpressureExtractionPersistenceAndDisable(GameTestHelper h){
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(1,3,1));l.removeBlock(p.above(),false);
   var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create_submarine:electrolyzer"));l.setBlockAndUpdate(p,block.defaultBlockState());
   var be=(ElectrolyzerBlockEntity)l.getBlockEntity(p);var gas=((HydrogenOutput)be).around_planet$hydrogen();
   boolean old=PlanetConfig.ELECTROLYZER_HYDROGEN.get();int yield=PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.get();
   try{PlanetConfig.ELECTROLYZER_HYDROGEN.set(true);PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.set(8);
     be.waterTank.fill(new FluidStack(Fluids.WATER,100),FluidAction.EXECUTE);be.energyStorage.receiveEnergy(1000,false);be.toggleEnabled();be.tick();
     h.assertTrue(be.waterTank.getFluidAmount()==90&&be.oxygenTank.getFluidAmount()==80&&gas.getFluidAmount()==160&&be.energyStorage.getEnergyStored()==750,"Unpaired native electrolysis");
     var cap=l.getCapability(Capabilities.FluidHandler.BLOCK,p,Direction.UP);h.assertTrue(cap!=null&&cap.getTanks()==3,"Hydrogen is not exposed to pipes");
     var request=new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),100);h.assertTrue(cap.drain(request,FluidAction.SIMULATE).getAmount()==100&&gas.getFluidAmount()==160,"Simulated drain mutated gas");
     cap.drain(request,FluidAction.EXECUTE);h.assertTrue(gas.getFluidAmount()==60,"Pipe could not extract hydrogen");
     h.assertTrue(cap.fill(request,FluidAction.EXECUTE)==0,"Hydrogen output accepted input");
     gas.setFluid(request.copyWithAmount(7990));be.tick();h.assertTrue(be.waterTank.getFluidAmount()==90&&be.oxygenTank.getFluidAmount()==80&&be.energyStorage.getEnergyStored()==750,"Full hydrogen wasted water/FE or oxygen");
     var saved=be.saveWithFullMetadata(l.registryAccess());l.removeBlock(p,false);l.setBlockAndUpdate(p,block.defaultBlockState());be=(ElectrolyzerBlockEntity)l.getBlockEntity(p);be.loadWithComponents(saved,l.registryAccess());gas=((HydrogenOutput)be).around_planet$hydrogen();
     h.assertTrue(gas.getFluidAmount()==7990,"Hydrogen did not persist");
     PlanetConfig.ELECTROLYZER_HYDROGEN.set(false);be.tick();h.assertTrue(be.waterTank.getFluidAmount()==80&&be.oxygenTank.getFluidAmount()==160&&gas.getFluidAmount()==7990,"Disabled integration changed native electrolysis/stored gas");
     cap=l.getCapability(Capabilities.FluidHandler.BLOCK,p,Direction.DOWN);h.assertTrue(cap.drain(request,FluidAction.EXECUTE).getAmount()==100,"Disabled gas became inaccessible");
     h.assertTrue(!CryogenicFluids.HYDROGEN_GAS_TYPE.get().canBePlacedInLevel(l,p,new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),1000)),"Gas can be poured as a liquid");
     h.succeed();
   }finally{PlanetConfig.ELECTROLYZER_HYDROGEN.set(old);PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.set(yield);l.removeBlock(p,false);}
 }
}
