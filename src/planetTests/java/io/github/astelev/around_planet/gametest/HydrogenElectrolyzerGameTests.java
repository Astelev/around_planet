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
 private static String fluidDiag(net.minecraft.server.level.ServerLevel l,BlockPos p){
   if(!(l.getBlockEntity(p) instanceof com.simibubi.create.foundation.blockEntity.SmartBlockEntity be))return "missing";
   var b=be.getBehaviour(com.simibubi.create.content.fluids.FluidTransportBehaviour.TYPE);
   if(b==null||b.interfaces==null)return "no transport";
   return b.phase+" "+b.interfaces.entrySet().stream().map(e->e.getKey()+":pressure="+e.getValue().hasPressure()+",flow="+e.getValue().hasFlow()+",network="+e.getValue().hasNetwork()+",fluid="+e.getValue().getProvidedFluid()).toList();
 }
 private static Direction hydrogenSide(ElectrolyzerBlockEntity cell){return cell.getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING).getCounterClockWise();}
 @GameTest(template="empty",templateNamespace="around_planet",batch="hydrogenPorts",timeoutTicks=100)
 public static void independentUntypedDrainsAreStableAndNeverCrossContaminate(GameTestHelper h){
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(1,3,1));
   l.setBlockAndUpdate(p,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create_submarine:electrolyzer")).defaultBlockState());
   try{
     var cell=(ElectrolyzerBlockEntity)l.getBlockEntity(p);var hydrogen=((HydrogenOutput)cell).around_planet$hydrogen();
     var oxygen=io.github.astelev.around_planet.compat.petrochem.BreathingGases.oxygen();
     cell.oxygenTank.fill(new FluidStack(oxygen,4000),FluidAction.EXECUTE);hydrogen.fill(new FluidStack(io.github.astelev.around_planet.compat.petrochem.BreathingGases.hydrogen(),8000),FluidAction.EXECUTE);
     var top=l.getCapability(Capabilities.FluidHandler.BLOCK,p,hydrogenSide(cell));var side=l.getCapability(Capabilities.FluidHandler.BLOCK,p,Direction.EAST);
     h.assertTrue(l.getCapability(Capabilities.FluidHandler.BLOCK,p,(Direction)null).getTanks()==3,"Aggregate inventory lost a tank");
     for(int i=0;i<10;i++)h.assertTrue(top.drain(100,FluidAction.SIMULATE).is(io.github.astelev.around_planet.compat.petrochem.BreathingGases.hydrogen())&&side.drain(100,FluidAction.SIMULATE).is(oxygen),"Simulation alternated fluid types");
     h.assertTrue(hydrogen.getFluidAmount()==8000&&cell.oxygenTank.getFluidAmount()==4000,"Simulation consumed gas");
     for(int i=0;i<10;i++){
       h.assertTrue(top.drain(160,FluidAction.EXECUTE).is(io.github.astelev.around_planet.compat.petrochem.BreathingGases.hydrogen()),"Hydrogen waited for oxygen");
       h.assertTrue(side.drain(80,FluidAction.EXECUTE).is(oxygen),"Oxygen waited for hydrogen");
     }
     h.assertTrue(hydrogen.getFluidAmount()==6400&&cell.oxygenTank.getFluidAmount()==3200,"Independent simultaneous output lost gas");
     side.drain(4000,FluidAction.EXECUTE);h.assertTrue(side.drain(100,FluidAction.EXECUTE).isEmpty()&&top.drain(100,FluidAction.SIMULATE).is(io.github.astelev.around_planet.compat.petrochem.BreathingGases.hydrogen()),"Empty oxygen line switched to hydrogen");
     h.assertTrue(top.fill(new FluidStack(Fluids.WATER,100),FluidAction.EXECUTE)==100&&side.fill(new FluidStack(Fluids.WATER,100),FluidAction.EXECUTE)==100,"Sided outputs stopped native water input");
     for(var facing:java.util.List.of(Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST)){
       l.setBlockAndUpdate(p,cell.getBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,facing));
       for(var dir:Direction.values()){
         var port=l.getCapability(Capabilities.FluidHandler.BLOCK,p,dir);
         if(dir==facing.getCounterClockWise())h.assertTrue(port.drain(1,FluidAction.SIMULATE).is(io.github.astelev.around_planet.compat.petrochem.BreathingGases.hydrogen()),"Rotated side did not offer hydrogen");
         else h.assertTrue(port.drain(1,FluidAction.SIMULATE).isEmpty(),"Non-hydrogen port exposed stored hydrogen after rotation");
       }
       h.assertTrue(top.drain(1,FluidAction.SIMULATE).isEmpty()==(facing!=Direction.NORTH),"Cached side capability kept stale routing");
     }
     h.succeed();
   }finally{l.removeBlock(p,false);}
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="hydrogenPumps",timeoutTicks=400)
 public static void twoActualCreatePumpsExtractBothGasesBeforeEitherTankEmpties(GameTestHelper h){
   boolean legacy=PlanetConfig.LIQUEFIER_ENABLED.get(),legacyRecipes=PlanetConfig.BUILTIN_LIQUEFACTION.get();PlanetConfig.LIQUEFIER_ENABLED.set(true);PlanetConfig.BUILTIN_LIQUEFACTION.set(true);
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(6,3,2));
   var hp=p.west(2);var op=p.east(2);var hs=p.west(4);var os=p.east(4);
   var pipes=java.util.List.of(p.west(),p.west(3),p.east(),p.east(3));
   var forced=new java.util.ArrayList<net.minecraft.world.level.ChunkPos>();
   for(int x=(p.getX()>>4)-1;x<=(p.getX()>>4)+1;x++)for(int z=(p.getZ()>>4)-1;z<=(p.getZ()>>4)+1;z++){
     forced.add(new net.minecraft.world.level.ChunkPos(x,z));l.getChunk(x,z);l.setChunkForced(x,z,true);
   }
   l.removeBlock(p,false);l.setBlockAndUpdate(p,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create_submarine:electrolyzer")).defaultBlockState());
   var cell=(ElectrolyzerBlockEntity)l.getBlockEntity(p);var oxygen=io.github.astelev.around_planet.compat.petrochem.BreathingGases.oxygen();
   cell.oxygenTank.fill(new FluidStack(oxygen,4000),FluidAction.EXECUTE);((HydrogenOutput)cell).around_planet$hydrogen().fill(new FluidStack(io.github.astelev.around_planet.compat.petrochem.BreathingGases.hydrogen(),8000),FluidAction.EXECUTE);
   l.setBlockAndUpdate(hs,LiquefactionRegistry.BLOCK.get().defaultBlockState());l.setBlockAndUpdate(os,LiquefactionRegistry.BLOCK.get().defaultBlockState());
   var pipe=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:fluid_pipe")).defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.EAST,true).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WEST,true);
   for(var pos:pipes)l.setBlockAndUpdate(pos,pipe);
   var pump=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:mechanical_pump")).defaultBlockState();
   l.setBlockAndUpdate(hp,pump.setValue(com.simibubi.create.content.fluids.pump.PumpBlock.FACING,Direction.WEST));
   l.setBlockAndUpdate(op,pump.setValue(com.simibubi.create.content.fluids.pump.PumpBlock.FACING,Direction.EAST));
   h.onEachTick(()->{
     for(var pos:pipes)if(l.getBlockEntity(pos) instanceof com.simibubi.create.foundation.blockEntity.SmartBlockEntity be)be.tick();
     for(var pos:java.util.List.of(hp,op)){
       if(!(l.getBlockEntity(pos) instanceof com.simibubi.create.content.fluids.pump.PumpBlockEntity be))continue;
       if(be.getSpeed()!=16){float old=be.getSpeed();be.setSpeed(16);be.onSpeedChanged(old);}
       be.tick();
     }
   });
   h.runAtTickTime(160,()->{
     try{
       var hydrogen=(LiquefierBlockEntity)l.getBlockEntity(hs);var oxidizer=(LiquefierBlockEntity)l.getBlockEntity(os);
       h.assertTrue(hydrogen.input.getFluidAmount()>0&&oxidizer.input.getFluidAmount()>0,"Actual Create pumps did not extract both outputs: H="+hydrogen.input.getFluidAmount()+" O="+oxidizer.input.getFluidAmount()+" pumpH="+l.getBlockState(hp)+" speed="+((com.simibubi.create.content.fluids.pump.PumpBlockEntity)l.getBlockEntity(hp)).getSpeed()+" pumpO="+l.getBlockState(op)+" speed="+((com.simibubi.create.content.fluids.pump.PumpBlockEntity)l.getBlockEntity(op)).getSpeed()+" Hdiag="+fluidDiag(l,hp)+" Odiag="+fluidDiag(l,op)+" source="+fluidDiag(l,p.west()));
       h.assertTrue(hydrogen.input.getFluid().is(io.github.astelev.around_planet.compat.petrochem.BreathingGases.hydrogen())&&oxidizer.input.getFluid().is(oxygen),"Pump lines mixed gases");
       h.assertTrue(cell.oxygenTank.getFluidAmount()>0&&((HydrogenOutput)cell).around_planet$hydrogen().getFluidAmount()>0,"Pump test waited until one source emptied");
       io.github.astelev.around_planet.AroundPlanet.LOGGER.info("HYDROGEN_PARALLEL_PUMPS_PASS hydrogen={} oxygen={}",hydrogen.input.getFluidAmount(),oxidizer.input.getFluidAmount());h.succeed();
     }finally{for(var pos:java.util.List.of(hp,op,hs,os,p))l.removeBlock(pos,false);for(var pos:pipes)l.removeBlock(pos,false);for(var chunk:forced)l.setChunkForced(chunk.x,chunk.z,false);PlanetConfig.LIQUEFIER_ENABLED.set(legacy);PlanetConfig.BUILTIN_LIQUEFACTION.set(legacyRecipes);}
   });
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="hydrogenChain",timeoutTicks=100)
 public static void nativeWaterToBothCryogenicFuelsUsingPipeCapabilities(GameTestHelper h){
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(1,3,1));var hp=p.east(2);var op=p.south(2);
   var oxygen=io.github.astelev.around_planet.compat.petrochem.BreathingGases.oxygen();
   l.removeBlock(p.above(),false);l.setBlockAndUpdate(p,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create_submarine:electrolyzer")).defaultBlockState());
   l.setBlockAndUpdate(hp,LiquefactionRegistry.BLOCK.get().defaultBlockState());l.setBlockAndUpdate(op,LiquefactionRegistry.BLOCK.get().defaultBlockState());
   boolean gas=PlanetConfig.ELECTROLYZER_HYDROGEN.get(),machine=PlanetConfig.LIQUEFIER_ENABLED.get(),builtin=PlanetConfig.BUILTIN_LIQUEFACTION.get();int yield=PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.get();
   try{PlanetConfig.ELECTROLYZER_HYDROGEN.set(true);PlanetConfig.LIQUEFIER_ENABLED.set(true);PlanetConfig.BUILTIN_LIQUEFACTION.set(true);PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.set(8);
     var cell=(ElectrolyzerBlockEntity)l.getBlockEntity(p);cell.waterTank.fill(new FluidStack(Fluids.WATER,100),FluidAction.EXECUTE);cell.toggleEnabled();for(int i=0;i<10;i++){cell.energyStorage.receiveEnergy(1000,false);cell.tick();}
     var source=l.getCapability(Capabilities.FluidHandler.BLOCK,p,hydrogenSide(cell));var hydrogen=l.getCapability(Capabilities.FluidHandler.BLOCK,hp,Direction.NORTH);var oxidizer=l.getCapability(Capabilities.FluidHandler.BLOCK,op,Direction.NORTH);
     h.assertTrue(hydrogen.fill(source.drain(new FluidStack(io.github.astelev.around_planet.compat.petrochem.BreathingGases.hydrogen(),1600),FluidAction.EXECUTE),FluidAction.EXECUTE)==1600,"Hydrogen pipeline rejected native gas");
     h.assertTrue(oxidizer.fill(l.getCapability(Capabilities.FluidHandler.BLOCK,p,Direction.DOWN).drain(new FluidStack(oxygen,800),FluidAction.EXECUTE),FluidAction.EXECUTE)==800,"Deep Seas oxygen did not match c:oxygen");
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
     var cap=l.getCapability(Capabilities.FluidHandler.BLOCK,p,hydrogenSide(be));h.assertTrue(cap!=null&&cap.getTanks()==2,"Hydrogen is not exposed to pipes");
     var request=new FluidStack(io.github.astelev.around_planet.compat.petrochem.BreathingGases.hydrogen(),100);h.assertTrue(cap.drain(request,FluidAction.SIMULATE).getAmount()==100&&gas.getFluidAmount()==160,"Simulated drain mutated gas");
     cap.drain(request,FluidAction.EXECUTE);h.assertTrue(gas.getFluidAmount()==60,"Pipe could not extract hydrogen");
     h.assertTrue(cap.fill(request,FluidAction.EXECUTE)==0,"Hydrogen output accepted input");
     gas.setFluid(request.copyWithAmount(7990));be.tick();h.assertTrue(be.waterTank.getFluidAmount()==90&&be.oxygenTank.getFluidAmount()==80&&be.energyStorage.getEnergyStored()==750,"Full hydrogen wasted water/FE or oxygen");
     var saved=be.saveWithFullMetadata(l.registryAccess());l.removeBlock(p,false);l.setBlockAndUpdate(p,block.defaultBlockState());be=(ElectrolyzerBlockEntity)l.getBlockEntity(p);be.loadWithComponents(saved,l.registryAccess());gas=((HydrogenOutput)be).around_planet$hydrogen();
     h.assertTrue(gas.getFluidAmount()==7990,"Hydrogen did not persist");
     PlanetConfig.ELECTROLYZER_HYDROGEN.set(false);be.tick();h.assertTrue(be.waterTank.getFluidAmount()==80&&be.oxygenTank.getFluidAmount()==160&&gas.getFluidAmount()==7990,"Disabled integration changed native electrolysis/stored gas");
     cap=l.getCapability(Capabilities.FluidHandler.BLOCK,p,hydrogenSide(be));h.assertTrue(cap.drain(request,FluidAction.EXECUTE).getAmount()==100,"Disabled gas became inaccessible");
     h.assertTrue(!CryogenicFluids.HYDROGEN_GAS_TYPE.get().canBePlacedInLevel(l,p,new FluidStack(io.github.astelev.around_planet.compat.petrochem.BreathingGases.hydrogen(),1000)),"Gas can be poured as a liquid");
     h.succeed();
   }finally{PlanetConfig.ELECTROLYZER_HYDROGEN.set(old);PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.set(yield);l.removeBlock(p,false);}
 }
}
