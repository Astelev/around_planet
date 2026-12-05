package io.github.astelev.around_planet.carbon;

import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.lifesupport.VacuumBlocks;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import java.util.*;

public final class MachineOxygenRules {
    private record Tagged(TagKey<Block> tag,int rate){}
    private static List<? extends String> configuration;
    private static final Map<ResourceLocation,Integer> RATES=new HashMap<>();
    private static final List<Tagged> TAGS=new ArrayList<>();
    public static boolean valid(Object value){if(!(value instanceof String entry))return false;int split=entry.lastIndexOf('=');if(split<1)return false;String id=entry.substring(0,split).trim();try{int n=Integer.parseInt(entry.substring(split+1).trim());return ResourceLocation.tryParse(id.startsWith("#")?id.substring(1):id)!=null&&n>=0&&n<=10000;}catch(NumberFormatException e){return false;}}
    public static int rate(BlockState state){
        if(!VacuumBlocks.requiresOxygen(state))return 0;
        var entries=PlanetConfig.MACHINE_OXYGEN_RATES.get();if(entries!=configuration){configuration=entries;RATES.clear();TAGS.clear();for(var entry:entries){int split=entry.lastIndexOf('=');String id=entry.substring(0,split).trim();int n=Integer.parseInt(entry.substring(split+1).trim());if(id.startsWith("#"))TAGS.add(new Tagged(TagKey.create(Registries.BLOCK,ResourceLocation.parse(id.substring(1))),n));else RATES.put(ResourceLocation.parse(id),n);}}
        var explicit=RATES.get(BuiltInRegistries.BLOCK.getKey(state.getBlock()));if(explicit!=null)return explicit;for(var tagged:TAGS)if(state.is(tagged.tag))return tagged.rate;
        return PlanetConfig.MACHINE_OXYGEN_RATE.get();
    }
    public static boolean active(ServerLevel level,BlockPos pos,BlockState state){
        var be=level.getBlockEntity(pos);
        if(be instanceof OxygenMachineActivity activity)return activity.around_planet$usingOxygen();
        if(state.getBlock() instanceof BaseFireBlock)return true;
        if(state.hasProperty(BlockStateProperties.LIT))return state.getValue(BlockStateProperties.LIT);
        for(var property:state.getProperties()){
            if(property.getName().equals("blaze")||property.getName().equals("heat_level"))return !serialized(state,property).equals("none");
            if(property instanceof BooleanProperty flag&&(flag.getName().equals("active")||flag.getName().equals("running")||flag.getName().equals("powered")))return state.getValue(flag);
        }
        return be!=null&&net.neoforged.fml.ModList.get().isLoaded("create")&&io.github.astelev.around_planet.compat.VacuumCreateMachines.working(be);
    }
    private static <T extends Comparable<T>> String serialized(BlockState state,Property<T> p){return p.getName(state.getValue(p));}
    private MachineOxygenRules(){}
}
