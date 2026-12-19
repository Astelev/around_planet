package io.github.astelev.around_planet.gametest;
import io.github.astelev.around_planet.compat.*;
import io.github.astelev.around_planet.thermal.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.*;
import net.nuclearteam.createnuclear.content.multiblock.controller.ReactorControllerBlockEntity;
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class CreateNuclearGameTests {
 @GameTest(template="empty",templateNamespace="around_planet",batch="cnHeat",timeoutTicks=120)
 public static void finiteReservoirDebitsShaftPowerAndNeverDuplicatesGeneration(GameTestHelper h){
  var state=new CreateNuclearThermalState();var cold=state.generate(256,256,1,1);h.assertTrue(cold.heat()==0&&cold.supplied()==cold.generated()&&Math.abs((state.value()-23)*state.capacity()-cold.supplied())<1e-8,"Cold core obtained free shaft/heat energy");double t=state.value();h.assertTrue(state.generate(256,256,1,1).supplied()==0&&state.value()==t,"Repeated call generated free heat");
  for(int n=2;n<1000;n++)state.generate(256,256,n,1);h.assertTrue(Math.abs(state.value()-2800)<1e-8&&state.generate(256,256,1000,1).heat()==256,"Warm idle reactor cannot reach native shaft power");
  state.set(state.value()-2);var load=state.generate(256,256,1001,1);h.assertTrue(load.supplied()==40&&load.generated()==80&&load.heat()==128&&state.value()==2800,"Heat extraction did not reduce shaft power by energy share");
  var tag=new net.minecraft.nbt.CompoundTag();state.save(tag);var copy=new CreateNuclearThermalState();copy.load(tag);h.assertTrue(copy.value()==state.value()&&copy.generate(256,256,1001,1).supplied()==0,"Reload duplicated energy / reset temperature");double before=copy.value();var idle=copy.generate(0,256,1002,1);h.assertTrue(copy.value()==before&&idle.generated()==0&&idle.heat()==0,"Stopped reactor created heat or shaft power");h.succeed();
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="cnPort",timeoutTicks=120)
 public static void actualControllerContactSuppliesEngineAndSavesHeat(GameTestHelper h) throws Exception {
  var l=h.getLevel();var p=h.absolutePos(new BlockPos(3,3,3));var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("createnuclear:reactor_controller"));l.setBlockAndUpdate(p,block.defaultBlockState());var controller=(ReactorControllerBlockEntity)l.getBlockEntity(p);h.assertTrue(controller instanceof CreateNuclearPort,"Native controller mixin missing");var state=((CreateNuclearPort)controller).aroundPlanet$thermalState();state.set(2000);ThermalRuntime.add(controller);var engine=ThermalGameTests.engine(l,p.east(2),2000);ThermalGameTests.pipe(l,p.east());ThermalNetworks.invalidate(l);var reservoir=ThermalNetworks.reservoir(l,engine.thermal.heat);h.assertTrue(reservoir.capacity()==21&&ThermalNetworks.hasMachines(l,p.east()),"Reactor controller did not join ideal thermal network");double impulse=reservoir.burn(.1,1050,.5,2);h.assertTrue(impulse>0&&state.value()<2000&&state.value()==engine.thermal.temperature(),"Engine did not debit native reactor heat");
  var nbt=controller.saveWithoutMetadata(l.registryAccess());double saved=state.value();state.set(23);controller.loadWithComponents(nbt,l.registryAccess());h.assertTrue(state.value()==saved,"Native controller save lost thermal buffer");
  // Exercise the exact injected native expression handler, including its blueprint data component.
  controller.setConfiguredPattern(new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("createnuclear:reactor_blueprint_item"))));
  var handler=java.util.Arrays.stream(controller.getClass().getDeclaredMethods()).filter(m->m.getName().contains("aroundPlanet$allocate")).findFirst().orElseThrow();handler.setAccessible(true);var actual=(Integer)handler.invoke(controller,256);h.assertTrue(actual>=0&&actual<256,"Injected native heat allocation did not reserve thermal power");
  h.succeed();
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="cnRecipes",timeoutTicks=120)
 public static void integrationReplacesStandaloneRecipesAndAddsPlanetaryUranium(GameTestHelper h){
  var l=h.getLevel();h.assertTrue(l.getRecipeManager().byKey(ResourceLocation.parse("around_planet:nuclear_fuel_rod")).isEmpty()&&l.getRecipeManager().byKey(ResourceLocation.parse("around_planet:mixing/enriched_uranium")).isEmpty(),"Standalone enrichment remains enabled");h.assertTrue(l.getRecipeManager().byKey(ResourceLocation.parse("around_planet:nuclear_fuel_rod_from_create_nuclear")).isPresent(),"Create Nuclear rod recipe missing");
  var configured=l.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);for(var name:java.util.List.of("moon","mars"))h.assertTrue(configured.containsKey(ResourceLocation.parse("around_planet:"+name+"_create_nuclear_uranium")),"Planetary Create Nuclear ore missing "+name);h.succeed();
 }

 @GameTest(template="empty",templateNamespace="around_planet",batch="cnShaft",timeoutTicks=120)
 public static void actualNativeOutputTurnsSlowerWhenThermalPowerIsTaken(GameTestHelper h){
  var level=h.getLevel();var p=h.absolutePos(new BlockPos(3,3,3));level.setBlockAndUpdate(p,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("createnuclear:reactor_output")).defaultBlockState());var output=(net.nuclearteam.createnuclear.content.multiblock.output.ReactorOutputEntity)level.getBlockEntity(p);output.initialize();var manager=new net.nuclearteam.createnuclear.content.multiblock.controller.manager.ReactorOutputManager();manager.addBlock(BlockPos.ZERO);
  var state=new CreateNuclearThermalState();state.set(2800);var idle=state.generate(256,256,1,1);manager.rotateOutputs(level,p,true,idle.heat());h.assertTrue(output.getGeneratedSpeed()==8,"Native idle shaft speed incorrect");state.set(2798);var loaded=state.generate(256,256,2,1);manager.rotateOutputs(level,p,true,loaded.heat());h.assertTrue(output.getGeneratedSpeed()==4,"Native shaft output did not halve when half of power heats the buffer");manager.rotateOutputs(level,p,false,loaded.heat());h.assertTrue(output.getGeneratedSpeed()==0,"Unassembled native output generated rotation");h.succeed();
 }

 @GameTest(template="empty",templateNamespace="around_planet",batch="cnResize",timeoutTicks=120)
 public static void resizingCannotCreateStoredEnergyAndLargeReactorPersistsCapacity(GameTestHelper h){var state=new CreateNuclearThermalState();state.set(2000);double energy=(state.value()-23)*state.capacity();state.capacity(Math.pow(9d/5,3));h.assertTrue(Math.abs((state.value()-23)*state.capacity()-energy)<1e-8,"Enlarging reactor created heat");var tag=new net.minecraft.nbt.CompoundTag();state.save(tag);var copy=new CreateNuclearThermalState();copy.load(tag);copy.capacity(Math.pow(9d/5,3));h.assertTrue(copy.value()==state.value()&&copy.capacity()==state.capacity(),"Large reactor reload changed heat capacity or energy");h.succeed();}

 @GameTest(template="empty",templateNamespace="around_planet",batch="cnShip",timeoutTicks=120)
 public static void nativePhysicalEngineDebitsMovedCreateNuclearController(GameTestHelper h){h.runAfterDelay(3,()->{
  var l=h.getLevel();var p=h.absolutePos(new BlockPos(3,3,3));l.setBlockAndUpdate(p,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("createnuclear:reactor_controller")).defaultBlockState());((CreateNuclearPort)l.getBlockEntity(p)).aroundPlanet$thermalState().set(2000);ThermalGameTests.pipe(l,p.east());ThermalGameTests.engine(l,p.east(2),2000);l.setBlockAndUpdate(p.east(2).north(),Blocks.REDSTONE_BLOCK.defaultBlockState());var c=dev.ryanhcode.sable.api.sublevel.SubLevelContainer.getContainer(l);var ship=dev.ryanhcode.sable.api.SubLevelAssemblyHelper.assembleBlocks(l,p,java.util.List.of(p,p.east(),p.east(2),p.east(2).north()),new dev.ryanhcode.sable.companion.math.BoundingBox3i(p.getX(),p.getY(),p.getZ()-1,p.getX()+2,p.getY(),p.getZ()));
  try{var blocks=ship.getPlot().getLoadedChunks().stream().flatMap(ch->ch.getChunk().getBlockEntities().values().stream()).toList();var controller=blocks.stream().filter(CreateNuclearPort.class::isInstance).findFirst().orElseThrow();var state=((CreateNuclearPort)controller).aroundPlanet$thermalState();h.assertTrue(state.value()==2000,"Assembly lost CN stored heat");ThermalRuntime.add(controller);var engine=blocks.stream().filter(io.github.astelev.around_planet.propulsion.PropulsionBlockEntity.class::isInstance).map(io.github.astelev.around_planet.propulsion.PropulsionBlockEntity.class::cast).findFirst().orElseThrow();engine.onLoad();io.github.astelev.around_planet.propulsion.PropulsionBlockEntity.tick(l,engine.getBlockPos(),engine.getBlockState(),engine);engine.configure(.1);engine.thermal.tank.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,4000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);ThermalNetworks.invalidate(l);var pipeline=c.physicsSystem().getPipeline();pipeline.resetVelocity(ship);io.github.astelev.around_planet.compat.PropulsionPhysics.step(c.physicsSystem(),.05);h.assertTrue(engine.actualThrust()>0&&state.value()<2000&&Math.abs(state.value()-engine.thermal.temperature())<1e-8&&pipeline.getLinearVelocity(ship,new org.joml.Vector3d()).y>0,"Physical engine failed to debit CN heat / produce impulse");h.succeed();}finally{if(!ship.isRemoved())c.removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);}
 });}
}
