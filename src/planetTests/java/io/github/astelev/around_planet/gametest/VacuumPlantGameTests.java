package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.lifesupport.*;
import io.github.astelev.around_planet.space.MoonSurface;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class VacuumPlantGameTests {
    @GameTest(template="empty",templateNamespace="around_planet",batch="vacuumPlants",timeoutTicks=120)
    public static void vacuumStopsNaturalTicksBonemealAndDirectTreeGrowth(GameTestHelper h){
        var level=h.getLevel().getServer().getLevel(MoonSurface.dimension());var pos=new BlockPos(6144,280,512);
        var chunk=new net.minecraft.world.level.ChunkPos(pos);level.setChunkForced(chunk.x,chunk.z,true);level.getChunk(chunk.x,chunk.z);
        var meal=new ItemStack(Items.BONE_MEAL,32);
        try{
            level.setBlockAndUpdate(pos.below(),Blocks.FARMLAND.defaultBlockState());level.setBlockAndUpdate(pos,Blocks.WHEAT.defaultBlockState());level.setBlockAndUpdate(pos.above(2),Blocks.GLOWSTONE.defaultBlockState());
            h.assertTrue(VacuumPlantGrowth.blocked(level,pos),"Lunar exterior was not vacuum");
            var wheat=level.getBlockState(pos);for(int i=0;i<200;i++)wheat.randomTick(level,pos,level.random);
            h.assertTrue(level.getBlockState(pos).getValue(CropBlock.AGE)==0,"Natural wheat growth continued in vacuum");
            h.assertTrue(!BoneMealItem.growCrop(meal,level,pos)&&meal.getCount()==32&&level.getBlockState(pos).getValue(CropBlock.AGE)==0,"Bonemeal grew vacuum wheat or consumed fertilizer");
            level.setBlockAndUpdate(pos.below(),Blocks.DIRT.defaultBlockState());level.setBlockAndUpdate(pos,Blocks.OAK_SAPLING.defaultBlockState());
            var sapling=level.getBlockState(pos);for(int i=0;i<200;i++)sapling.randomTick(level,pos,level.random);
            h.assertTrue(level.getBlockState(pos).getValue(SaplingBlock.STAGE)==0&&!BoneMealItem.growCrop(meal,level,pos)&&meal.getCount()==32,"Vacuum sapling advanced naturally or with bonemeal");
            var stage=sapling.setValue(SaplingBlock.STAGE,1);level.setBlockAndUpdate(pos,stage);level.removeBlock(pos.above(2),false);
            ((SaplingBlock)Blocks.OAK_SAPLING).advanceTree(level,pos,stage,level.random);
            h.assertTrue(level.getBlockState(pos).is(Blocks.OAK_SAPLING),"Direct tree feature grew in vacuum");
            level.setBlockAndUpdate(pos,Blocks.SUGAR_CANE.defaultBlockState());var cane=level.getBlockState(pos);for(int i=0;i<32;i++)cane.randomTick(level,pos,level.random);
            h.assertTrue(level.getBlockState(pos).getValue(SugarCaneBlock.AGE)==0,"Natural cane grew in vacuum");
            cane.tick(level,pos,level.random);h.assertTrue(!level.getBlockState(pos).is(Blocks.SUGAR_CANE),"Vacuum growth guard blocked removal of unsupported plants");
            level.setBlockAndUpdate(pos,Blocks.MANGROVE_LEAVES.defaultBlockState());level.getBlockState(pos).randomTick(level,pos,level.random);
            h.assertTrue(!level.getBlockState(pos).is(Blocks.MANGROVE_LEAVES),"Vacuum growth guard blocked natural leaf decay");
            level.setBlockAndUpdate(pos,Blocks.WATER.defaultBlockState());
            h.assertTrue(!BoneMealItem.growWaterPlant(meal,level,pos,Direction.UP)&&meal.getCount()==32,"Water-plant fertilizer bypassed vacuum guard");h.succeed();
        }finally{level.removeBlock(pos,false);level.removeBlock(pos.below(),false);level.removeBlock(pos.above(),false);level.removeBlock(pos.above(2),false);level.setChunkForced(chunk.x,chunk.z,false);}
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="lunarGreenhouse",timeoutTicks=240)
    public static void oxygenatedGreenhousePermitsGrowthAndBreachStopsIt(GameTestHelper h){
        var f=StationaryAirGameTests.room(h,6400,true);var crop=f.base().offset(2,2,2);
        f.level().setBlockAndUpdate(crop.below(),Blocks.FARMLAND.defaultBlockState());f.level().setBlockAndUpdate(crop,Blocks.WHEAT.defaultBlockState());f.level().setBlockAndUpdate(crop.above(2),Blocks.GLOWSTONE.defaultBlockState());
        StationaryAirGameTests.readyAir(h,f,40,()->{try{
            h.assertTrue(!VacuumPlantGrowth.blocked(f.level(),crop),"Oxygenated room blocked crops");var meal=new ItemStack(Items.BONE_MEAL,32);
            h.assertTrue(BoneMealItem.growCrop(meal,f.level(),crop)&&meal.getCount()==31&&f.level().getBlockState(crop).getValue(CropBlock.AGE)>0,"Greenhouse bonemeal was rejected");
            var state=Blocks.WHEAT.defaultBlockState();f.level().setBlockAndUpdate(crop,state);for(int i=0;i<200&&f.level().getBlockState(crop).getValue(CropBlock.AGE)==0;i++)state.randomTick(f.level(),crop,f.level().random);
            h.assertTrue(f.level().getBlockState(crop).getValue(CropBlock.AGE)>0,"Natural growth stayed blocked in supplied greenhouse");
            f.level().removeBlock(f.base().offset(0,2,3),false);f.level().setBlockAndUpdate(crop,state);
            h.assertTrue(VacuumPlantGrowth.blocked(f.level(),crop)&&!BoneMealItem.growCrop(meal,f.level(),crop)&&meal.getCount()==31,"Breach did not disable fertilization immediately");h.succeed();
        }finally{f.clean();}});
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="vacuumPlants",timeoutTicks=60)
    public static void terrestrialFertilizerAndDisabledVacuumStillWork(GameTestHelper h){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(2,3,2));var enabled=io.github.astelev.around_planet.PlanetConfig.VACUUM.get();
        try{
            level.setBlockAndUpdate(pos.below(),Blocks.FARMLAND.defaultBlockState());level.setBlockAndUpdate(pos,Blocks.WHEAT.defaultBlockState());var meal=new ItemStack(Items.BONE_MEAL,4);
            h.assertTrue(BoneMealItem.growCrop(meal,level,pos)&&meal.getCount()==3,"Terrestrial growth changed");
            io.github.astelev.around_planet.PlanetConfig.VACUUM.set(false);var moon=level.getServer().getLevel(MoonSurface.dimension());var event=new net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre(moon,pos,Blocks.WHEAT.defaultBlockState());net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);h.assertTrue(event.getResult()!=net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre.Result.DO_NOT_GROW,"Disabled vacuum still blocked crops");h.succeed();
        }finally{io.github.astelev.around_planet.PlanetConfig.VACUUM.set(enabled);level.removeBlock(pos,false);level.removeBlock(pos.below(),false);}
    }
}
