package io.github.astelev.around_planet.gametest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import io.github.astelev.around_planet.propulsion.*;
import io.github.astelev.around_planet.fuel.FuelMassBridge;
import dev.ryanhcode.sable.api.physics.mass.MassTracker;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyHelper;
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class RsuDistributorMassGameTests {
 @GameTest(template="empty",templateNamespace="around_planet",batch="rsuDryMass",timeoutTicks=120)
 public static void firstFillDoesNotChangeDryBlockMass(GameTestHelper h) {
  var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,2,2));
  l.setBlockAndUpdate(p,PropulsionRegistry.DISTRIBUTOR.get().defaultBlockState());
  var be=(PropulsionBlockEntity)l.getBlockEntity(p);
  try {
   double before=PhysicsBlockPropertyHelper.getMass(l,p,be.getBlockState());
   be.rsuFuel.tank.fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);
   double content=1000*FuelMassBridge.rsuKgPerMb(be,Fluids.WATER);
   double full=PhysicsBlockPropertyHelper.getMass(l,p,be.getBlockState());
   h.assertTrue(Math.abs(full-before-content)<1e-8,"First fluid operation changed distributor shell mass: empty="+before+" full="+full+" water="+content);
   be.rsuFuel.tank.drain(1000,FluidAction.EXECUTE);
   h.assertTrue(Math.abs(PhysicsBlockPropertyHelper.getMass(l,p,be.getBlockState())-before)<1e-8,"Draining retained phantom shell mass");
   h.succeed();
  } finally {l.removeBlock(p,false);}
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="rsuSavedMass",timeoutTicks=120)
 public static void loadedDistributorCountsInventoryBeforeFirstUse(GameTestHelper h) {
  var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,2,2));
  l.setBlockAndUpdate(p,PropulsionRegistry.DISTRIBUTOR.get().defaultBlockState());
  var be=(PropulsionBlockEntity)l.getBlockEntity(p);
  try {
   var tag=new net.minecraft.nbt.CompoundTag();
   var tank=new net.neoforged.neoforge.fluids.capability.templates.FluidTank(8000);
   tank.fill(new FluidStack(Fluids.WATER,8000),FluidAction.EXECUTE);
   tag.put("RsuFluid",tank.writeToNBT(l.registryAccess(),new net.minecraft.nbt.CompoundTag()));
   be.loadWithComponents(tag,l.registryAccess());be.onLoad();
   double density=FuelMassBridge.rsuKgPerMb(be,Fluids.WATER);
   double full=PhysicsBlockPropertyHelper.getMass(l,p,be.getBlockState());
   be.rsuFuel.tank.drain(8000,FluidAction.EXECUTE);
   h.assertTrue(Math.abs(full-PhysicsBlockPropertyHelper.getMass(l,p,be.getBlockState())-8000*density)<1e-8,"Saved water missing before first RSU use");
   h.succeed();
  } finally {l.removeBlock(p,false);}
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="rsuCenter",timeoutTicks=120)
 public static void offAxisDistributorReturnsToSameDryCenter(GameTestHelper h) {
  var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,2,2));
  l.setBlockAndUpdate(p,PropulsionRegistry.DISTRIBUTOR.get().defaultBlockState());
  l.setBlockAndUpdate(p.east(2),Blocks.IRON_BLOCK.defaultBlockState());
  var bounds=new BoundingBox3i(p.getX(),p.getY(),p.getZ(),p.getX()+2,p.getY(),p.getZ());
  var be=(PropulsionBlockEntity)l.getBlockEntity(p);
  try {
   var before=MassTracker.build(l,bounds);
   for(int i=0;i<4;i++) {
    be.rsuFuel.tank.fill(new FluidStack(Fluids.WATER,8000),FluidAction.EXECUTE);
    be.rsuFuel.consume(100);
    be.rsuFuel.tank.drain(8000,FluidAction.EXECUTE);
    var after=MassTracker.build(l,bounds);
    h.assertTrue(Math.abs(after.getMass()-before.getMass())<1e-8 && after.getCenterOfMass().distance(before.getCenterOfMass())<1e-8,"Fuel cycle moved dry center");
   }
   h.succeed();
  } finally {l.removeBlock(p,false);l.removeBlock(p.east(2),false);}
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="rsuConfiguredMass",timeoutTicks=120)
 public static void customPondusMassAndInventoryMultiplierArePreserved(GameTestHelper h) throws Exception {
  var level=h.getLevel();var p=h.absolutePos(new BlockPos(2,2,2));
  level.setBlockAndUpdate(p,PropulsionRegistry.DISTRIBUTOR.get().defaultBlockState());
  var be=(PropulsionBlockEntity)level.getBlockEntity(p);
  FuelMassBridge.rsuKgPerMb(be,Fluids.WATER);
  var registry=Class.forName("org.fractalinteractive.ci.pondus_inventory_fi.mass.MassRegistry");
  var definition=Class.forName("org.fractalinteractive.ci.pondus_inventory_fi.config.BlockMassEntry");
  var lookup=registry.getMethod("getBlockMass",net.minecraft.world.level.block.Block.class,net.minecraft.world.level.block.state.BlockState.class);
  var register=registry.getMethod("registerBlock",String.class,definition);
  Object original=lookup.invoke(null,be.getBlockState().getBlock(),be.getBlockState());
  Object custom=definition.getConstructor(String.class,String.class,double.class,boolean.class).newInstance("around_planet:rsu_distributor","13",2d,true);
  try {
   register.invoke(null,"around_planet:rsu_distributor",custom);
   double before=PhysicsBlockPropertyHelper.getMass(level,p,be.getBlockState());
   be.rsuFuel.tank.fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);
   double content=1000*FuelMassBridge.rsuKgPerMb(be,Fluids.WATER);
   h.assertTrue(before==13 && Math.abs(PhysicsBlockPropertyHelper.getMass(level,p,be.getBlockState())-before-content)<1e-8,"Custom base mass or multiplier changed");
   h.assertTrue(lookup.invoke(null,be.getBlockState().getBlock(),be.getBlockState())==custom,"Custom Pondus definition overwritten");
   h.succeed();
  } finally {level.removeBlock(p,false);register.invoke(null,"around_planet:rsu_distributor",original);}
 }

}
