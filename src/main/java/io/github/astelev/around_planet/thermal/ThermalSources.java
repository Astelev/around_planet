package io.github.astelev.around_planet.thermal;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
public final class ThermalSources {
 public record Supply(double power,double target){}
 public static Supply supply(Level level,BlockPos p){if(!level.hasChunkAt(p))return new Supply(0,23);if(level.getBlockEntity(p) instanceof io.github.astelev.around_planet.nuclear.FuelRodBlockEntity rod)return rod.supply();double heat=heat(level,p);return new Supply(ThermalConfig.HEATER_POWER.get()*heat/2,23+Math.min(1,heat/2)*(ThermalConfig.MAX_TEMPERATURE.get()-23));}
 public static double cooling(BlockState s){return s.is(Blocks.BLUE_ICE)?83:s.is(Blocks.PACKED_ICE)?53:s.is(Blocks.ICE)||s.is(Blocks.FROSTED_ICE)?33:s.is(io.github.astelev.around_planet.mars.MarsRegistry.DRY_ICE.get())?101.5:0;}
 public static double heat(Level level,BlockPos p){if(!level.hasChunkAt(p))return 0;var state=level.getBlockState(p);if(level instanceof net.minecraft.server.level.ServerLevel server&&io.github.astelev.around_planet.lifesupport.VacuumBlocks.blocked(server,p,state))return 0;return net.neoforged.fml.ModList.get().isLoaded("create")?io.github.astelev.around_planet.compat.CreateThermalSource.heat(level,p,state):0;}
 public static double at(Level level,BlockPos p){if(!level.hasChunkAt(p))return ThermalMath.AMBIENT;if(level.getBlockState(p).is(ThermalRegistry.CONDUCTOR.get()))return ThermalNetworks.temperature(level,p);return Math.min(ThermalConfig.MAX_TEMPERATURE.get(),ThermalMath.source(heat(level,p),cooling(level.getBlockState(p))));}
 private ThermalSources(){}
}
