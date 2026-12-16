package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.gas.*;
import io.github.astelev.around_planet.fuel.CryogenicFluids;
import io.github.astelev.around_planet.network.TankGaugeConfigurePayload;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class TankGaugeGameTests {
    static TankGaugeBlockEntity place(net.minecraft.server.level.ServerLevel level,BlockPos pos,Direction face,GaugeKind kind){
        level.setBlockAndUpdate(pos,(kind==GaugeKind.BAROMETER?PressureTankRegistry.BAROMETER.get():PressureTankRegistry.THERMOMETER.get()).defaultBlockState().setValue(TankGaugeBlock.FACING,face));
        return (TankGaugeBlockEntity)level.getBlockEntity(pos);
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="gaugePlacement",timeoutTicks=100)
    public static void realBlockItemsMountOnWallsAndTopThroughWoolButNotBottomOrStone(GameTestHelper h){
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(4,3,4));var cells=PressureTankGameTests.build(l,p,1,1);
        var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l);var oldPos=player.position();
        try{
            for(var side:Direction.Plane.HORIZONTAL){
                player.setPos(p.getCenter().add(side.getStepX()*3,0,side.getStepZ()*3));
                for(int jacket=0;jacket<2;jacket++){
                    var support=jacket==0?p:p.relative(side);if(jacket==1)l.setBlockAndUpdate(support,Blocks.WHITE_WOOL.defaultBlockState());
                    var stack=new net.minecraft.world.item.ItemStack(PressureTankRegistry.BAROMETER_ITEM.get());
                    var hit=new net.minecraft.world.phys.BlockHitResult(support.getCenter(),side,support,false);
                    var context=new net.minecraft.world.item.context.BlockPlaceContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,stack,hit);
                    var result=((net.minecraft.world.item.BlockItem)stack.getItem()).place(context);var at=support.relative(side);
                    h.assertTrue(result.consumesAction()&&l.getBlockEntity(at) instanceof TankGaugeBlockEntity,"Block item failed to mount "+side+" jacket="+jacket);
                    var state=l.getBlockState(at);h.assertTrue(state.getValue(TankGaugeBlock.FACING)==side,"Placed gauge faces wrong way");
                    var box=state.getShape(l,at).bounds();h.assertTrue((side.getAxis()==Direction.Axis.Z?box.maxZ-box.minZ:box.maxX-box.minX)<.5,"Gauge is a full-block model/collision");
                    var gauge=(TankGaugeBlockEntity)l.getBlockEntity(at);gauge.sample();h.assertTrue(gauge.valid&&gauge.tank()==PressureTankGameTests.root(l,p),"Placed probe cannot read tank");
                    l.removeBlock(at,false);if(jacket==1)l.removeBlock(support,false);
                }
            }
            var stack=new net.minecraft.world.item.ItemStack(PressureTankRegistry.BAROMETER_ITEM.get());
            for(var kind:List.of(GaugeKind.BAROMETER,GaugeKind.THERMOMETER)){
                var item=kind==GaugeKind.BAROMETER?PressureTankRegistry.BAROMETER_ITEM.get():PressureTankRegistry.THERMOMETER_ITEM.get();
                for(int jacket=0;jacket<2;jacket++){
                    var support=jacket==0?p:p.above();if(jacket==1)l.setBlockAndUpdate(support,Blocks.WHITE_WOOL.defaultBlockState());
                    var topStack=new net.minecraft.world.item.ItemStack(item);
                    var roof=new net.minecraft.world.item.context.BlockPlaceContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,topStack,new net.minecraft.world.phys.BlockHitResult(support.getCenter(),Direction.UP,support,false));
                    h.assertTrue(item.place(roof).consumesAction(),"Top instrument placement failed "+kind+" jacket="+jacket);
                    var at=support.above();var gauge=(TankGaugeBlockEntity)l.getBlockEntity(at);gauge.configure(kind==GaugeKind.BAROMETER?0:25,kind==GaugeKind.THERMOMETER);
                    h.assertTrue(gauge.getBlockState().getValue(TankGaugeBlock.FACING)==Direction.UP&&gauge.valid&&gauge.tank()==PressureTankGameTests.root(l,p),"Top probe lost tank connection");
                    var shape=l.getBlockState(at).getShape(l,at).bounds();h.assertTrue(shape.minY==0&&shape.maxY<.5,"Top model/collision not flush on roof");
                    h.assertTrue(l.getSignal(at,Direction.UP)==15,"Top gauge did not emit redstone");
                    h.assertTrue(((TankGaugeBlock)gauge.getBlockState().getBlock()).getRotatedBlockState(gauge.getBlockState(),Direction.UP).getValue(TankGaugeBlock.FACING)==Direction.UP,"Wrench changed top support axis");
                    l.removeBlock(at,false);if(jacket==1)l.removeBlock(support,false);
                }
            }
            var bottom=new net.minecraft.world.item.context.BlockPlaceContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,stack,new net.minecraft.world.phys.BlockHitResult(p.getCenter(),Direction.DOWN,p,false));
            h.assertTrue(PressureTankRegistry.BAROMETER.get().getStateForPlacement(bottom)==null,"Instrument mounted upside down");
            var stone=p.east(4);l.setBlockAndUpdate(stone,Blocks.STONE.defaultBlockState());
            var bad=new net.minecraft.world.item.context.BlockPlaceContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,stack,new net.minecraft.world.phys.BlockHitResult(stone.getCenter(),Direction.NORTH,stone,false));
            h.assertTrue(PressureTankRegistry.BAROMETER.get().getStateForPlacement(bad)==null,"Instrument mounted on unrelated stone");l.removeBlock(stone,false);h.succeed();
        }finally{player.setPos(oldPos);for(var side:Direction.Plane.HORIZONTAL){l.removeBlock(p.relative(side,2),false);l.removeBlock(p.relative(side),false);}l.removeBlock(p.above(2),false);l.removeBlock(p.above(),false);PressureTankGameTests.clean(l,cells);}
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="gaugeThreshold",timeoutTicks=100)
    public static void thresholdsDriveActualRedstoneFromNoncontrollerAndDropPowerWhenRemoved(GameTestHelper h){
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(3,3,3));var cells=PressureTankGameTests.build(l,p,2,2);
        var b=p.west();var t=p.offset(2,1,1);var bar=place(l,b,Direction.WEST,GaugeKind.BAROMETER);var thermo=place(l,t,Direction.EAST,GaugeKind.THERMOMETER);
        var wire=b.west();l.setBlockAndUpdate(wire.below(),Blocks.STONE.defaultBlockState());l.setBlockAndUpdate(wire,Blocks.REDSTONE_WIRE.defaultBlockState());
        try{
            var root=PressureTankGameTests.root(l,p);root.tank.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),64000),FluidAction.EXECUTE);root.kelvin=150;root.fraction=.04;
            bar.sample();thermo.sample();h.assertTrue(bar.tank()==root&&thermo.tank()==root,"Gauges did not resolve shared controller");
            h.assertTrue(l.getSignal(b,Direction.UP)==15&&l.getSignal(t,Direction.UP)==15,"Default pressure/cooling thresholds did not activate");
            h.assertTrue(l.getBlockState(wire).getValue(net.minecraft.world.level.block.RedStoneWireBlock.POWER)==15,"Gauge did not power real redstone wire");
            root.fraction=.5;root.kelvin=180;bar.sample();thermo.sample();
            h.assertTrue(l.getSignal(b,Direction.UP)==0&&l.getSignal(t,Direction.UP)==0&&l.getBlockState(wire).getValue(net.minecraft.world.level.block.RedStoneWireBlock.POWER)==0,"Power did not fall below/above thresholds");
            root.kelvin=296.15;root.fraction=.08;bar.configure(12.5,false);h.assertTrue(l.getSignal(b,Direction.UP)==15,"Exact 12.5-atm setpoint lost to floating-point roundoff");
            bar.configure(root.pressure(),false);thermo.configure(root.kelvin-273.15,true);h.assertTrue(l.getSignal(b,Direction.NORTH)==15&&l.getDirectSignal(t,Direction.DOWN)==15,"Inclusive threshold/strong signal failed");
            l.removeBlock(p,false);h.assertTrue(l.getBlockState(b).isAir()&&l.getBlockState(wire).getValue(net.minecraft.world.level.block.RedStoneWireBlock.POWER)==0,"Removed support left powered gauge/wire");h.succeed();
        }finally{l.removeBlock(b,false);l.removeBlock(t,false);l.removeBlock(wire,false);l.removeBlock(wire.below(),false);PressureTankGameTests.clean(l,cells);}
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="gaugeInsulation",timeoutTicks=100)
    public static void gaugesReadThroughWoolWithoutBreakingAdiabaticCooling(GameTestHelper h){
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(3,3,3));var cells=PressureTankGameTests.build(l,p,1,1);
        for(var d:Direction.Plane.HORIZONTAL){l.setBlockAndUpdate(p.relative(d),Blocks.WHITE_WOOL.defaultBlockState());cells.add(p.relative(d));}
        var b=p.west(2);var t=p.east(2);var bar=place(l,b,Direction.WEST,GaugeKind.BAROMETER);var thermo=place(l,t,Direction.EAST,GaugeKind.THERMOMETER);
        try{var root=PressureTankGameTests.root(l,p);root.tank.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),8000),FluidAction.EXECUTE);root.kelvin=263.15;root.fraction=.01;root.refreshEnvironment();
            h.assertTrue(root.adiabatic&&bar.tank()==root&&thermo.tank()==root,"Wool probes lost connection or insulation");
            root.setSpeed(-64);while(root.fraction<.04)root.advancePiston();root.setSpeed(0);bar.sample();thermo.sample();
            h.assertTrue(bar.valid&&thermo.valid&&l.getSignal(b,Direction.UP)==15&&l.getSignal(t,Direction.UP)==15,"Probes failed to detect reachable liquefaction conditions");
            l.removeBlock(p,false);bar.sample();thermo.sample();h.assertTrue(!bar.valid&&!thermo.valid&&l.getSignal(b,Direction.UP)==0&&l.getSignal(t,Direction.UP)==0,"Missing tank left false-positive redstone through wool");h.succeed();
        }finally{l.removeBlock(b,false);l.removeBlock(t,false);PressureTankGameTests.clean(l,cells);}
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="gaugeSettings",timeoutTicks=100)
    public static void settingsPersistAndPacketsCannotChangeClosedFarOrWrongMenu(GameTestHelper h){
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(3,3,3));var cells=PressureTankGameTests.build(l,p,1,1);var at=p.north();var be=place(l,at,Direction.NORTH,GaugeKind.THERMOMETER);
        var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l);var oldMenu=player.containerMenu;var oldPos=player.position();
        try{
            be.configure(-120.125,true);var tag=be.saveWithFullMetadata(l.registryAccess());l.removeBlock(at,false);be=place(l,at,Direction.NORTH,GaugeKind.THERMOMETER);be.loadWithComponents(tag,l.registryAccess());
            h.assertTrue(be.threshold== -120.125&&be.below,"Save/load lost decimal negative threshold/mode");
            player.setPos(at.getCenter());var menu=new TankGaugeMenu(91,player.getInventory(),be,be.threshold,be.below);player.containerMenu=menu;
            h.assertTrue(!new TankGaugeConfigurePayload(90,40,false).apply(player),"Wrong-menu packet accepted");
            h.assertTrue(!new TankGaugeConfigurePayload(91,Double.NaN,false).apply(player)&&be.threshold== -120.125,"NaN setting changed threshold");
            h.assertTrue(new TankGaugeConfigurePayload(91,-119.75,false).apply(player)&&be.threshold== -119.75&&!be.below,"Valid setting packet failed");
            var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),l.registryAccess());try{var value=new TankGaugeConfigurePayload(91,-120.125,true);TankGaugeConfigurePayload.CODEC.encode(buffer,value);h.assertTrue(value.equals(TankGaugeConfigurePayload.CODEC.decode(buffer))&&buffer.readableBytes()==0,"Gauge setting packet lost precision");}finally{buffer.release();}
            player.setPos(at.getCenter().add(20,0,0));h.assertTrue(!new TankGaugeConfigurePayload(91,1,true).apply(player),"Far setting packet accepted");
            player.setPos(at.getCenter());player.containerMenu=oldMenu;h.assertTrue(!new TankGaugeConfigurePayload(91,1,true).apply(player),"Closed-menu packet accepted");
            tag.putDouble("Threshold",Double.NaN);be.loadWithComponents(tag,l.registryAccess());h.assertTrue(be.threshold== -120,"Invalid saved threshold was not sanitized");h.succeed();
        }finally{player.containerMenu=oldMenu;player.setPos(oldPos);l.removeBlock(at,false);PressureTankGameTests.clean(l,cells);}
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="gaugeRegroup",timeoutTicks=100)
    public static void gaugesFollowLiveControllerAfterNativeTankSplitAndMerge(GameTestHelper h){
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(3,3,3));var cells=PressureTankGameTests.build(l,p,2,2);var at=p.offset(2,1,1);var be=place(l,at,Direction.EAST,GaugeKind.BAROMETER);
        try{var root=PressureTankGameTests.root(l,p);h.assertTrue(be.tank()==root,"Initial gauge controller wrong");
            com.simibubi.create.api.connectivity.ConnectivityHandler.splitMulti(root);be.sample();var member=(PressureTankBlockEntity)l.getBlockEntity(at.west());h.assertTrue(be.valid&&be.tank()==member,"Gauge cached stale controller after split");
            PressureTankGameTests.settle(l,cells);be.sample();h.assertTrue(be.tank()==PressureTankGameTests.root(l,p)&&be.tank().getWidth()==2,"Gauge failed to reconnect after reform");
            h.succeed();
        }finally{l.removeBlock(at,false);PressureTankGameTests.clean(l,cells);}
    }

    @GameTest(template="empty",templateNamespace="around_planet",batch="thermalGauge",timeoutTicks=100)
    public static void thermometerReadsIdealNetworkThroughWoolAndFailsSafeOnDisconnect(GameTestHelper h){
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(3,3,3));var engine=ThermalGameTests.engine(l,p,1800);var pipe=p.east();ThermalGameTests.pipe(l,pipe);
        var jacket=pipe.above();l.setBlockAndUpdate(jacket,Blocks.WHITE_WOOL.defaultBlockState());var at=jacket.above();var gauge=place(l,at,Direction.UP,GaugeKind.THERMOMETER);
        try{io.github.astelev.around_planet.thermal.ThermalNetworks.invalidate(l);gauge.configure(1700,false);h.assertTrue(gauge.valid&&Math.abs(gauge.reading-1800)<1e-8&&l.getSignal(at,Direction.UP)==15,"Thermometer did not read pipe through top wool");
            engine.thermal.heat.set(1200);gauge.sample();h.assertTrue(gauge.reading==1200&&l.getSignal(at,Direction.UP)==0,"Thermometer retained old temperature");
            gauge.configure(1200,true);h.assertTrue(l.getSignal(at,Direction.UP)==15,"Cooling threshold failed");l.removeBlock(p,false);io.github.astelev.around_planet.thermal.ThermalNetworks.invalidate(l);gauge.sample();h.assertTrue(!gauge.valid&&l.getSignal(at,Direction.UP)==0,"Disconnected conductor retained signal");h.succeed();
        }finally{for(var x:List.of(at,jacket,pipe,p))l.removeBlock(x,false);}
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="radiationGauge",timeoutTicks=100)
    public static void dosimeterSupportsOrdinaryWallsAndTopAndPreciseActivitySettings(GameTestHelper h){
        var l=h.getLevel();var support=h.absolutePos(new BlockPos(4,3,4));l.setBlockAndUpdate(support,Blocks.STONE.defaultBlockState());var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l);var oldPos=player.position();var oldMenu=player.containerMenu;
        var id=net.minecraft.resources.ResourceLocation.parse("around_planet:test_radiation");var value=new double[]{0};io.github.astelev.around_planet.radiation.RadiationSources.register(id,(world,center,radius)->world==l&&center.distanceToSqr(support.getCenter())<4?value[0]:0);
        try{player.setPos(support.getCenter().add(3,0,0));for(var face:List.of(Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST,Direction.UP)){
                var item=PressureTankRegistry.DOSIMETER_ITEM.get();var stack=new net.minecraft.world.item.ItemStack(item);var ctx=new net.minecraft.world.item.context.BlockPlaceContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,stack,new net.minecraft.world.phys.BlockHitResult(support.getCenter(),face,support,false));
                h.assertTrue(item.place(ctx).consumesAction(),"Dosimeter did not mount "+face);var at=support.relative(face);var be=(TankGaugeBlockEntity)l.getBlockEntity(at);be.sample();h.assertTrue(be.valid&&be.reading==0,"Dosimeter without sources is not valid zero");
                value[0]=1.25e15;be.configureRange(0,value[0]);h.assertTrue(be.reading==value[0]&&l.getSignal(at,face)==15,"Bq full endpoint failed");be.configureRange(0,2.5e15);h.assertTrue(l.getSignal(at,face)==7,"Dose midpoint failed");be.configureRange(2.5e15,0);h.assertTrue(l.getSignal(at,face)==7,"Reverse midpoint failed");
                var tag=be.saveWithFullMetadata(l.registryAccess());be.loadWithComponents(tag,l.registryAccess());h.assertTrue(be.rangeZero==2.5e15&&be.rangeFull==0&&be.signal()==7,"Range save lost precision/output");
                player.setPos(at.getCenter());player.containerMenu=new TankGaugeMenu(92,player.getInventory(),be,be.threshold,be.below);h.assertTrue(new io.github.astelev.around_planet.network.DosimeterRangePayload(92,Double.parseDouble("1e12"),2e12).apply(player)&&be.rangeZero==1e12&&be.rangeFull==2e12,"Scientific Bq range packet failed");h.assertTrue(Math.abs(((TankGaugeMenu)player.containerMenu).reading()/value[0]-1)<1e-6,"Bq menu sync overflowed");
                h.assertTrue(!new io.github.astelev.around_planet.network.DosimeterRangePayload(92,1,1).apply(player)&&!new io.github.astelev.around_planet.network.DosimeterRangePayload(92,Double.NaN,1).apply(player)&&!new io.github.astelev.around_planet.network.DosimeterRangePayload(93,0,1).apply(player)&&be.rangeZero==1e12,"Invalid range changed settings");
                player.setPos(at.getCenter().add(20,0,0));h.assertTrue(!new io.github.astelev.around_planet.network.DosimeterRangePayload(92,0,1).apply(player),"Remote range packet accepted");player.containerMenu=oldMenu;
                l.removeBlock(at,false);value[0]=0;
            }h.succeed();
        }finally{io.github.astelev.around_planet.radiation.RadiationSources.unregister(id);player.containerMenu=oldMenu;player.setPos(oldPos);for(var face:Direction.values())l.removeBlock(support.relative(face),false);l.removeBlock(support,false);}
    }

    @GameTest(template="empty",templateNamespace="around_planet",batch="radiationBoundary",timeoutTicks=100)
    public static void radiationBoundsRejectDiagonalAndInvalidActivity(GameTestHelper h){
        var zero=net.minecraft.world.phys.Vec3.ZERO;h.assertTrue(io.github.astelev.around_planet.radiation.RadiationSources.within(zero.add(4,0,0),zero,4)&&!io.github.astelev.around_planet.radiation.RadiationSources.within(zero.add(3,0,3),zero,4)&&!io.github.astelev.around_planet.radiation.RadiationSources.within(zero,zero,-1),"Wrong radiation sphere");
        h.assertTrue(io.github.astelev.around_planet.radiation.RadiationSources.sanitize(Double.NaN)==0&&io.github.astelev.around_planet.radiation.RadiationSources.sanitize(-1)==0&&io.github.astelev.around_planet.radiation.RadiationSources.sanitize(Double.POSITIVE_INFINITY)==1e30,"Nonfinite radiation not sanitized");h.succeed();
    }

 @GameTest(template="empty",templateNamespace="around_planet",batch="dosimeterWire",timeoutTicks=100)
 public static void analogDosimeterUpdatesRealWireWithoutChangingPoweredState(GameTestHelper h){var l=h.getLevel();var p=h.absolutePos(new BlockPos(4,3,4));l.setBlockAndUpdate(p,Blocks.STONE.defaultBlockState());l.setBlockAndUpdate(p.east(),Blocks.STONE.defaultBlockState());var at=p.above();var wire=at.east();l.setBlockAndUpdate(at,PressureTankRegistry.DOSIMETER.get().defaultBlockState().setValue(TankGaugeBlock.FACING,Direction.UP));l.setBlockAndUpdate(wire,Blocks.REDSTONE_WIRE.defaultBlockState());var be=(TankGaugeBlockEntity)l.getBlockEntity(at);var id=net.minecraft.resources.ResourceLocation.parse("around_planet:test_analog_wire");var value=new double[]{7e12};io.github.astelev.around_planet.radiation.RadiationSources.register(id,(world,center,radius)->world==l&&center.distanceToSqr(at.getCenter())<1?value[0]:0);
  try{be.configureRange(0,15e12);for(int power:new int[]{7,8,14,15,1,0}){value[0]=power*1e12;be.sample();h.assertTrue(l.getSignal(at,Direction.UP)==power&&l.getDirectSignal(at,Direction.WEST)==power&&l.getBlockState(wire).getValue(net.minecraft.world.level.block.RedStoneWireBlock.POWER)==power,"Wire did not follow analog power "+power);}
   var legacy=new net.minecraft.nbt.CompoundTag();legacy.putDouble("Threshold",3e15);legacy.putBoolean("Below",false);be.loadWithComponents(legacy,l.registryAccess());h.assertTrue(be.rangeZero==0&&be.rangeFull==3e15,"Legacy setpoint lost during migration");legacy.putBoolean("Below",true);be.loadWithComponents(legacy,l.registryAccess());h.assertTrue(be.rangeZero==3e15&&be.rangeFull==0,"Legacy inverse direction lost");h.succeed();
  }finally{io.github.astelev.around_planet.radiation.RadiationSources.unregister(id);for(var pos:List.of(at,wire,p,p.east()))l.removeBlock(pos,false);}
 }
}
