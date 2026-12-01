package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.gas.*;
import io.github.astelev.around_planet.fuel.CryogenicFluids;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import org.joml.Vector3d;
import java.util.*;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class PressureTankShipGameTests {
 @GameTest(template="empty",templateNamespace="around_planet",batch="gaugeAssembly",timeoutTicks=300)
 public static void gaugesKeepSettingsAndConnectionAcrossAssemblyAndRotatedDisassembly(GameTestHelper h){
   if(!net.neoforged.fml.ModList.get().isLoaded("simulated")){h.succeed();return;}
   var level=h.getLevel();var p=h.absolutePos(new BlockPos(3,3,3));var positions=PressureTankGameTests.build(level,p,1,1);
   for(var side:Direction.Plane.HORIZONTAL){level.setBlockAndUpdate(p.relative(side),Blocks.WHITE_WOOL.defaultBlockState());positions.add(p.relative(side));}
   var bar=TankGaugeGameTests.place(level,p.west(2),Direction.WEST,GaugeKind.BAROMETER);var thermo=TankGaugeGameTests.place(level,p.east(2),Direction.EAST,GaugeKind.THERMOMETER);positions.add(p.west(2));positions.add(p.east(2));
   var tank=PressureTankGameTests.root(level,p);tank.tank.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,8000),FluidAction.EXECUTE);tank.kelvin=150;tank.fraction=.04;tank.refreshEnvironment();bar.configure(12.345,false);thermo.configure(-120.25,true);
   var container=SubLevelContainer.getContainer(level);var ship=SubLevelAssemblyHelper.assembleBlocks(level,p,positions,new BoundingBox3i(p.getX()-2,p.getY(),p.getZ()-1,p.getX()+2,p.getY(),p.getZ()+1));
   container.addForceLoadTicket(ship,dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,net.minecraft.util.Unit.INSTANCE);
   var destinationPositions=new ArrayList<BlockPos>();
   h.runAfterDelay(30,()->{try{
     var gauges=ship.getPlot().getLoadedChunks().stream().flatMap(ch->ch.getChunk().getBlockEntities().values().stream()).filter(TankGaugeBlockEntity.class::isInstance).map(TankGaugeBlockEntity.class::cast).toList();h.assertTrue(gauges.size()==2,"Assembly lost gauges");
     for(var gauge:gauges){gauge.sample();h.assertTrue(gauge.valid&&level.getSignal(gauge.getBlockPos(),Direction.UP)==15,"Assembled gauge lost tank/power");h.assertTrue(gauge.threshold==(gauge.kind()==GaugeKind.BAROMETER?12.345:-120.25),"Assembly lost gauge configuration");}
     var b=ship.getPlot().getBoundingBox();var min=new BlockPos(b.minX(),b.minY(),b.minZ());var target=p.above(35);var rotation=net.minecraft.world.level.block.Rotation.CLOCKWISE_90;
     var transform=new SubLevelAssemblyHelper.AssemblyTransform(min,target,3,rotation,level);
     var moved=new HashMap<GaugeKind,BlockPos>();for(var gauge:gauges)moved.put(gauge.kind(),transform.apply(gauge.getBlockPos()));
     var plotRoot=gauges.getFirst().tank().getBlockPos();for(var old:positions)destinationPositions.add(transform.apply(plotRoot.offset(old.subtract(p))));
     Class.forName("dev.simulated_team.simulated.util.SimAssemblyHelper").getMethod("disassembleSubLevel",net.minecraft.world.level.Level.class,dev.ryanhcode.sable.sublevel.SubLevel.class,BlockPos.class,BlockPos.class,net.minecraft.world.level.block.Rotation.class,boolean.class)
       .invoke(null,level,ship,min,target,rotation,false);
     h.runAfterDelay(30,()->{try{
       h.assertTrue(ship.isRemoved(),"Gauge disassembly kept source ship alive");
       for(var entry:moved.entrySet()){
         h.assertTrue(level.getBlockEntity(entry.getValue()) instanceof TankGaugeBlockEntity,"Rotated world gauge missing");var gauge=(TankGaugeBlockEntity)level.getBlockEntity(entry.getValue());gauge.sample();
         h.assertTrue(gauge.valid&&gauge.tank().adiabatic&&level.getSignal(gauge.getBlockPos(),Direction.UP)==15,"Rotated gauge failed to reconnect through wool");
         h.assertTrue(gauge.threshold==(entry.getKey()==GaugeKind.BAROMETER?12.345:-120.25)&&gauge.below==(entry.getKey()==GaugeKind.THERMOMETER),"Disassembly lost threshold/mode");
         h.assertTrue(gauge.getBlockState().getValue(TankGaugeBlock.FACING)==rotation.rotate(entry.getKey()==GaugeKind.BAROMETER?Direction.WEST:Direction.EAST),"Gauge did not rotate with ship blocks");
       }
       h.succeed();
     }finally{if(!ship.isRemoved())container.removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);for(var pos:destinationPositions)level.removeBlock(pos,false);}});
   }catch(Throwable failure){if(!ship.isRemoved())container.removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);for(var pos:destinationPositions)level.removeBlock(pos,false);throw new AssertionError("Gauge assembly/disassembly failed",failure);}});
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="pressureDisassembly",timeoutTicks=300)
 public static void simulatedAssemblerDisassemblyLeavesWorldTankAndNoGhostShip(GameTestHelper h){
   if(!net.neoforged.fml.ModList.get().isLoaded("simulated")){h.succeed();return;}
   var level=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));var positions=PressureTankGameTests.build(level,p,2,2);
   var root=PressureTankGameTests.root(level,p);root.tank.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),32000),FluidAction.EXECUTE);root.fraction=.5;
   var container=SubLevelContainer.getContainer(level);var ship=SubLevelAssemblyHelper.assembleBlocks(level,p,positions,new BoundingBox3i(p.getX(),p.getY(),p.getZ(),p.getX()+1,p.getY()+1,p.getZ()+1));
   container.addForceLoadTicket(ship,dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,net.minecraft.util.Unit.INSTANCE);
   var target=p.above(35);var id=ship.getUniqueId();
   h.runAfterDelay(30,()->{try{
     var b=ship.getPlot().getBoundingBox();var min=new BlockPos(b.minX(),b.minY(),b.minZ());
     Class.forName("dev.simulated_team.simulated.util.SimAssemblyHelper").getMethod("disassembleSubLevel",net.minecraft.world.level.Level.class,dev.ryanhcode.sable.sublevel.SubLevel.class,BlockPos.class,BlockPos.class,net.minecraft.world.level.block.Rotation.class,boolean.class)
       .invoke(null,level,ship,min,target,net.minecraft.world.level.block.Rotation.NONE,false);
     h.runAfterDelay(30,()->{try{
       h.assertTrue(container.getSubLevel(id)==null||container.getSubLevel(id).isRemoved(),"Disassembly kept source ship alive: "+io.github.astelev.around_planet.compat.ShipSyncProbe.capture(ship));
       var live=PressureTankGameTests.root(level,target);h.assertTrue(live!=null&&live.getWidth()==2&&live.getHeight()==2,"World tank did not form after disassembly");
       h.assertTrue(live.tank.getFluidAmount()==32000,"Disassembly lost gas: "+live.tank.getFluidAmount());
       h.succeed();
     }finally{if(!ship.isRemoved())container.removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);for(int y=0;y<2;y++)for(int x=0;x<2;x++)for(int z=0;z<2;z++)level.removeBlock(target.offset(x,y,z),false);}});
   }catch(Throwable failure){if(!ship.isRemoved())container.removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);throw new AssertionError("Assembler disassembly failed",failure);}});
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="pressureGasNativeTank",timeoutTicks=200)
 public static void hydrogenGasMassAppliesToOrdinaryCreateTankToo(GameTestHelper h){
   var level=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));
   level.setBlockAndUpdate(p,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:fluid_tank")).defaultBlockState());
   var container=SubLevelContainer.getContainer(level);var ship=SubLevelAssemblyHelper.assembleBlocks(level,p,List.of(p),new BoundingBox3i(p.getX(),p.getY(),p.getZ(),p.getX(),p.getY(),p.getZ()));
   container.addForceLoadTicket(ship,dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,net.minecraft.util.Unit.INSTANCE);
   h.runAfterDelay(25,()->{try{
     var cell=ship.getPlot().getLoadedChunks().stream().flatMap(ch->ch.getChunk().getBlockEntities().values().stream()).filter(com.simibubi.create.content.fluids.tank.FluidTankBlockEntity.class::isInstance).map(com.simibubi.create.content.fluids.tank.FluidTankBlockEntity.class::cast).findFirst().orElseThrow();
     ship.buildMassTracker();double dry=ship.getSelfMassTracker().getMass();var fluid=cell.getTankInventory();
     h.assertTrue(fluid.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),8000),FluidAction.EXECUTE)==8000,"Create tank rejected hydrogen gas");
     ship.buildMassTracker();double gas=ship.getSelfMassTracker().getMass();h.assertTrue(gas>dry,"Native Create tank ignores hydrogen mass");
     fluid.drain(Integer.MAX_VALUE,FluidAction.EXECUTE);fluid.fill(new FluidStack(CryogenicFluids.HYDROGEN.get(),1000),FluidAction.EXECUTE);ship.buildMassTracker();double liquid=ship.getSelfMassTracker().getMass();
     h.assertTrue(Math.abs(gas-liquid)<1e-7,"Gas mass in Create tank disagrees with phase ratio");
     io.github.astelev.around_planet.AroundPlanet.LOGGER.info("HYDROGEN_NATIVE_TANK_MASS_PASS gasMass={} liquidMass={}",gas-dry,liquid-dry);h.succeed();
   }finally{if(!ship.isRemoved())container.removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);}});
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="pressureGasMass",timeoutTicks=200)
 public static void hydrogenGasHasNativePondusMassAndLiquefactionPreservesIt(GameTestHelper h){
   var level=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));var positions=PressureTankGameTests.build(level,p,1,1);
   var tank=PressureTankGameTests.root(level,p);tank.tank.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),8000),FluidAction.EXECUTE);
   var container=SubLevelContainer.getContainer(level);var ship=SubLevelAssemblyHelper.assembleBlocks(level,p,positions,new BoundingBox3i(p.getX(),p.getY(),p.getZ(),p.getX(),p.getY(),p.getZ()));
   container.addForceLoadTicket(ship,dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,net.minecraft.util.Unit.INSTANCE);
   h.runAfterDelay(25,()->{try{
     var cell=ship.getPlot().getLoadedChunks().stream().flatMap(ch->ch.getChunk().getBlockEntities().values().stream()).filter(PressureTankBlockEntity.class::isInstance).map(PressureTankBlockEntity.class::cast).findFirst().orElseThrow();
     cell.initialize();ship.buildMassTracker();double gas=ship.getSelfMassTracker().getMass();
     cell.fluids.drain(Integer.MAX_VALUE,FluidAction.EXECUTE);ship.buildMassTracker();double dry=ship.getSelfMassTracker().getMass();
     h.assertTrue(gas>dry,"Hydrogen gas has no Pondus mass");
     cell.fluids.fill(new FluidStack(CryogenicFluids.HYDROGEN.get(),1000),FluidAction.EXECUTE);ship.buildMassTracker();double liquid=ship.getSelfMassTracker().getMass();
     h.assertTrue(Math.abs(gas-liquid)<1e-7,"Stock 8:1 phase change creates mass: gas="+gas+" liquid="+liquid);
     io.github.astelev.around_planet.AroundPlanet.LOGGER.info("HYDROGEN_GAS_MASS_PASS gasMass={} liquidMass={}",gas-dry,liquid-dry);h.succeed();
   }finally{if(!ship.isRemoved())container.removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);}});
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="pressureDimension",timeoutTicks=300)
 public static void dimensionalSableRetainsTankLinksAndGasStateOnMoonTransfer(GameTestHelper h){
   if(!io.github.astelev.around_planet.compat.DimensionalTransfers.available()){h.succeed();return;}
   var l=h.getLevel();var destination=l.getServer().getLevel(io.github.astelev.around_planet.space.MoonSurface.dimension());var p=h.absolutePos(new BlockPos(2,3,2));var positions=PressureTankGameTests.build(l,p,2,2);
   for(int y=0;y<2;y++)for(int x=0;x<2;x++)for(var at:List.of(p.offset(-1,y,x),p.offset(2,y,x),p.offset(x,y,-1),p.offset(x,y,2))){l.setBlockAndUpdate(at,Blocks.WHITE_WOOL.defaultBlockState());positions.add(at);}
   var tank=PressureTankGameTests.root(l,p);tank.tank.fill(new FluidStack(CryogenicFluids.OXYGEN.get(),8000),FluidAction.EXECUTE);tank.kelvin=250;tank.fraction=.5;tank.refreshEnvironment();
   var source=SubLevelContainer.getContainer(l);var dest=SubLevelContainer.getContainer(destination);var ship=SubLevelAssemblyHelper.assembleBlocks(l,p,positions,new BoundingBox3i(p.getX()-1,p.getY(),p.getZ()-1,p.getX()+2,p.getY()+1,p.getZ()+2));var id=ship.getUniqueId();source.addForceLoadTicket(ship,dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,net.minecraft.util.Unit.INSTANCE);
   var chunks=new ArrayList<net.minecraft.world.level.ChunkPos>();
   Runnable cleanup=()->{for(var container:List.of(source,dest))if(container.getSubLevel(id) instanceof dev.ryanhcode.sable.sublevel.ServerSubLevel body&&!body.isRemoved())container.removeSubLevel(body,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);for(var ch:chunks)destination.setChunkForced(ch.x,ch.z,false);};
   h.runAfterDelay(25,()->{try{
     for(int x=31;x<=33;x++)for(int z=31;z<=33;z++){destination.getChunk(x,z);destination.setChunkForced(x,z,true);chunks.add(new net.minecraft.world.level.ChunkPos(x,z));}
     io.github.astelev.around_planet.compat.DimensionalTransfers.move(List.of(ship),Set.of(),destination,new Vector3d(ship.logicalPose().position()),new Vector3d(512,310,512),new org.joml.Quaterniond(),new Vector3d());
     h.runAfterDelay(35,()->{try{
       h.assertTrue(dest.getSubLevel(id) instanceof dev.ryanhcode.sable.sublevel.ServerSubLevel,"Moon copy missing");var moved=(dev.ryanhcode.sable.sublevel.ServerSubLevel)dest.getSubLevel(id);
       var cells=moved.getPlot().getLoadedChunks().stream().flatMap(ch->ch.getChunk().getBlockEntities().values().stream()).filter(PressureTankBlockEntity.class::isInstance).map(PressureTankBlockEntity.class::cast).toList();h.assertTrue(cells.size()==8,"Dimension transfer lost cells");for(var cell:cells)cell.initialize();for(var cell:cells)cell.tick();var root=cells.stream().filter(PressureTankBlockEntity::isController).findFirst().orElseThrow();
       h.assertTrue(root.getWidth()==2&&root.getHeight()==2&&root.tank.getFluidAmount()==8000,"Dimension transfer changed geometry/amount");for(var cell:cells)h.assertTrue(cell.getControllerBE()==root,"Dimension transfer left stale controller");h.assertTrue(root.kelvin==250&&root.fraction==.5&&root.adiabatic,"Dimension transfer reset thermodynamics: "+root.kelvin+" fraction="+root.fraction);h.succeed();
     }finally{cleanup.run();}});
   }catch(Throwable failure){cleanup.run();throw failure;}});
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="pressureMass",timeoutTicks=300)
 public static void assemblyAndNativePondusRebuildPreserveContentsTemperatureMassAndCenter(GameTestHelper h){
   var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));var positions=PressureTankGameTests.build(l,p,2,2);
   for(int y=0;y<2;y++)for(int x=0;x<2;x++)for(var at:List.of(p.offset(-1,y,x),p.offset(2,y,x),p.offset(x,y,-1),p.offset(x,y,2))){l.setBlockAndUpdate(at,Blocks.WHITE_WOOL.defaultBlockState());positions.add(at);}
   var tank=PressureTankGameTests.root(l,p);tank.tank.fill(new FluidStack(CryogenicFluids.OXYGEN.get(),8000),FluidAction.EXECUTE);tank.kelvin=250;tank.fraction=.5;tank.refreshEnvironment();
   var c=SubLevelContainer.getContainer(l);var ship=SubLevelAssemblyHelper.assembleBlocks(l,p,positions,new BoundingBox3i(p.getX()-1,p.getY(),p.getZ()-1,p.getX()+2,p.getY()+1,p.getZ()+2));c.addForceLoadTicket(ship,dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,net.minecraft.util.Unit.INSTANCE);
   h.runAfterDelay(30,()->{try{
     var cells=ship.getPlot().getLoadedChunks().stream().flatMap(ch->ch.getChunk().getBlockEntities().values().stream()).filter(PressureTankBlockEntity.class::isInstance).map(PressureTankBlockEntity.class::cast).toList();
     h.assertTrue(cells.size()==8,"Assembly lost tank cells");for(var cell:cells)cell.initialize();for(var cell:cells)cell.tick();var root=cells.stream().filter(PressureTankBlockEntity::isController).findFirst().orElseThrow();
     h.assertTrue(root.getWidth()==2&&root.getHeight()==2&&root.tank.getFluidAmount()==8000,"Assembly lost controller/amount: "+root.getWidth()+"x"+root.getHeight()+" fluid="+root.tank.getFluidAmount());for(var cell:cells)h.assertTrue(cell.getControllerBE()==root,"Assembly left stale controller coordinates");h.assertTrue(Math.abs(root.kelvin-250)<1e-6&&root.fraction==.5&&root.adiabatic,"Assembly reset thermodynamic state: "+root.kelvin+" fraction="+root.fraction+" mode="+root.adiabatic);
     ship.buildMassTracker();double wet=ship.getSelfMassTracker().getMass();var bounds=ship.getPlot().getBoundingBox();var center=new Vector3d((bounds.minX()+bounds.maxX()+1)/2d,(bounds.minY()+bounds.maxY()+1)/2d,(bounds.minZ()+bounds.maxZ()+1)/2d);
     h.assertTrue(ship.getSelfMassTracker().getCenterOfMass().distance(center)<1e-6,"Pondus duplicated controller COM");root.fluids.drain(Integer.MAX_VALUE,FluidAction.EXECUTE);double dry=ship.getSelfMassTracker().getMass();h.assertTrue(wet>dry,"Pondus ignored tank contents");
     for(int i=0;i<3;i++){root.fluids.fill(new FluidStack(CryogenicFluids.OXYGEN.get(),8000),FluidAction.EXECUTE);ship.buildMassTracker();h.assertTrue(Math.abs(ship.getSelfMassTracker().getMass()-wet)<1e-6,"Mass accumulated on refill/rebuild");root.fluids.drain(Integer.MAX_VALUE,FluidAction.EXECUTE);ship.buildMassTracker();h.assertTrue(Math.abs(ship.getSelfMassTracker().getMass()-dry)<1e-6,"Drain left stale mass");h.assertTrue(ship.getSelfMassTracker().getCenterOfMass().distance(center)<1e-6,"Rebuild moved dry center");}
     io.github.astelev.around_planet.AroundPlanet.LOGGER.info("PRESSURE_SHIP_MASS_PASS wet={} dry={} center={}",wet,dry,center);h.succeed();
   }finally{if(!ship.isRemoved())c.removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);}});
 }
}
