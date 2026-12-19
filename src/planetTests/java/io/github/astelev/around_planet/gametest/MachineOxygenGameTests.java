package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.carbon.*;
import io.github.astelev.around_planet.compat.*;
import io.github.astelev.around_planet.PlanetConfig;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class MachineOxygenGameTests {
    private static void fill(DiffuserCarbon c){c.oxygen.fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse("create_submarine:oxygen")),1000),FluidAction.EXECUTE);}
    @GameTest(template="empty",templateNamespace="around_planet",batch="machineOxygen",timeoutTicks=300)
    public static void sealedRoomBillsActiveMachinesOnceAndIgnoresIdleAndBreaches(GameTestHelper h){
        var f=StationaryAirGameTests.room(h,14336,false);var p=f.base().offset(3,1,3);f.level().setBlockAndUpdate(p,Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT,false));
        var c=((CarbonCycle)f.level().getBlockEntity(f.source())).around_planet$carbon();
        var second=f.source().south();f.level().setBlockAndUpdate(second,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create_submarine:oxygene_diffuser")).defaultBlockState());f.level().setBlockAndUpdate(second.west(),Blocks.REDSTONE_BLOCK.defaultBlockState());var other=((CarbonCycle)f.level().getBlockEntity(second)).around_planet$carbon();fill(other);
        StationaryAirGameTests.readyAir(h,f,100,()->{try{
            h.assertTrue(c.scan.machines.contains(p.asLong()),"Incremental scan did not discover an idle oxygen-dependent block");
            var geometry=DiffuserPlantRooms.find(c.owner);RoomMachineOxygen.clear(f.level());fill(c);int before=c.oxygen.getFluidAmount();RoomMachineOxygen.enqueue(c,geometry);RoomMachineOxygen.tick(f.level());h.assertTrue(c.oxygen.getFluidAmount()==before,"Unlit campfire consumed extra oxygen");
            f.level().setBlockAndUpdate(p,Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT,true));int carbon=c.carbon.getFluidAmount();RoomMachineOxygen.enqueue(c,geometry);RoomMachineOxygen.tick(f.level());h.assertTrue(c.oxygen.getFluidAmount()==before-10&&c.carbon.getFluidAmount()==carbon+10,"Active campfire did not convert exactly 10 oxygen to CO2");
            int otherBefore=other.oxygen.getFluidAmount();RoomMachineOxygen.enqueue(other,DiffuserPlantRooms.find(other.owner));RoomMachineOxygen.enqueue(c,geometry);RoomMachineOxygen.tick(f.level());h.assertTrue(c.oxygen.getFluidAmount()==before-10&&other.oxygen.getFluidAmount()==otherBefore,"Two diffusers charged the same machine twice");
            RoomMachineOxygen.clear(f.level());f.level().removeBlock(f.base().offset(0,2,3),false);before=c.oxygen.getFluidAmount();RoomMachineOxygen.enqueue(c,geometry);RoomMachineOxygen.tick(f.level());h.assertTrue(c.oxygen.getFluidAmount()==before,"Breached room retained machine charges");h.succeed();
        }finally{RoomMachineOxygen.clear(f.level());f.clean();}});
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="machineAero",timeoutTicks=60)
    public static void optionalAeroEnginesExposeCombustionActivity(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("aeroengineering")){h.succeed();return;}
        var level=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));
        try{
            for(var id:java.util.List.of("engine_combustor","engine_afterburner","airflow_engine_afterburner")){
                var key=ResourceLocation.parse("aeroengineering:"+id);h.assertTrue(BuiltInRegistries.BLOCK.containsKey(key),"Optional engine ID missing: "+key);level.setBlockAndUpdate(p,BuiltInRegistries.BLOCK.get(key).defaultBlockState());var be=level.getBlockEntity(p);
                h.assertTrue(be instanceof OxygenMachineActivity,"Optional engine activity bridge missing: "+id);var activity=(OxygenMachineActivity)be;h.assertTrue(!activity.around_planet$usingOxygen(),"Idle optional engine reports combustion");
                if(id.equals("engine_combustor")){var tag=be.saveWithFullMetadata(level.registryAccess());tag.putBoolean("StartModeActive",true);tag.put("StoredFluid",new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse("aeroengineering:aviation_kerosene")),1000).save(level.registryAccess()));be.loadWithComponents(tag,level.registryAccess());h.assertTrue(activity.around_planet$usingOxygen(),"Fueled running Aero combustor did not report oxygen use");}
                level.removeBlock(p,false);
            }
            h.succeed();
        }finally{level.removeBlock(p,false);}
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="machineRules",timeoutTicks=60)
    public static void rulesRequireConfiguredBlocksAndWorkingStates(GameTestHelper h){
        var rates=PlanetConfig.MACHINE_OXYGEN_RATES.get();var p=h.absolutePos(new BlockPos(2,3,2));var level=h.getLevel();
        try{
            PlanetConfig.MACHINE_OXYGEN_RATES.set(java.util.List.of("#minecraft:mineable/pickaxe=20","minecraft:furnace=7"));
            h.assertTrue(MachineOxygenRules.rate(Blocks.FURNACE.defaultBlockState())==7,"Explicit cost did not override tag");h.assertTrue(MachineOxygenRules.rate(Blocks.STONE.defaultBlockState())==0,"Rate override made unrelated blocks oxygen dependent");
            h.assertTrue(!MachineOxygenRules.active(level,p,Blocks.FURNACE.defaultBlockState())&&MachineOxygenRules.active(level,p,Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.LIT,true)),"Cold/hot furnace activity detection failed");
            h.assertTrue(!MachineOxygenRules.active(level,p,Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT,false))&&MachineOxygenRules.active(level,p,Blocks.FIRE.defaultBlockState()),"Flame activity detection failed");
            var burner=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:blaze_burner")).defaultBlockState();var heat=com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL;
            h.assertTrue(!MachineOxygenRules.active(level,p,burner.setValue(heat,com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.NONE))&&MachineOxygenRules.active(level,p,burner.setValue(heat,com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.KINDLED)),"Create burner active heat detection failed");
            h.assertTrue(MachineOxygenRules.valid("minecraft:furnace=0")&&!MachineOxygenRules.valid("minecraft:furnace=-1")&&!MachineOxygenRules.valid("bad value=ten"),"Rate validation failed");h.succeed();
        }finally{PlanetConfig.MACHINE_OXYGEN_RATES.set(rates);}
    }
}
