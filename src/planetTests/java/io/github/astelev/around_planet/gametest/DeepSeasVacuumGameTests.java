package io.github.astelev.around_planet.gametest;
import net.minecraft.gametest.framework.*;
import net.minecraft.core.*;
import net.minecraft.world.level.block.Blocks;
import io.github.astelev.around_planet.compat.DeepSeasAir;
import io.github.astelev.around_planet.space.*;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import com.maxenonyme.createsubmarine.submarine.block.entity.OxygeneDiffuserBlockEntity;
import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import java.util.*;
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class DeepSeasVacuumGameTests {
 @GameTest(template="empty",templateNamespace="around_planet",batch="deepSeas",timeoutTicks=300)
 public static void realDiffuserSuppliesOnlyItsSealedRoomAndStopsOnLeak(GameTestHelper h){fixture(h,false);}
 @GameTest(template="empty",templateNamespace="around_planet",batch="deepSeasCreative",timeoutTicks=400)
 public static void creativeOxygenatorSuppliesOnlyItsSealedRoomWithoutFuelOrPower(GameTestHelper h){fixture(h,true);}
 private static void fixture(GameTestHelper h,boolean creative){h.runAfterDelay(3,()->{
  var l=h.getLevel();var p=h.absolutePos(new BlockPos(1,3,1));var blocks=new ArrayList<BlockPos>();
  for(int x=0;x<=8;x++)for(int y=0;y<=4;y++)for(int z=0;z<=4;z++)if(x==0||x==4||x==8||y==0||y==4||z==0||z==4){var at=p.offset(x,y,z);l.setBlockAndUpdate(at,Blocks.IRON_BLOCK.defaultBlockState());blocks.add(at);}
  var machine=p.offset(2,1,2);var power=machine.west();if(!creative){l.setBlockAndUpdate(power,Blocks.REDSTONE_BLOCK.defaultBlockState());blocks.add(power);}
  l.setBlockAndUpdate(machine,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(creative?"create_submarine:creative_oxygenator":"create_submarine:oxygene_diffuser")).defaultBlockState());blocks.add(machine);
  // A small basin prevents frozen spill water from plugging the deliberate hull breach.
  for(var basinSide:java.util.List.of(machine.east().north(),machine.east().south())){l.setBlockAndUpdate(basinSide,Blocks.IRON_BLOCK.defaultBlockState());blocks.add(basinSide);}
  var oxy=net.minecraft.core.registries.BuiltInRegistries.FLUID.get(net.minecraft.resources.ResourceLocation.parse("create_submarine:oxygen"));if(!creative)((OxygeneDiffuserBlockEntity)l.getBlockEntity(machine)).oxygenTank.fill(new net.neoforged.neoforge.fluids.FluidStack(oxy,10000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
  double cellX=creative?24000:12000;
  var c=SubLevelContainer.getContainer(l);var ship=SubLevelAssemblyHelper.assembleBlocks(l,p,blocks,new BoundingBox3i(p.getX(),p.getY(),p.getZ(),p.getX()+8,p.getY()+4,p.getZ()+4));c.physicsSystem().getPipeline().teleport(ship,new org.joml.Vector3d(cellX,6144,0),ship.logicalPose().orientation());ship.updateBoundingBox();ship.updateLastPose();c.physicsSystem().getPipeline().resetVelocity(ship);c.addForceLoadTicket(ship,dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,net.minecraft.util.Unit.INSTANCE);
  var cell=new SpaceCells.Cell(UUID.randomUUID(),0,cellX,6144,0,0,2200,0,List.of(ship.getUniqueId()));SpaceCells.get(l).add(l,cell);var data=SpaceOrbitData.get(l.getServer());var planet=new PlanetScale(io.github.astelev.around_planet.PlanetConfig.PLANET_SIZE.get()).geometry();data.navigate(cell.id(),new SpaceNavigation(planet,SpaceFrame.IDENTITY));double r=planet.radius()+10000,mu=9.81*planet.radius()*planet.radius();data.put(cell.id(),new SpaceTrajectory(CelestialSystem.EARTH,l.getGameTime(),new SpaceState(new SpaceVector(0,r,0),new SpaceVector(Math.sqrt(mu/r),0,0)),mu));
  var diffuser=ship.getPlot().getLoadedChunks().stream().flatMap(ch->ch.getChunk().getBlockEntities().values().stream()).filter(be->creative?be instanceof com.maxenonyme.createsubmarine.submarine.block.entity.HullControllerBlockEntity:be instanceof OxygeneDiffuserBlockEntity).findFirst().orElseThrow();
  var observer=net.neoforged.neoforge.common.util.FakePlayerFactory.get(l,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"RoomAir"));observer.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
  Runnable breachAndCheck=()->{try{
   var local=diffuser.getBlockPos();
   var water=local.east();
   ((net.minecraft.world.item.BucketItem)net.minecraft.world.item.Items.WATER_BUCKET).emptyContents(null,l,water,null,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));
   h.assertTrue(l.getBlockState(water).is(Blocks.WATER),"Ship water did not start inside supplied room");
   l.removeBlock(local.offset(-2,1,0),false);
   h.runAfterDelay(40,()->{try{var at=ship.logicalPose().transformPosition(new org.joml.Vector3d(local.getX()+.5,local.getY()+1.1,local.getZ()+.5));observer.setPos(at.x,at.y-observer.getEyeHeight(),at.z);h.assertTrue(!DeepSeasAir.breathable(observer),"Breached room remained breathable");h.assertTrue(!l.getBlockState(water).is(Blocks.WATER),"Water survived breached physical ship");h.succeed();}finally{cleanup(l,c,ship,cell);}});
  }catch(Throwable failure){cleanup(l,c,ship,cell);throw failure;}};
  h.runAfterDelay(160,()->{
   try{
    var local=diffuser.getBlockPos();var first=ship.logicalPose().transformPosition(new org.joml.Vector3d(local.getX()+.5,local.getY()+1.1,local.getZ()+.5));observer.setPos(first.x,first.y-observer.getEyeHeight(),first.z);
    h.assertTrue(CompartmentTracker.hasAnySealed(ship.getUniqueId()),"Deep Seas did not scan the real powered cabin");h.assertTrue(DeepSeasAir.breathable(observer),"Oxygenated sealed room was not breathable");
    var airPos=local.above();
    h.assertTrue(!io.github.astelev.around_planet.lifesupport.VacuumEnvironment.vacuum(l,airPos,false),"Oxygenated room did not protect block position");
    h.assertTrue(io.github.astelev.around_planet.lifesupport.WaterSourceRules.restricted(l,airPos),"Oxygenated orbital ship allowed renewable water using plot coordinates");
    h.assertTrue(!io.github.astelev.around_planet.lifesupport.VacuumBlocks.blocked(l,local,Blocks.FURNACE.defaultBlockState()),"Machine in supplied room was stopped");
    ((net.minecraft.world.item.BucketItem)net.minecraft.world.item.Items.WATER_BUCKET).emptyContents(null,l,airPos,null,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));
    h.assertTrue(l.getBlockState(airPos).is(Blocks.WATER),"Water evaporated in oxygenated cabin");l.removeBlock(airPos,false);

    observer.setPos(local.getX()+.5,local.getY()+1.1-observer.getEyeHeight(),local.getZ()+.5);h.assertTrue(io.github.astelev.around_planet.lifesupport.VacuumEnvironment.outside(observer)&&DeepSeasAir.breathable(observer),"Sable plot coordinates were mistaken for surface air or another room");
    var second=ship.logicalPose().transformPosition(new org.joml.Vector3d(local.getX()+4.5,local.getY()+1.1,local.getZ()+.5));observer.setPos(second.x,second.y-observer.getEyeHeight(),second.z);h.assertTrue(!DeepSeasAir.breathable(observer),"Diffuser supplied a different sealed room");observer.setPos(first.x,first.y-observer.getEyeHeight(),first.z);
    if(diffuser instanceof OxygeneDiffuserBlockEntity ordinary){
    var fluid=ordinary.oxygenTank.getFluid().copy();ordinary.oxygenTank.drain(Integer.MAX_VALUE,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);h.assertTrue(!DeepSeasAir.breathable(observer),"Empty diffuser supplied air");ordinary.oxygenTank.fill(fluid,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
    var powerAt=local.west();l.removeBlock(powerAt,false);h.assertTrue(!DeepSeasAir.breathable(observer),"Unpowered diffuser supplied air");l.setBlockAndUpdate(powerAt,Blocks.REDSTONE_BLOCK.defaultBlockState());
    }else{
     h.assertTrue(!l.hasNeighborSignal(local),"Creative fixture accidentally has redstone power");
     var state=diffuser.getBlockState();l.removeBlock(local,false);h.assertTrue(!DeepSeasAir.breathable(observer),"Removed creative source survived the emitter cache");
     l.setBlockAndUpdate(local,Blocks.IRON_BLOCK.defaultBlockState());h.assertTrue(!DeepSeasAir.breathable(observer),"Ordinary replacement block supplied air");l.setBlockAndUpdate(local,state);
    }
    if(creative){
     // Removing the sole controller invalidates native Deep Seas rooms. Let its new
     // controller rescan before expecting air again; no test-only room data is injected.
     h.runAfterDelay(100,()->{try{h.assertTrue(DeepSeasAir.breathable(observer),"Native rescan did not restore creative room air");breachAndCheck.run();}catch(Throwable failure){cleanup(l,c,ship,cell);throw failure;}});
    }else breachAndCheck.run();
   }catch(Throwable ex){cleanup(l,c,ship,cell);throw ex;}

  });
 });}
 private static void cleanup(net.minecraft.server.level.ServerLevel l,dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer c,dev.ryanhcode.sable.sublevel.ServerSubLevel ship,SpaceCells.Cell cell){SpaceCells.get(l).remove(l,cell);SpaceOrbitData.get(l.getServer()).remove(cell.id());if(!ship.isRemoved())c.removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);DeepSeasAir.clear(l);}
}
