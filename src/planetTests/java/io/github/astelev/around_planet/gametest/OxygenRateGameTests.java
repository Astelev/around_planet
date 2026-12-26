package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.carbon.CarbonCycle;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class OxygenRateGameTests {
    @GameTest(template="empty",templateNamespace="around_planet",batch="oxygenRate",timeoutTicks=2400)
    public static void completedConsumptionIsStableAndSynchronizes(GameTestHelper h){verify(h);}
    public static void verify(GameTestHelper h){
        var level=h.getLevel();var pos=new BlockPos(30008,280,30008);var chunk=new net.minecraft.world.level.ChunkPos(pos);level.getChunk(pos);level.setChunkForced(chunk.x,chunk.z,true);
        Runnable clean=()->{level.removeBlock(pos,false);level.removeBlock(pos.below(),false);level.setChunkForced(chunk.x,chunk.z,false);};
        // Keep the measurement in a canonical chunk, away from the test structure's wrapping images.
        Runnable ready=new Runnable(){public void run(){
            level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());level.setBlockAndUpdate(pos,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create_submarine:oxygene_diffuser")).defaultBlockState());var be=level.getBlockEntity(pos);var c=((CarbonCycle)be).around_planet$carbon();
            try{
                c.oxygen.fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse("create_submarine:oxygen")),200),FluidAction.EXECUTE);
                level.getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.SOUTH).drain(40,FluidAction.EXECUTE);c.consume(50,FluidAction.SIMULATE);c.tick();h.assertTrue(c.consumed==0,"Pipes or simulation counted as consumption");
                c.consume(50,FluidAction.EXECUTE);c.consume(1000,FluidAction.EXECUTE);c.tick();h.assertTrue(c.consumed==0,"Unfinished second published partial consumption");
                h.runAfterDelay(20,()->{try{
                    c.tick();h.assertTrue(c.consumed==160,"Completed second did not report actual consumption: "+c.consumed+" present="+c.present());
                    var copy=(CarbonCycle)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(pos,be.getBlockState(),be.saveWithFullMetadata(level.registryAccess()),level.registryAccess());h.assertTrue(copy.around_planet$carbon().consumed==160,"Consumption absent from client/save data");
                    h.runAfterDelay(20,()->{try{c.tick();h.assertTrue(c.consumed==0,"Idle completed second retained stale consumption");h.succeed();}finally{clean.run();}});
                }catch(Throwable failure){clean.run();throw failure;}});
            }catch(Throwable failure){clean.run();throw failure;}
        }};h.runAfterDelay(5,ready);
    }
}
