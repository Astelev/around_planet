package io.github.astelev.around_planet.carbon;

import io.github.astelev.around_planet.PlanetConfig;
import java.util.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Explicit IDs override tags; the first matching tag wins. Age and light are sampled from live states. */
public final class PlantWeights {
    private record Tagged(TagKey<Block> tag,double units){}
    private static List<? extends String> configuration;
    private static final Map<ResourceLocation,Double> BLOCKS=new HashMap<>();
    private static final List<Tagged> TAGS=new ArrayList<>();
    public static boolean valid(Object value){if(!(value instanceof String entry))return false;int split=entry.lastIndexOf('=');if(split<1)return false;String id=entry.substring(0,split).trim();try{double units=Double.parseDouble(entry.substring(split+1).trim());return ResourceLocation.tryParse(id.startsWith("#")?id.substring(1):id)!=null&&Double.isFinite(units)&&units>=0&&units<=1000;}catch(NumberFormatException e){return false;}}
    public static double units(BlockState state){
        if(state.isAir())return 0;
        var entries=PlanetConfig.PHOTO_PLANTS.get();if(entries!=configuration){configuration=entries;BLOCKS.clear();TAGS.clear();for(var entry:entries){int split=entry.lastIndexOf('=');String id=entry.substring(0,split).trim();double units=Double.parseDouble(entry.substring(split+1).trim());if(id.startsWith("#"))TAGS.add(new Tagged(TagKey.create(Registries.BLOCK,ResourceLocation.parse(id.substring(1))),units));else BLOCKS.put(ResourceLocation.parse(id),units);}}
        Double base=BLOCKS.get(BuiltInRegistries.BLOCK.getKey(state.getBlock()));if(base==null)for(var tagged:TAGS)if(state.is(tagged.tag)){base=tagged.units;break;}
        if(base==null||base<=0)return 0;
        if(state.getBlock() instanceof CropBlock crop)return base*(.25+.75*crop.getAge(state)/(double)crop.getMaxAge());
        return base;
    }
    private PlantWeights(){}
}
