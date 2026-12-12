package io.github.astelev.around_planet.chlorella;

import net.minecraft.core.*;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import java.util.*;

/** Small connected blooms in the top water layer; never scans or forces surrounding chunks. */
public final class ChlorellaPatchFeature extends Feature<NoneFeatureConfiguration> {
    public ChlorellaPatchFeature(){super(NoneFeatureConfiguration.CODEC);}
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){
        var level=context.level();var origin=context.origin();var random=context.random();
        var surface=new BlockPos(origin.getX(),level.getHeight(Heightmap.Types.WORLD_SURFACE_WG,origin.getX(),origin.getZ())-1,origin.getZ());
        if(!level.getBiome(surface).is(BiomeTags.IS_OCEAN)||!ChlorellaBlock.water(level,surface)||!level.getFluidState(surface.above()).isEmpty())return false;
        int amount=1+random.nextInt(5);var frontier=new ArrayList<BlockPos>();var visited=new HashSet<BlockPos>();frontier.add(surface);int placed=0;
        while(placed<amount&&!frontier.isEmpty()){
            var pos=frontier.remove(random.nextInt(frontier.size()));if(!visited.add(pos)||!level.getBiome(pos).is(BiomeTags.IS_OCEAN)||!ChlorellaBlock.water(level,pos)||!level.getFluidState(pos.above()).isEmpty())continue;
            level.setBlock(pos,ChlorellaRegistry.BLOCK.get().defaultBlockState(),2);placed++;
            for(var direction:Direction.Plane.HORIZONTAL){var next=pos.relative(direction);if(Math.abs(next.getX()-surface.getX())<=2&&Math.abs(next.getZ()-surface.getZ())<=2&&!visited.contains(next)&&level.hasChunk(next.getX()>>4,next.getZ()>>4))frontier.add(next);}
        }
        return placed>0;
    }
}
