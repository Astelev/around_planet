package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.gas.*;
import io.github.astelev.around_planet.fuel.CryogenicFluids;
import io.github.astelev.around_planet.PlanetConfig;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import java.util.*;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class PressureTankGameTests {
 static List<BlockPos> build(ServerLevel l,BlockPos p,int width,int height){var positions=new ArrayList<BlockPos>();for(int y=0;y<height;y++)for(int x=0;x<width;x++)for(int z=0;z<width;z++){var at=p.offset(x,y,z);l.removeBlock(at,false);l.setBlockAndUpdate(at,PressureTankRegistry.BLOCK.get().defaultBlockState());positions.add(at);}settle(l,positions);return positions;}
 static void settle(ServerLevel l,List<BlockPos> positions){for(int i=0;i<4;i++)for(var p:positions)if(l.getBlockEntity(p) instanceof PressureTankBlockEntity be)be.tick();}
 static PressureTankBlockEntity root(ServerLevel l,BlockPos p){return ((PressureTankBlockEntity)l.getBlockEntity(p)).getControllerBE();}
 private static long total(ServerLevel l,List<BlockPos> positions){return positions.stream().map(l::getBlockEntity).filter(PressureTankBlockEntity.class::isInstance).map(PressureTankBlockEntity.class::cast).filter(PressureTankBlockEntity::isController).mapToLong(be->be.tank.getFluidAmount()).sum();}
 static void clean(ServerLevel l,List<BlockPos> positions){for(var p:positions)l.removeBlock(p,false);}
 @GameTest(template="empty",templateNamespace="around_planet",batch="shipMiningCodec",timeoutTicks=100)
 public static void miningWatchProtocolRetainsRawMetadataAndRejectsUnboundedRetries(GameTestHelper h){
   var req=new io.github.astelev.around_planet.network.ShipMiningWatchPayload.Request(77,UUID.randomUUID(),new BlockPos(20481033,129,20597770),12345,1);
   var sample=new io.github.astelev.around_planet.network.ShipMiningWatchPayload.Sample(UUID.randomUUID(),true,12345,0,Long.MIN_VALUE,4096,true);
   var reply=new io.github.astelev.around_planet.network.ShipMiningWatchPayload.Reply(78,UUID.randomUUID(),new BlockPos(-20481033,-64,20597770),111,1,sample,"START_DESTROY_BLOCK",65537,"DESTROYED",40);
   var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
   try{
     io.github.astelev.around_planet.network.ShipMiningWatchPayload.Request.CODEC.encode(buffer,req);
     h.assertTrue(req.equals(io.github.astelev.around_planet.network.ShipMiningWatchPayload.Request.CODEC.decode(buffer))&&buffer.readableBytes()==0,"Mining request lost plot coordinates/retry identity");
     io.github.astelev.around_planet.network.ShipMiningWatchPayload.Reply.CODEC.encode(buffer,reply);
     h.assertTrue(reply.equals(io.github.astelev.around_planet.network.ShipMiningWatchPayload.Reply.CODEC.decode(buffer))&&buffer.readableBytes()==0,"Mining reply lost raw fingerprint/stale empty metadata");
     boolean rejected=false;try{new io.github.astelev.around_planet.network.ShipMiningWatchPayload.Request(1,UUID.randomUUID(),BlockPos.ZERO,0,2);}catch(IllegalArgumentException expected){rejected=true;}h.assertTrue(rejected,"Unlimited retries accepted");
     rejected=false;try{new io.github.astelev.around_planet.network.ShipMiningWatchPayload.Sample(UUID.randomUUID(),true,0,0,0,4097,false);}catch(IllegalArgumentException expected){rejected=true;}h.assertTrue(rejected,"Impossible section size accepted");h.succeed();
   }finally{buffer.release();}
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="pressureStaleCallback",timeoutTicks=100)
 public static void removedTankCallbacksCannotResurrectSourceOrOverwriteReplacement(GameTestHelper h){
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));var positions=build(l,p,1,1);var old=root(l,p);
   try{l.setBlockAndUpdate(p,Blocks.STONE.defaultBlockState());old.notifyMultiUpdated();old.tick();
     h.assertTrue(l.getBlockState(p).is(Blocks.STONE),"Removed tank callback overwrote replacement");
     l.removeBlock(p,false);old.notifyMultiUpdated();old.tick();h.assertTrue(l.getBlockState(p).isAir(),"Removed tank callback recreated source");h.succeed();
   }finally{clean(l,positions);}
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="pressureTopology",timeoutTicks=200)
 public static void nativeCreateConnectivitySharesCapacityAndPreservesFluidAcrossSplitMerge(GameTestHelper h){
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));var positions=build(l,p,3,2);
   try{var c=root(l,p);h.assertTrue(c.getWidth()==3&&c.getHeight()==2&&c.tank.getCapacity()==144000,"Wrong native 3x3x2 geometry/capacity: "+c.getWidth()+"x"+c.getHeight()+" cap="+c.tank.getCapacity());
     var cap=l.getCapability(Capabilities.FluidHandler.BLOCK,p.offset(2,1,2),Direction.EAST);h.assertTrue(cap.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),72000),FluidAction.EXECUTE)==72000,"Non-controller fill rejected");
     h.assertTrue(total(l,positions)==72000&&cap.drain(1000,FluidAction.SIMULATE).getAmount()==1000&&total(l,positions)==72000,"Simulation or sharing duplicated fluid");
     for(int i=0;i<3;i++){com.simibubi.create.api.connectivity.ConnectivityHandler.splitMulti(c);h.assertTrue(total(l,positions)==72000,"Split lost contents: "+total(l,positions));settle(l,positions);c=root(l,p);h.assertTrue(c.getWidth()==3&&c.getHeight()==2&&total(l,positions)==72000,"Reform lost contents");}
     l.removeBlock(p.offset(2,1,2),false);settle(l,positions);h.assertTrue(total(l,positions)>=64000&&total(l,positions)<=72000,"Breaking a tank deleted more than one cell or duplicated fluid");h.succeed();
   }finally{clean(l,positions);}
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="pressureMix",timeoutTicks=100)
 public static void regroupingConservesAmountThermalEnergyAndPistonVolume(GameTestHelper h){
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));var cells=new ArrayList<BlockPos>();
   try{
     for(int x=0;x<2;x++)for(int z=0;z<2;z++){var at=p.offset(x,0,z);l.setBlockAndUpdate(at,PressureTankRegistry.BLOCK.get().defaultBlockState());cells.add(at);}
     var a=(PressureTankBlockEntity)l.getBlockEntity(p);var b=(PressureTankBlockEntity)l.getBlockEntity(p.east());a.tank.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),1000),FluidAction.EXECUTE);a.kelvin=400;a.fraction=.5;b.tank.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),3000),FluidAction.EXECUTE);b.kelvin=200;b.fraction=.5;
     a.rebuildConnectivity();var c=root(l,p);h.assertTrue(c.getWidth()==2&&c.tank.getFluidAmount()==4000,"Mixed tanks failed to merge");h.assertTrue(Math.abs(c.kelvin-250)<1e-6,"Merge lost thermal energy: "+c.kelvin);h.assertTrue(Math.abs(c.volume()-24)<1e-6,"Merge lost physical volume: "+c.volume());h.succeed();
   }finally{clean(l,cells);}
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="pressurePiston",timeoutTicks=100)
 public static void rotationIsothermalAdiabatAndColdOverrideRespectGasLaw(GameTestHelper h){
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));var positions=build(l,p,1,1);var c=root(l,p);
   try{c.fluids.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),4000),FluidAction.EXECUTE);c.refreshEnvironment();c.setSpeed(60);for(int i=0;i<200;i++)c.advancePiston();h.assertTrue(c.fraction<1&&Math.abs(c.kelvin-296.15)<1e-8&&c.tank.getFluidAmount()==4000,"Isotherm changed: T="+c.kelvin+" n="+c.tank.getFluidAmount()+" fraction="+c.fraction+" rpm="+c.driveSpeed);
     c.setSpeed(-60);for(int i=0;i<200;i++)c.advancePiston();h.assertTrue(Math.abs(c.fraction-1)<1e-6,"Reverse RPM did not expand");
     for(var d:Direction.Plane.HORIZONTAL){l.setBlockAndUpdate(p.relative(d),Blocks.WHITE_WOOL.defaultBlockState());positions.add(p.relative(d));}c.refreshEnvironment();h.assertTrue(c.adiabatic,"Wool did not isolate side walls");
     double pv=c.pressure()*Math.pow(c.volume(),1.4);c.setSpeed(60);for(int i=0;i<200;i++)c.advancePiston();h.assertTrue(c.kelvin>296.15&&Math.abs(c.pressure()*Math.pow(c.volume(),1.4)-pv)<1e-6,"Adiabat failed PV^gamma");
     c.setSpeed(-60);for(int i=0;i<200;i++)c.advancePiston();h.assertTrue(Math.abs(c.kelvin-296.15)<1e-6,"Adiabatic cycle did not restore temperature");
     l.setBlockAndUpdate(p.below(),Blocks.BLUE_ICE.defaultBlockState());positions.add(p.below());c.refreshEnvironment();h.assertTrue(!c.adiabatic,"Cold thermostat failed to override wool");c.advancePiston();h.assertTrue(Math.abs(c.kelvin-213.15)<1e-6,"Blue ice target not -60 C");
     c.setSpeed(0);double f=c.fraction;c.advancePiston();h.assertTrue(c.fraction==f,"Stopped drive moved piston");h.succeed();
   }finally{clean(l,positions);}
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="pressureHeaters",timeoutTicks=100)
 public static void nineSuperheatedBurnersAndThirdPartyHeaterApiReach1500C(GameTestHelper h){
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));var positions=build(l,p,3,1);var c=root(l,p);
   var gold=Blocks.GOLD_BLOCK;var heating=new java.util.concurrent.atomic.AtomicBoolean(true);
   try{var hot=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:blaze_burner")).defaultBlockState().setValue(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.SEETHING);
     for(int x=0;x<3;x++)for(int z=0;z<3;z++){l.setBlockAndUpdate(p.offset(x,-1,z),hot);positions.add(p.offset(x,-1,z));}c.refreshEnvironment();c.advancePiston();h.assertTrue(Math.abs(c.kelvin-1773.15)<1e-6,"Nine superheated burners did not reach 1500 C: "+c.kelvin);
     com.simibubi.create.api.boiler.BoilerHeater.REGISTRY.registerProvider(block->block==gold&&heating.get()?(world,pos,state)->2:null);com.simibubi.create.api.boiler.BoilerHeater.REGISTRY.invalidate();for(int x=0;x<3;x++)for(int z=0;z<3;z++)l.setBlockAndUpdate(p.offset(x,-1,z),gold.defaultBlockState());c.refreshEnvironment();c.advancePiston();h.assertTrue(Math.abs(c.kelvin-1773.15)<1e-6,"Foreign Create heater registry ignored");
     for(int x=0;x<3;x++)for(int z=0;z<3;z++)l.setBlockAndUpdate(p.offset(x,-1,z),Blocks.ICE.defaultBlockState());c.refreshEnvironment();c.advancePiston();h.assertTrue(Math.abs(c.kelvin-263.15)<1e-6,"Ice target not -10 C");h.succeed();
   }finally{heating.set(false);com.simibubi.create.api.boiler.BoilerHeater.REGISTRY.invalidate();clean(l,positions);}
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="pressureRecipes",timeoutTicks=200)
 public static void coldCompressionLiquefiesHydrogenAndVacuumBoilsWaterWithoutOscillation(GameTestHelper h){
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));var positions=build(l,p,1,1);var c=root(l,p);boolean old=PlanetConfig.GAS_RECIPES.get();
   try{PlanetConfig.GAS_RECIPES.set(true);l.setBlockAndUpdate(p.below(),Blocks.ICE.defaultBlockState());positions.add(p.below());c.fluids.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),8000),FluidAction.EXECUTE);
     c.fraction=.01;for(int i=0;i<25;i++)c.tick();
     h.assertTrue(c.tank.getFluid().is(CryogenicFluids.HYDROGEN_GAS.get()),"Ice alone liquefied hydrogen");
     for(var side:Direction.Plane.HORIZONTAL){l.setBlockAndUpdate(p.relative(side),Blocks.WHITE_WOOL.defaultBlockState());positions.add(p.relative(side));}
     l.removeBlock(p.below(),false);c.refreshEnvironment();h.assertTrue(c.adiabatic,"Insulated expansion did not become adiabatic");
     c.setSpeed(-64);while(c.fraction<.04)c.advancePiston();c.setSpeed(0);
     h.assertTrue(c.kelvin<153.15&&c.pressure()>12,"Ice/precompression/adiabatic cycle cannot reach recipe: T="+c.kelvin+" p="+c.pressure());
     for(int i=0;i<25;i++)c.tick();
     h.assertTrue(c.tank.getFluid().is(CryogenicFluids.HYDROGEN.get())&&c.tank.getFluidAmount()==1000,"Adiabatic cooling did not liquefy hydrogen: "+c.tank.getFluid()+" T="+c.kelvin+" p="+c.pressure());clean(l,positions);
     positions=build(l,p,2,2);c=root(l,p);c.fluids.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000),FluidAction.EXECUTE);for(int i=0;i<25;i++)c.tick();
     h.assertTrue(c.tank.getFluid().is(CryogenicFluids.STEAM.get())&&c.tank.getFluidAmount()==8000,"Low pressure failed to evaporate water");for(int i=0;i<60;i++)c.tick();h.assertTrue(c.tank.getFluid().is(CryogenicFluids.STEAM.get()),"Boiling/condensation oscillated at ambient conditions");
     c.fraction=.125;for(int i=0;i<25;i++)c.tick();h.assertTrue(c.tank.getFluid().is(net.minecraft.world.level.material.Fluids.WATER)&&c.tank.getFluidAmount()==1000,"Steam failed to condense on compression");h.succeed();
   }finally{PlanetConfig.GAS_RECIPES.set(old);clean(l,positions);}
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="pressureSave",timeoutTicks=100)
 public static void stateAndRecipeProgressSurviveReloadWithoutThermalReset(GameTestHelper h){
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));var positions=build(l,p,1,1);var c=root(l,p);
   try{for(var side:Direction.Plane.HORIZONTAL){l.setBlockAndUpdate(p.relative(side),Blocks.WHITE_WOOL.defaultBlockState());positions.add(p.relative(side));}c.fluids.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),8000),FluidAction.EXECUTE);c.kelvin=150;c.fraction=.04;for(int i=0;i<10;i++)c.tick();h.assertTrue(c.progress==10,"Recipe fixture did not start");var n=c.saveWithFullMetadata(l.registryAccess());
     l.removeBlock(p,false);l.setBlockAndUpdate(p,PressureTankRegistry.BLOCK.get().defaultBlockState());c=(PressureTankBlockEntity)l.getBlockEntity(p);c.loadWithComponents(n,l.registryAccess());h.assertTrue(c.progress==10&&c.fraction==.04&&Math.abs(c.kelvin-150)<1e-6,"Saved state changed: progress="+c.progress+" fraction="+c.fraction+" T="+c.kelvin);for(int i=0;i<10;i++)c.tick();h.assertTrue(c.tank.getFluid().is(CryogenicFluids.HYDROGEN.get())&&c.tank.getFluidAmount()==1000,"Reload lost compatible recipe progress");h.succeed();
   }finally{clean(l,positions);}
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="pressureRupture",timeoutTicks=100)
 public static void excessPressureRemovesEntireVesselAndExplodesOnce(GameTestHelper h){
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));var positions=build(l,p,2,1);var c=root(l,p);
   try{c.tank.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),32000),FluidAction.EXECUTE);c.fraction=.005;h.assertTrue(c.pressure()>PlanetConfig.GAS_MAX_PRESSURE.get(),"Rupture fixture not pressurized");c.tick();for(var at:positions)h.assertTrue(!(l.getBlockEntity(at) instanceof PressureTankBlockEntity),"Rupture left a live tank fragment");h.succeed();}finally{clean(l,positions);}
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="pressureCustom",timeoutTicks=100)
 public static void customRecipeWorksWithBuiltinsOffAndNeverLosesBlockedOrFractionalOutput(GameTestHelper h){
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));var positions=build(l,p,1,1);var c=root(l,p);boolean old=PlanetConfig.GAS_RECIPES.get();var originals=new ArrayList<>(l.getRecipeManager().getRecipes());
   try{PlanetConfig.GAS_RECIPES.set(false);
     var input=net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient.of(CryogenicFluids.HYDROGEN_GAS.get(),1000).ingredient();
     var large=new GasProcessingRecipe(input,0,100,-272.15,1500,new FluidStack(CryogenicFluids.HYDROGEN.get(),2000),2,false);
     l.getRecipeManager().replaceRecipes(List.of(new net.minecraft.world.item.crafting.RecipeHolder<>(ResourceLocation.parse("around_planet:test_gas"),large)));
     c.tank.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),8000),FluidAction.EXECUTE);for(int i=0;i<30;i++)c.tick();h.assertTrue(c.tank.getFluidAmount()==8000&&c.tank.getFluid().is(CryogenicFluids.HYDROGEN_GAS.get())&&c.status==2,"Oversized output consumed gas");
     var small=new GasProcessingRecipe(input,0,100,-272.15,1500,new FluidStack(CryogenicFluids.HYDROGEN.get(),125),2,false);l.getRecipeManager().replaceRecipes(List.of(new net.minecraft.world.item.crafting.RecipeHolder<>(ResourceLocation.parse("around_planet:test_gas"),small)));
     c.tank.setFluid(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),1));for(int i=0;i<5;i++)c.tick();h.assertTrue(c.tank.getFluidAmount()==1&&c.tank.getFluid().is(CryogenicFluids.HYDROGEN_GAS.get()),"Fractional conversion discarded matter");
     c.tank.setFluid(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),8));c.tick();c.tick();h.assertTrue(c.tank.getFluidAmount()==1&&c.tank.getFluid().is(CryogenicFluids.HYDROGEN.get()),"Custom replacement failed with builtins disabled");
     var buf=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),l.registryAccess());try{var codec=GasRecipeRegistry.SERIALIZER.get().streamCodec();codec.encode(buf,small);var copy=codec.decode(buf);h.assertTrue(copy.ticks()==2&&copy.accepts(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),1000),1,23)&&copy.output().getAmount()==125&&buf.readableBytes()==0,"Gas recipe failed registry/network serialization");}finally{buf.release();}
     h.succeed();
   }finally{PlanetConfig.GAS_RECIPES.set(old);l.getRecipeManager().replaceRecipes(originals);clean(l,positions);}
 }
}
