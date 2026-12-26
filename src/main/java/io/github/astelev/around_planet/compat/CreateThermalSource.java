package io.github.astelev.around_planet.compat;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
/** Same boiler-heater integration and scale as the gas conversion tank. */
public final class CreateThermalSource {
 public static double heat(Level level,BlockPos p,BlockState s){float h=BoilerHeater.findHeat(level,p,s);if(h==BoilerHeater.NO_HEAT&&s.hasProperty(BlazeBurnerBlock.HEAT_LEVEL))h=BoilerHeater.BLAZE_BURNER.getHeat(level,p,s);return h>=BoilerHeater.PASSIVE_HEAT?(h==0?.125:h):0;}
 private CreateThermalSource(){}
}
