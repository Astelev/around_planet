package io.github.astelev.around_planet.intake;
import io.github.astelev.around_planet.PlanetConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.*;
public final class AtmosphericGases {
 public static boolean valid(Object value){if(!(value instanceof String entry))return false;int n=entry.indexOf('=');return n>0&&ResourceLocation.tryParse(entry.substring(0,n).trim())!=null&&ResourceLocation.tryParse(entry.substring(n+1).trim())!=null;}
 public static Fluid gas(Level level){String dimension=level.dimension().location().toString();for(var entry:PlanetConfig.ATMOSPHERIC_GASES.get()){int n=entry.indexOf('=');if(entry.substring(0,n).trim().equals(dimension)){var key=ResourceLocation.parse(entry.substring(n+1).trim());return BuiltInRegistries.FLUID.containsKey(key)?io.github.astelev.around_planet.compat.petrochem.BreathingGases.canonical(new net.neoforged.neoforge.fluids.FluidStack(BuiltInRegistries.FLUID.get(key),1)).getFluid():Fluids.EMPTY;}}return Fluids.EMPTY;}
 private AtmosphericGases(){}
}
