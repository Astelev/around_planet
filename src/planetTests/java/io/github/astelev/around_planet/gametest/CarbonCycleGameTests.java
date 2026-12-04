package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.carbon.*;
import io.github.astelev.around_planet.fuel.CryogenicFluids;
import io.github.astelev.around_planet.PlanetConfig;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import com.maxenonyme.createsubmarine.submarine.block.entity.OxygeneDiffuserBlockEntity;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class CarbonCycleGameTests {
    private static net.minecraft.world.level.material.Fluid oxygen(){return BuiltInRegistries.FLUID.get(ResourceLocation.parse("create_submarine:oxygen"));}
    private static OxygeneDiffuserBlockEntity diffuser(net.minecraft.server.level.ServerLevel level,BlockPos pos){level.setBlockAndUpdate(pos,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create_submarine:oxygene_diffuser")).defaultBlockState());return (OxygeneDiffuserBlockEntity)level.getBlockEntity(pos);}
    @GameTest(template="empty",templateNamespace="around_planet",batch="carbonPorts",timeoutTicks=60)
    public static void consumptionByproductIndependentPortsAndPersistence(GameTestHelper h){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(2,3,2));var be=diffuser(level,pos);var cycle=((CarbonCycle)be).around_planet$carbon();
        try{
            var south=level.getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.SOUTH);var north=level.getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.NORTH);
            h.assertTrue(south!=null&&north!=null&&south.getTanks()==2,"Native diffuser fluid capability not extended");
            h.assertTrue(north.fill(new FluidStack(oxygen(),600),FluidAction.EXECUTE)==600,"Native oxygen input regressed");
            h.assertTrue(north.fill(new FluidStack(CryogenicFluids.CARBON_DIOXIDE.get(),300),FluidAction.EXECUTE)==300,"Transported CO2 rejected");
            for(int i=0;i<4;i++){h.assertTrue(north.drain(50,FluidAction.SIMULATE).is(CryogenicFluids.CARBON_DIOXIDE.get()),"CO2 source alternated under pipe discovery");h.assertTrue(south.drain(50,FluidAction.SIMULATE).is(oxygen()),"Oxygen output waits for CO2 extraction");}
            south.drain(50,FluidAction.EXECUTE);north.drain(50,FluidAction.EXECUTE);
            h.assertTrue(cycle.oxygen.getFluidAmount()==550&&cycle.carbon.getFluidAmount()==250,"Independent extraction did not conserve contents");
            cycle.consume(50,FluidAction.SIMULATE);h.assertTrue(cycle.carbon.getFluidAmount()==250,"Simulation generated CO2");cycle.consume(50,FluidAction.EXECUTE);h.assertTrue(cycle.oxygen.getFluidAmount()==500&&cycle.carbon.getFluidAmount()==300,"Consumed oxygen did not become CO2 1:1");
            cycle.carbon.fill(new FluidStack(CryogenicFluids.CARBON_DIOXIDE.get(),1000000),FluidAction.EXECUTE);cycle.consume(25,FluidAction.EXECUTE);h.assertTrue(cycle.oxygen.getFluidAmount()==475&&cycle.carbon.getFluidAmount()==cycle.carbon.getCapacity(),"Full CO2 storage stopped diffuser consumption instead of venting excess");
            var saved=be.saveWithFullMetadata(level.registryAccess());var loaded=(CarbonCycle)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(pos,be.getBlockState(),saved,level.registryAccess());h.assertTrue(loaded.around_planet$carbon().carbon.getFluidAmount()==cycle.carbon.getCapacity(),"CO2 lost on save/load");
            cycle.volume=100;h.assertTrue(Math.abs(cycle.concentration()-8)<1e-8,"CO2 concentration does not follow room volume");h.succeed();
        }finally{level.removeBlock(pos,false);}
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="carbonPumps",timeoutTicks=240)
    public static void realCreatePumpsExtractBothGasesConcurrently(GameTestHelper h){
        var level=h.getLevel();var p=h.absolutePos(new BlockPos(6,3,6));var source=diffuser(level,p);var cycle=((CarbonCycle)source).around_planet$carbon();cycle.oxygen.fill(new FluidStack(oxygen(),1000),FluidAction.EXECUTE);cycle.carbon.fill(new FluidStack(CryogenicFluids.CARBON_DIOXIDE.get(),8000),FluidAction.EXECUTE);
        var pipes=java.util.List.of(p.north(),p.north(3),p.south(),p.south(3));var pumps=java.util.List.of(p.north(2),p.south(2));var sinks=java.util.List.of(p.north(4),p.south(4));var forced=new java.util.ArrayList<net.minecraft.world.level.ChunkPos>();
        for(int x=(p.getX()>>4)-1;x<=(p.getX()>>4)+1;x++)for(int z=(p.getZ()>>4)-1;z<=(p.getZ()>>4)+1;z++){var chunk=new net.minecraft.world.level.ChunkPos(x,z);forced.add(chunk);level.getChunk(x,z);level.setChunkForced(x,z,true);}
        var pipe=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:fluid_pipe")).defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.NORTH,true).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.SOUTH,true);for(var pos:pipes)level.setBlockAndUpdate(pos,pipe);
        for(var pos:sinks)level.setBlockAndUpdate(pos,io.github.astelev.around_planet.gas.PressureTankRegistry.BLOCK.get().defaultBlockState());
        var pump=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:mechanical_pump")).defaultBlockState();level.setBlockAndUpdate(pumps.get(0),pump.setValue(com.simibubi.create.content.fluids.pump.PumpBlock.FACING,Direction.NORTH));level.setBlockAndUpdate(pumps.get(1),pump.setValue(com.simibubi.create.content.fluids.pump.PumpBlock.FACING,Direction.SOUTH));
        h.onEachTick(()->{for(var pos:pipes)if(level.getBlockEntity(pos) instanceof com.simibubi.create.foundation.blockEntity.SmartBlockEntity be)be.tick();for(var pos:pumps)if(level.getBlockEntity(pos) instanceof com.simibubi.create.content.fluids.pump.PumpBlockEntity be){if(be.getSpeed()!=1){float old=be.getSpeed();be.setSpeed(1);be.onSpeedChanged(old);}be.tick();}});
        h.runAtTickTime(120,()->{try{var carbon=((io.github.astelev.around_planet.gas.PressureTankBlockEntity)level.getBlockEntity(sinks.get(0))).tank;var oxygen=((io.github.astelev.around_planet.gas.PressureTankBlockEntity)level.getBlockEntity(sinks.get(1))).tank;
            h.assertTrue(carbon.getFluidAmount()>0&&oxygen.getFluidAmount()>0,"Actual pumps did not extract both gases concurrently CO2="+carbon.getFluidAmount()+" O2="+oxygen.getFluidAmount());h.assertTrue(carbon.getFluid().is(CryogenicFluids.CARBON_DIOXIDE.get())&&oxygen.getFluid().is(oxygen()),"Output pipes mixed fluids");h.assertTrue(cycle.oxygen.getFluidAmount()>0&&cycle.carbon.getFluidAmount()>0,"One pump waited until the other tank emptied");h.succeed();
        }finally{level.removeBlock(p,false);for(var pos:pipes)level.removeBlock(pos,false);for(var pos:pumps)level.removeBlock(pos,false);for(var pos:sinks)level.removeBlock(pos,false);for(var chunk:forced)level.setChunkForced(chunk.x,chunk.z,false);}});
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="carbonGreenhouse",timeoutTicks=480)
    public static void suppliedWorldGreenhouseConvertsAndBreachesStopIt(GameTestHelper h){
        var f=StationaryAirGameTests.room(h,7168,false);var be=(OxygeneDiffuserBlockEntity)f.level().getBlockEntity(f.source());var cycle=((CarbonCycle)be).around_planet$carbon();
        var rate=PlanetConfig.PHOTO_RATE.get();PlanetConfig.PHOTO_RATE.set(100.0);
        cycle.oxygen.drain(Integer.MAX_VALUE,FluidAction.EXECUTE);cycle.carbon.fill(new FluidStack(CryogenicFluids.CARBON_DIOXIDE.get(),2000),FluidAction.EXECUTE);
        var plant=f.base().offset(3,2,2);f.level().setBlockAndUpdate(plant.below(),Blocks.FARMLAND.defaultBlockState());f.level().setBlockAndUpdate(plant,Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE,7));f.level().setBlockAndUpdate(plant.above(2),Blocks.GLOWSTONE.defaultBlockState());
        StationaryAirGameTests.readyAir(h,f,60,()->{try{
            h.assertTrue(cycle.units>=1&&cycle.volume>0&&cycle.converted>0,"CO2-fed greenhouse did not bootstrap oxygen production");
            h.assertTrue(cycle.oxygen.getFluidAmount()+cycle.carbon.getFluidAmount()==2000,"Photosynthesis did not conserve O2 + CO2 volume");
            int before=cycle.oxygen.getFluidAmount();
            h.runAfterDelay(25,()->{try{
                h.assertTrue(cycle.oxygen.getFluidAmount()>before,"Plants failed to produce oxygen surplus above diffuser consumption");
                f.level().setBlockAndUpdate(plant.above(2),Blocks.IRON_BLOCK.defaultBlockState());
                h.runAfterDelay(40,()->{try{
                    h.assertTrue(cycle.converted==0,"Photosynthesis continued without sufficient light");
                    f.level().setBlockAndUpdate(plant.above(2),Blocks.GLOWSTONE.defaultBlockState());
                    h.runAfterDelay(40,()->{try{
                        h.assertTrue(cycle.converted>0,"Lighting did not restore photosynthesis");
                        int o=cycle.oxygen.getFluidAmount(),c=cycle.carbon.getFluidAmount();f.level().removeBlock(f.source().west(),false);cycle.tick();h.assertTrue(cycle.oxygen.getFluidAmount()==o&&cycle.carbon.getFluidAmount()==c,"Unpowered diffuser generated oxygen");
                        f.level().setBlockAndUpdate(f.source().west(),Blocks.REDSTONE_BLOCK.defaultBlockState());f.level().removeBlock(f.base().offset(0,2,3),false);cycle.tick();h.assertTrue(cycle.volume==0,"Breached greenhouse retained plant room");h.succeed();
                    }finally{PlanetConfig.PHOTO_RATE.set(rate);f.clean();}});
                }catch(Throwable failure){PlanetConfig.PHOTO_RATE.set(rate);f.clean();throw failure;}});
            }catch(Throwable failure){PlanetConfig.PHOTO_RATE.set(rate);f.clean();throw failure;}});
        }catch(Throwable failure){PlanetConfig.PHOTO_RATE.set(rate);f.clean();throw failure;}});
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="carbonEarthRoom",timeoutTicks=240)
    public static void ordinaryEarthRoomCanRecycleImportedCarbonWithoutInitialOxygen(GameTestHelper h){
        var f=StationaryAirGameTests.room(h,8192,false,h.getLevel());var cycle=((CarbonCycle)f.level().getBlockEntity(f.source())).around_planet$carbon();cycle.oxygen.drain(Integer.MAX_VALUE,FluidAction.EXECUTE);cycle.carbon.fill(new FluidStack(CryogenicFluids.CARBON_DIOXIDE.get(),500),FluidAction.EXECUTE);
        var plant=f.base().offset(3,2,2);f.level().setBlockAndUpdate(plant.below(),Blocks.FARMLAND.defaultBlockState());f.level().setBlockAndUpdate(plant,Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE,7));f.level().setBlockAndUpdate(plant.above(2),Blocks.GLOWSTONE.defaultBlockState());
        StationaryAirGameTests.readyAir(h,f,60,()->{try{h.assertTrue(!io.github.astelev.around_planet.lifesupport.VacuumEnvironment.outside(f.level(),plant),"Test room unexpectedly in vacuum");h.assertTrue(cycle.converted>0&&cycle.units>=1&&cycle.volume>0,"Ordinary terrestrial greenhouse did not recycle imported CO2");h.assertTrue(cycle.oxygen.getFluidAmount()+cycle.carbon.getFluidAmount()==500,"Terrestrial greenhouse created gas from nothing");h.succeed();}finally{f.clean();}});
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="carbonWeights",timeoutTicks=60)
    public static void configurableWeightsAgeLightAndSharedPlantBudget(GameTestHelper h){
        var config=PlanetConfig.PHOTO_PLANTS.get();var light=PlanetConfig.PHOTO_LIGHT.get();var rate=PlanetConfig.PHOTO_RATE.get();
        var pos=h.absolutePos(new BlockPos(2,3,2));var level=h.getLevel();
        try{
            PlanetConfig.PHOTO_PLANTS.set(java.util.List.of("minecraft:wheat=4","#minecraft:leaves=0.25","minecraft:oak_leaves=2"));PlanetConfig.PHOTO_LIGHT.set(0);PlanetConfig.PHOTO_RATE.set(1.0);
            h.assertTrue(PlantWeights.units(Blocks.WHEAT.defaultBlockState())==1&&PlantWeights.units(Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE,7))==4,"Crop maturity did not affect units");h.assertTrue(PlantWeights.units(Blocks.OAK_LEAVES.defaultBlockState())==2,"Explicit efficiency did not override tag");
            level.setBlockAndUpdate(pos,Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE,7));var cells=new it.unimi.dsi.fastutil.longs.LongOpenHashSet();cells.add(pos.asLong());
            double a=io.github.astelev.around_planet.compat.DiffuserPhotosynthesis.allocate(level,cells,3),b=io.github.astelev.around_planet.compat.DiffuserPhotosynthesis.allocate(level,cells,3);h.assertTrue(a==3&&b==1,"Two diffusers multiplied the same plant production");
            h.assertTrue(PlantWeights.valid("missing_mod:crop=2.5")&&!PlantWeights.valid("minecraft:wheat=NaN")&&!PlantWeights.valid("minecraft:wheat=-1"),"Plant configuration validation failed");h.succeed();
        }finally{PlanetConfig.PHOTO_PLANTS.set(config);PlanetConfig.PHOTO_LIGHT.set(light);PlanetConfig.PHOTO_RATE.set(rate);level.removeBlock(pos,false);}
    }
}
