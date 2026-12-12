package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.chlorella.*;
import io.github.astelev.around_planet.carbon.*;
import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.fuel.CryogenicFluids;
import io.github.astelev.around_planet.lifesupport.VacuumPlantGrowth;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class ChlorellaGreenhouseGameTests {
    @GameTest(template="empty",templateNamespace="around_planet",batch="chlorellaGreenhouse",timeoutTicks=400)
    public static void underwaterMoonPlantsRecycleCarbonAndBreachBlocksGrowth(GameTestHelper h){
        var f=StationaryAirGameTests.room(h,12288,false);var block=ChlorellaRegistry.BLOCK.get();var p=f.base().offset(3,1,3);f.level().setBlockAndUpdate(p.west(),Blocks.GLASS.defaultBlockState());f.level().setBlockAndUpdate(p.north(),Blocks.GLASS.defaultBlockState());f.level().setBlockAndUpdate(p,block.defaultBlockState());f.level().setBlockAndUpdate(p.above(2),Blocks.GLOWSTONE.defaultBlockState());
        var c=((CarbonCycle)f.level().getBlockEntity(f.source())).around_planet$carbon();c.carbon.fill(new FluidStack(CryogenicFluids.CARBON_DIOXIDE.get(),2000),FluidAction.EXECUTE);
        StationaryAirGameTests.readyAir(h,f,100,()->{try{
            h.assertTrue(c.units==2&&c.litUnits==2&&c.converted>0,"Aquatic colony not counted/converted by native diffuser: total="+c.units+" lit="+c.litUnits+" rate="+c.converted+" room="+c.volume+" state="+f.level().getBlockState(p));
            h.assertTrue(!VacuumPlantGrowth.blocked(f.level(),p),"Supplied underwater colony treated as vacuum");
            f.level().setBlockAndUpdate(p.above(),Blocks.GLOWSTONE.defaultBlockState());f.level().setBlockAndUpdate(p.north(2),Blocks.GLASS.defaultBlockState());f.level().setBlockAndUpdate(p.north(),Blocks.WATER.defaultBlockState());
            h.runAfterDelay(30,()->{try{
                h.assertTrue(block.isValidBonemealTarget(f.level(),p,block.defaultBlockState()),"Pressurized Moon colony could not reproduce under a direct lamp, light="+ChlorellaBlock.reproductionLight(f.level(),p));
                block.performBonemeal(f.level(),f.level().random,p,block.defaultBlockState());h.assertTrue(f.level().getBlockState(p.north()).is(block),"Moon greenhouse reproduction failed");
                f.level().setBlockAndUpdate(p.north(),Blocks.WATER.defaultBlockState());f.level().removeBlock(f.base().offset(0,2,3),false);var meal=new ItemStack(Items.BONE_MEAL,8);
                h.assertTrue(VacuumPlantGrowth.blocked(f.level(),p)&&!BoneMealItem.applyBonemeal(meal,f.level(),p,null)&&meal.getCount()==8,"Breach did not block algae fertilization");h.succeed();
            }finally{f.clean();}});

        }catch(Throwable failure){f.clean();throw failure;}});
    }
}
