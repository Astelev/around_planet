package io.github.astelev.around_planet.mixin;

import io.github.astelev.around_planet.precision.ThresholdPrecision;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Pseudo
@Mixin(targets="com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchScreen",remap=false)
public abstract class ThresholdPrecisionScreenMixin {
    @Shadow private ThresholdSwitchBlockEntity blockEntity;
    @Unique private boolean around_planet$fluidPrecision(){return ((ThresholdPrecision)blockEntity).around_planet$precise()&&blockEntity.getTypeOfCurrentTarget()==ThresholdSwitchBlockEntity.ThresholdType.FLUID;}
    @Inject(method="getValueStep",at=@At("HEAD"),cancellable=true)
    private void around_planet$step(CallbackInfoReturnable<Integer> cir){if(around_planet$fluidPrecision())cir.setReturnValue(1);}
    @ModifyConstant(method="renderWindow",constant=@Constant(intValue=1000))
    private int around_planet$displayScale(int scale){return around_planet$fluidPrecision()?1:scale;}
}
