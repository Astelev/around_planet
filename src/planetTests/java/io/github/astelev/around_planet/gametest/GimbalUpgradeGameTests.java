package io.github.astelev.around_planet.gametest;
import io.github.astelev.around_planet.propulsion.*;
import io.github.astelev.around_planet.turbopump.*;
import io.github.astelev.around_planet.fuel.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class GimbalUpgradeGameTests {
 @GameTest(template="empty",templateNamespace="around_planet",batch="gimbalDirection",timeoutTicks=120)
 public static void gimbalDirectionFuelCapabilityAndSavedFrequencies(GameTestHelper h){var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,2,2));
  l.setBlockAndUpdate(p,PropulsionRegistry.GIMBAL.get().defaultBlockState());l.setBlockAndUpdate(p.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
  var be=(PropulsionBlockEntity)l.getBlockEntity(p);
  try {h.assertTrue(l.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,p,Direction.NORTH)==be.rocket,"Gimbal fuel port missing");
   be.rocket.restore(4000,4000);be.configure(1);PropulsionBlockEntity.tick(l,p,be.getBlockState(),be);be.receiveSignal(0,15);be.receiveSignal(3,15);
   h.assertTrue(be.direction(0).dot(be.nominalDirection())<.999 && be.direction(0).length()>.999,"Thrust vector stayed fixed");
   be.frequency(0,new ItemStack(Items.DIAMOND));be.receiveSignal(0,15);
   var data=be.saveWithoutMetadata(l.registryAccess());var copy=new PropulsionBlockEntity(p,be.getBlockState());copy.loadWithComponents(data,l.registryAccess());
   h.assertTrue(copy.frequency(0).is(Items.DIAMOND)&&copy.linkSignal(0)==15,"Saved gimbal settings lost");
   double before=be.rocket.fuel()+be.rocket.oxidizer();double impulse=be.burn(.05);h.assertTrue(impulse>0 && be.rocket.fuel()+be.rocket.oxidizer()<before,"Gimbal did not consume fuel");
   be.receiveSignal(0,0);be.receiveSignal(3,0);h.assertTrue(be.direction(0).subtract(be.nominalDirection()).length()<1e-9,"Zero signals did not center nozzle");h.succeed();
  }finally{l.removeBlock(p,false);l.removeBlock(p.east(),false);}}
 @GameTest(template="empty",templateNamespace="around_planet",batch="gimbalRecipe",timeoutTicks=120)
 public static void netheriteHousingIsOrbitOnlyInBothMachines(GameTestHelper h){var l=h.getLevel();h.assertTrue(l.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse("around_planet:turbopump")).isPresent(),"Turbopump crafting recipe failed to load");for(var id:java.util.List.of("mill_precision_housing_netherite","printer_precision_housing_netherite")){
  var recipe=l.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse("around_planet:machining/"+id)).orElseThrow().value();
  h.assertTrue(recipe instanceof io.github.astelev.around_planet.manufacturing.MachiningRecipe r&&r.environment().equals("orbit"),"Netherite housing remains craftable on ground: "+id);}
  var craft=l.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse("around_planet:gimballed_rocket_engine")).orElseThrow().value();
  var part=io.github.astelev.around_planet.manufacturing.ManufacturingRegistry.PARTS.get(io.github.astelev.around_planet.manufacturing.PartKind.PRECISION_HOUSING).get();
  var ground=new ItemStack(part);var d=new io.github.astelev.around_planet.manufacturing.PartData(net.minecraft.resources.ResourceLocation.parse("around_planet:netherite"),new io.github.astelev.around_planet.manufacturing.MaterialStats(.95,2400,.95,.95),"ground",0x555555);
  ground.set(io.github.astelev.around_planet.manufacturing.ManufacturingRegistry.PART_DATA.get(),d);
  var orbit=ground.copy();orbit.set(io.github.astelev.around_planet.manufacturing.ManufacturingRegistry.PART_DATA.get(),new io.github.astelev.around_planet.manufacturing.PartData(d.material(),d.stats(),"orbit",d.color()));
  h.assertTrue(craft.getIngredients().stream().anyMatch(i->i.test(orbit))&&!craft.getIngredients().stream().anyMatch(i->i.test(ground)),"Upgrade accepts ground-made housing");h.succeed();}
 @GameTest(template="empty",templateNamespace="around_planet",batch="turboDirect",timeoutTicks=120)
 public static void turbopumpTransfersPaysMixtureAndGeneratesRotation(GameTestHelper h){var l=h.getLevel();var p=h.absolutePos(new BlockPos(3,3,3));
  var state=TurbopumpRegistry.BLOCK.get().defaultBlockState().setValue(TurbopumpBlock.FACING,Direction.EAST);l.setBlockAndUpdate(p,state);l.setBlockAndUpdate(p.east(),net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:fluid_tank")).defaultBlockState());
  var pump=(TurbopumpBlockEntity)l.getBlockEntity(p);var target=(FluidTankBlockEntity)l.getBlockEntity(p.east());pump.initialize();
  try {pump.main.fill(new FluidStack(CryogenicFluids.HYDROGEN.get(),4000),FluidAction.EXECUTE);pump.secondary.fill(new FluidStack(CryogenicFluids.OXYGEN.get(),1000),FluidAction.EXECUTE);pump.tick();
   h.assertTrue(pump.moved==1280,"Turbopump rate was "+pump.moved);h.assertTrue(target.getTankInventory().getFluidAmount()==1280,"Fuel did not reach output");
   h.assertTrue(pump.main.getFluidAmount()<4000-1280 && pump.secondary.getFluidAmount()<1000,"Mixture not consumed");h.assertTrue(pump.getGeneratedSpeed()==256&&pump.getSpeed()!=0,"Turbopump did not generate native rotation");
   var n=pump.saveWithoutMetadata(l.registryAccess());var restored=new TurbopumpBlockEntity(p,state);restored.loadWithComponents(n,l.registryAccess());h.assertTrue(restored.credit==pump.credit&&restored.main.getFluidAmount()==pump.main.getFluidAmount(),"Paid mixture credit lost");h.succeed();
  }finally{l.removeBlock(p,false);l.removeBlock(p.east(),false);}}
 @GameTest(template="empty",templateNamespace="around_planet",batch="turboStarve",timeoutTicks=120)
 public static void noSecondaryNoPowerAndClosedOutletNoFuelBurn(GameTestHelper h){var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,2,2));l.setBlockAndUpdate(p,TurbopumpRegistry.BLOCK.get().defaultBlockState());var pump=(TurbopumpBlockEntity)l.getBlockEntity(p);pump.initialize();
  try{pump.main.fill(new FluidStack(CryogenicFluids.OXYGEN.get(),4000),FluidAction.EXECUTE);pump.tick();h.assertTrue(pump.moved==0&&pump.main.getFluidAmount()==4000&&pump.getGeneratedSpeed()==0,"Starved pump ran for free");
   pump.secondary.fill(new FluidStack(CryogenicFluids.HYDROGEN.get(),1000),FluidAction.EXECUTE);pump.output.fill(new FluidStack(CryogenicFluids.OXYGEN.get(),4000),FluidAction.EXECUTE);pump.tick();h.assertTrue(pump.moved==0&&pump.secondary.getFluidAmount()==1000,"Full outlet burned fuel");
   pump.output.drain(4000,FluidAction.EXECUTE);pump.tick();h.assertTrue(pump.moved==1280&&pump.main.getFluidAmount()<4000-1280&&pump.secondary.getFluidAmount()<1000,"Oxygen pumping mode failed");h.succeed();
  }finally{l.removeBlock(p,false);}}
 @GameTest(template="empty",templateNamespace="around_planet",batch="turboPipes",timeoutTicks=120)
 public static void turbopumpPullsThroughCreatePipesAndTurnsShaft(GameTestHelper h){var l=h.getLevel();var p=h.absolutePos(new BlockPos(4,3,4));
  var tank=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:fluid_tank")).defaultBlockState();
  var pipe=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:fluid_pipe")).defaultBlockState();
  var shaft=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:shaft")).defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.Z);
  var positions=java.util.List.of(p,p.west(),p.west(2),p.above(),p.above(2),p.east(),p.east(2),p.south());
  try{l.setBlockAndUpdate(p,TurbopumpRegistry.BLOCK.get().defaultBlockState().setValue(TurbopumpBlock.FACING,Direction.EAST));
   l.setBlockAndUpdate(p.west(2),tank);l.setBlockAndUpdate(p.above(2),tank);l.setBlockAndUpdate(p.east(2),tank);
   l.setBlockAndUpdate(p.west(),pipe.setValue(BlockStateProperties.WEST,true).setValue(BlockStateProperties.EAST,true));
   l.setBlockAndUpdate(p.east(),pipe.setValue(BlockStateProperties.WEST,true).setValue(BlockStateProperties.EAST,true));
   l.setBlockAndUpdate(p.above(),pipe.setValue(BlockStateProperties.UP,true).setValue(BlockStateProperties.DOWN,true));
   l.setBlockAndUpdate(p.south(),shaft);
   ((FluidTankBlockEntity)l.getBlockEntity(p.west(2))).getTankInventory().fill(new FluidStack(CryogenicFluids.HYDROGEN.get(),8000),FluidAction.EXECUTE);
   ((FluidTankBlockEntity)l.getBlockEntity(p.above(2))).getTankInventory().fill(new FluidStack(CryogenicFluids.OXYGEN.get(),8000),FluidAction.EXECUTE);
   var pump=(TurbopumpBlockEntity)l.getBlockEntity(p);pump.initialize();pump.tick();
   h.assertTrue(pump.moved==1280,"Pipe-fed pump failed: main="+pump.main.getFluidAmount()+" secondary="+pump.secondary.getFluidAmount()+" moved="+pump.moved);
   h.assertTrue(((FluidTankBlockEntity)l.getBlockEntity(p.east(2))).getTankInventory().getFluidAmount()==1280,"Create output pipe did not deliver fuel");
   var driven=(com.simibubi.create.content.kinetics.base.KineticBlockEntity)l.getBlockEntity(p.south());h.assertTrue(Math.abs(driven.getTheoreticalSpeed())==256,"Connected shaft did not receive generated rotation");h.succeed();
  }finally{for(var at:positions)l.removeBlock(at,false);}}
 @GameTest(template="empty",templateNamespace="around_planet",batch="gimbalLinks",timeoutTicks=120)
 public static void gimbalReceivesNativeCreateLinkSignal(GameTestHelper h){var level=h.getLevel();var p=h.absolutePos(new BlockPos(2,2,2));level.setBlockAndUpdate(p,PropulsionRegistry.GIMBAL.get().defaultBlockState());var be=(PropulsionBlockEntity)level.getBlockEntity(p);
  be.frequency(0,new ItemStack(Items.DIAMOND));be.frequency(1,new ItemStack(Items.IRON_INGOT));PropulsionBlockEntity.tick(level,p,be.getBlockState(),be);
  var key=net.createmod.catnip.data.Couple.create(com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency.of(new ItemStack(Items.DIAMOND)),com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency.of(new ItemStack(Items.IRON_INGOT)));
  var tx=new com.simibubi.create.content.redstone.link.IRedstoneLinkable(){public int getTransmittedStrength(){return 11;}public void setReceivedStrength(int n){}public boolean isListening(){return false;}public boolean isAlive(){return true;}public net.createmod.catnip.data.Couple<com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency> getNetworkKey(){return key;}public BlockPos getLocation(){return p;}};
  try{com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level,tx);h.assertTrue(be.linkSignal(0)==11&&be.linkSignal(1)==0,"Gimbal link channels crossed");h.assertTrue(be.direction(0).subtract(be.nominalDirection()).length()>.01,"Link did not deflect thrust");com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level,tx);h.assertTrue(be.direction(0).subtract(be.nominalDirection()).length()<1e-9,"Removed transmitter did not center nozzle");h.succeed();}
  finally{com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level,tx);level.removeBlock(p,false);}}
 @GameTest(template="empty",templateNamespace="around_planet",batch="gimbalTorque",timeoutTicks=120)
 public static void gimbalAppliesLateralImpulseAndTorqueToPhysicalShip(GameTestHelper h){h.runAfterDelay(2,()->{
  var level=h.getLevel();var c=dev.ryanhcode.sable.api.sublevel.SubLevelContainer.getContainer(level);var p=h.absolutePos(new BlockPos(2,2,2));level.setBlockAndUpdate(p,PropulsionRegistry.GIMBAL.get().defaultBlockState());level.setBlockAndUpdate(p.above(),Blocks.REDSTONE_BLOCK.defaultBlockState());
  var ship=dev.ryanhcode.sable.api.SubLevelAssemblyHelper.assembleBlocks(level,p,java.util.List.of(p,p.above()),new dev.ryanhcode.sable.companion.math.BoundingBox3i(p.getX(),p.getY(),p.getZ(),p.getX(),p.getY()+1,p.getZ()));
  try{var be=ship.getPlot().getLoadedChunks().stream().flatMap(chunk->chunk.getChunk().getBlockEntities().values().stream()).filter(PropulsionBlockEntity.class::isInstance).map(PropulsionBlockEntity.class::cast).filter(b->b.kind()==PropulsionRegistry.Kind.GIMBAL).findFirst().orElseThrow();
   be.rocket.restore(4000,4000);be.configure(1);PropulsionBlockEntity.tick(level,be.getBlockPos(),be.getBlockState(),be);be.receiveSignal(3,15);
   var pipe=c.physicsSystem().getPipeline();pipe.resetVelocity(ship);io.github.astelev.around_planet.compat.PropulsionPhysics.step(c.physicsSystem(),.05);
   var velocity=pipe.getLinearVelocity(ship,new org.joml.Vector3d());var angular=pipe.getAngularVelocity(ship,new org.joml.Vector3d());
   h.assertTrue(velocity.x>0&&velocity.y>0&&angular.length()>1e-8,"Gimbal applied no steering torque: "+velocity+" / "+angular);h.succeed();
  }finally{c.removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);}
 });}
 @GameTest(template="empty",templateNamespace="around_planet",batch="gimbalComputer",timeoutTicks=120)
 public static void fuelComputerAcceptsAndCalculatesGimballedEngine(GameTestHelper h){h.runAfterDelay(2,()->{
  var level=h.getLevel();var p=h.absolutePos(new BlockPos(2,2,2));level.setBlockAndUpdate(p,PropulsionRegistry.GIMBAL.get().defaultBlockState());level.setBlockAndUpdate(p.above(),io.github.astelev.around_planet.fuelcomputer.FuelComputerRegistry.BLOCK.get().defaultBlockState());
  var ship=dev.ryanhcode.sable.api.SubLevelAssemblyHelper.assembleBlocks(level,p,java.util.List.of(p,p.above()),new dev.ryanhcode.sable.companion.math.BoundingBox3i(p.getX(),p.getY(),p.getZ(),p.getX(),p.getY()+1,p.getZ()));
  try{var all=ship.getPlot().getLoadedChunks().stream().flatMap(chunk->chunk.getChunk().getBlockEntities().values().stream()).toList();
   var engine=(PropulsionBlockEntity)all.stream().filter(PropulsionBlockEntity.class::isInstance).findFirst().orElseThrow();
   var computer=(io.github.astelev.around_planet.fuelcomputer.FuelComputerBlockEntity)all.stream().filter(io.github.astelev.around_planet.fuelcomputer.FuelComputerBlockEntity.class::isInstance).findFirst().orElseThrow();
   h.assertTrue(io.github.astelev.around_planet.fuelcomputer.FuelComputerItem.supported(engine),"Gimbal engine cannot be selected");
   engine.rocket.restore(4000,4000);engine.receiveSignal(3,15);
   var data=computer.saveWithoutMetadata(level.registryAccess());data.putLongArray("FuelLinks",new long[]{engine.getBlockPos().subtract(computer.getBlockPos()).asLong()});computer.loadWithComponents(data,level.registryAccess());computer.calculate();
   h.assertTrue(computer.report.getString("Status").equals("ready")&&computer.report.getDouble("DeltaV")>0,"Gimbal delta-v calculation failed: "+computer.report);h.succeed();
  }finally{dev.ryanhcode.sable.api.sublevel.SubLevelContainer.getContainer(level).removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);}
 });}
}
