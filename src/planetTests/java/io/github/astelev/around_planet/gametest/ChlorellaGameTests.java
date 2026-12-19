package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.chlorella.*;
import io.github.astelev.around_planet.carbon.*;
import io.github.astelev.around_planet.PlanetConfig;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class ChlorellaGameTests {
    @GameTest(template="empty",templateNamespace="around_planet",batch="chlorellaBuckets",timeoutTicks=80)
    public static void nativeBucketsAndDispensersPreserveWaterWithoutDryForm(GameTestHelper h){
        var level=h.getLevel();var p=h.absolutePos(new BlockPos(4,4,4));var block=ChlorellaRegistry.BLOCK.get();var bucket=ChlorellaRegistry.BUCKET.get();
        h.assertTrue(!bucket.emptyContents(null,level,p,null),"Algae bucket created a dry plant or free water");
        level.setBlockAndUpdate(p,Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL,1));h.assertTrue(!bucket.emptyContents(null,level,p,null),"Flowing water accepted a colony");
        level.setBlockAndUpdate(p,Blocks.WATER.defaultBlockState());h.assertTrue(bucket.emptyContents(null,level,p,null),"Source water rejected algae");h.assertTrue(level.getFluidState(p).isSourceOfType(Fluids.WATER)&&level.getBlockState(p).canSurvive(level,p),"Suspended algae lost water or demanded seabed support");
        var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.setPos(p.getX()+.5,p.getY()+2,p.getZ()+.5);player.setXRot(90);player.setYRot(0);player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.BUCKET));
        var picked=Items.BUCKET.use(level,player,InteractionHand.MAIN_HAND);h.assertTrue(picked.getObject().is(bucket)&&level.getBlockState(p).is(Blocks.WATER),"Vanilla empty bucket did not collect colony and retain water: "+picked);
        player.setItemInHand(InteractionHand.MAIN_HAND,picked.getObject());var placed=bucket.use(level,player,InteractionHand.MAIN_HAND);h.assertTrue(placed.getObject().is(Items.BUCKET)&&level.getBlockState(p).is(block),"Native algae bucket did not inoculate water / return empty bucket");
        h.assertTrue(Block.getDrops(block.defaultBlockState(),level,p,null).isEmpty(),"Breaking algae yielded a non-bucket item");
        block.pickupBlock(player,level,p,level.getBlockState(p));var dispenser=p.north();level.setBlockAndUpdate(dispenser,Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING,Direction.SOUTH));var be=(net.minecraft.world.level.block.entity.DispenserBlockEntity)level.getBlockEntity(dispenser);var source=new net.minecraft.core.dispenser.BlockSource(level,dispenser,level.getBlockState(dispenser),be);
        var result=DispenserBlock.DISPENSER_REGISTRY.get(bucket).dispense(source,new ItemStack(bucket));h.assertTrue(result.is(Items.BUCKET)&&level.getBlockState(p).is(block),"Dispenser could not place algae in water");
        result=DispenserBlock.DISPENSER_REGISTRY.get(Items.BUCKET).dispense(source,new ItemStack(Items.BUCKET));h.assertTrue(result.is(bucket)&&level.getBlockState(p).is(Blocks.WATER),"Dispenser could not collect algae without draining water");
        level.removeBlock(p,false);level.removeBlock(dispenser,false);h.succeed();
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="chlorellaGrowth",timeoutTicks=160)
    public static void fullLightBonemealSpreadsOneColonyAndDarknessDoesNotConsumeMeal(GameTestHelper h){
        var level=h.getLevel();level.setDayTime(6000);var p=h.absolutePos(new BlockPos(5,6,5));var block=ChlorellaRegistry.BLOCK.get();level.setBlockAndUpdate(p,block.defaultBlockState());
        for(var d:Direction.values())level.setBlockAndUpdate(p.relative(d),Blocks.STONE.defaultBlockState());level.setBlockAndUpdate(p.above(),Blocks.GLASS.defaultBlockState());level.setBlockAndUpdate(p.east(),Blocks.WATER.defaultBlockState());
        h.runAfterDelay(20,()->{
            h.assertTrue(ChlorellaBlock.reproductionLight(level,p)==15,"Fixture must expose algae to full sunlight, got "+ChlorellaBlock.reproductionLight(level,p));
            h.assertTrue(block.isValidBonemealTarget(level,p,block.defaultBlockState()),"Light-15 colony did not accept bonemeal");
            int successes=0;var random=RandomSource.create(105);for(int i=0;i<1000;i++)if(block.isBonemealSuccess(level,random,p,block.defaultBlockState()))successes++;h.assertTrue(successes>400&&successes<600,"Bonemeal probability is not approximately 50%");
            var meal=new ItemStack(Items.BONE_MEAL,64);for(int i=0;i<64&&!level.getBlockState(p.east()).is(block);i++)BoneMealItem.applyBonemeal(meal,level,p,null);h.assertTrue(level.getBlockState(p.east()).is(block)&&meal.getCount()<64,"Actual bonemeal did not spread into adjacent water");
            h.assertTrue(level.getBlockState(p.west()).is(Blocks.STONE)&&level.getBlockState(p.above()).is(Blocks.GLASS),"Spread overwrote non-water blocks");
            int fullCount=meal.getCount();h.assertTrue(!BoneMealItem.applyBonemeal(meal,level,p,null)&&meal.getCount()==fullCount,"Full colony consumed fertilizer without free water");
            level.setBlockAndUpdate(p.east(),Blocks.WATER.defaultBlockState());level.setBlockAndUpdate(p.above(),Blocks.STONE.defaultBlockState());
            h.runAfterDelay(15,()->{
                h.assertTrue(ChlorellaBlock.reproductionLight(level,p)<15,"Darkness fixture still has full incident light");var count=meal.getCount();h.assertTrue(!BoneMealItem.applyBonemeal(meal,level,p,null)&&meal.getCount()==count,"Dark colony consumed fertilizer");
                level.setBlockAndUpdate(p.above(),Blocks.GLOWSTONE.defaultBlockState());
                h.runAfterDelay(15,()->{h.assertTrue(ChlorellaBlock.reproductionLight(level,p)==15&&block.isValidBonemealTarget(level,p,block.defaultBlockState()),"Direct overhead lamp did not allow reproduction");block.performBonemeal(level,level.random,p,block.defaultBlockState());h.assertTrue(level.getBlockState(p.east()).is(block),"Artificially lit colony failed to spread");for(var d:Direction.values())level.removeBlock(p.relative(d),false);level.removeBlock(p,false);h.succeed();});
            });
        });
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="chlorellaConfig",timeoutTicks=60)
    public static void efficiencyTwoAndMigrationPreserveCustomizedLists(GameTestHelper h){
        h.assertTrue(PlantWeights.units(ChlorellaRegistry.BLOCK.get().defaultBlockState())==2,"Default chlorella efficiency is not two");
        var c=com.electronwill.nightconfig.core.CommentedConfig.inMemory();c.set("lifeSupport.carbonCycle.plantUnits",PlantDefaults.LEGACY);io.github.astelev.around_planet.PlanetConfigMigration.migrate(c);h.assertTrue(c.get("lifeSupport.carbonCycle.plantUnits").equals(PlantDefaults.current()),"Old shipped list did not gain chlorella");
        c.set("lifeSupport.carbonCycle.plantUnits",PlantDefaults.LEGACY);io.github.astelev.around_planet.PlanetConfigMigration.migrate(c);h.assertTrue(c.get("lifeSupport.carbonCycle.plantUnits").equals(PlantDefaults.LEGACY),"Migration repeated after intentional removal");
        c=com.electronwill.nightconfig.core.CommentedConfig.inMemory();c.set("lifeSupport.carbonCycle.plantUnits",java.util.List.of("minecraft:wheat=3"));io.github.astelev.around_planet.PlanetConfigMigration.migrate(c);h.assertTrue(c.get("lifeSupport.carbonCycle.plantUnits").equals(java.util.List.of("minecraft:wheat=3")),"Customized list was overwritten");h.succeed();
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="chlorellaWorldgen",timeoutTicks=120)
    public static void oceanFeatureGeneratesOneToFiveSurfaceColoniesOnly(GameTestHelper h){
        var level=h.getLevel();var p=new BlockPos(32776,280,32776);var chunk=level.getChunk(p);var biomes=level.registryAccess().registryOrThrow(Registries.BIOME);var ocean=biomes.getHolderOrThrow(Biomes.OCEAN);var plains=biomes.getHolderOrThrow(Biomes.PLAINS);
        var placedKey=ResourceKey.create(Registries.PLACED_FEATURE,ResourceLocation.parse("around_planet:chlorella_patch"));h.assertTrue(level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).containsKey(placedKey),"Placed feature datapack did not load");
        var features=ocean.value().getGenerationSettings().features().get(GenerationStep.Decoration.VEGETAL_DECORATION.ordinal());h.assertTrue(features.stream().anyMatch(f->f.is(placedKey)),"Ocean biome modifier did not install feature");
        chunk.fillBiomesFromNoise((x,y,z,sampler)->ocean,null);var sizes=new java.util.HashSet<Integer>();
        for(int seed=0;seed<32;seed++){
            for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){level.setBlock(p.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);level.setBlock(p.offset(x,0,z),Blocks.WATER.defaultBlockState(),2);}
            h.assertTrue(ChlorellaRegistry.PATCH.get().place(NoneFeatureConfiguration.INSTANCE,level,level.getChunkSource().getGenerator(),RandomSource.create(seed),p),"Ocean patch did not generate seed="+seed);
            int count=0;for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)if(level.getBlockState(p.offset(x,0,z)).is(ChlorellaRegistry.BLOCK.get()))count++;
            h.assertTrue(count>=1&&count<=5,"Patch outside 1-5 bounds: "+count);sizes.add(count);
        }
        h.assertTrue(sizes.size()==5,"Patch size variation missing: "+sizes);
        chunk.fillBiomesFromNoise((x,y,z,sampler)->plains,null);h.assertTrue(!ChlorellaRegistry.PATCH.get().place(NoneFeatureConfiguration.INSTANCE,level,level.getChunkSource().getGenerator(),RandomSource.create(1),p),"Feature spawned outside ocean");
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){level.removeBlock(p.offset(x,0,z),false);level.removeBlock(p.offset(x,-1,z),false);}h.succeed();
    }
}
