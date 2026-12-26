package io.github.astelev.around_planet.suit;

import io.github.astelev.around_planet.PlanetConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

/** A torso seal is mandatory; optional equipment is explicitly allowed by server configuration. */
public final class SpacesuitChest {
    public static boolean allowed(ItemStack stack){
        if(stack.isEmpty())return false;
        if(stack.is(SpacesuitRegistry.CHEST.get()))return true;
        if(!PlanetConfig.SPEC.isLoaded())return false;
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        for(var entry:PlanetConfig.SPACESUIT_CHEST_REPLACEMENTS.get()){
            if(entry.startsWith("#")){if(stack.is(TagKey.create(Registries.ITEM,ResourceLocation.parse(entry.substring(1)))))return true;}
            else if(id.equals(ResourceLocation.parse(entry)))return true;
        }
        return false;
    }
    private SpacesuitChest(){}
}
