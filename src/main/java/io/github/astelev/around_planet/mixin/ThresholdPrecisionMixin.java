package io.github.astelev.around_planet.mixin;

import io.github.astelev.around_planet.precision.ThresholdPrecision;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Pseudo
@Mixin(targets="com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity",remap=false)
public abstract class ThresholdPrecisionMixin implements ThresholdPrecision {
    @Unique private boolean around_planet$precision;
    public boolean around_planet$precise(){return around_planet$precision;}
    public void around_planet$precise(boolean value){around_planet$precision=value;}
    @Inject(method="writeCommon",at=@At("RETURN"))
    private void around_planet$save(CompoundTag n,CallbackInfo ci){n.putBoolean(ThresholdPrecision.KEY,around_planet$precision);}
    @Inject(method="read",at=@At("RETURN"))
    private void around_planet$read(CompoundTag n,HolderLookup.Provider r,boolean packet,CallbackInfo ci){around_planet$precision=n.getBoolean(ThresholdPrecision.KEY);}
    @Inject(method="format",at=@At("HEAD"),cancellable=true)
    private void around_planet$millibuckets(int amount,boolean stacks,CallbackInfoReturnable<MutableComponent> cir){
        if(around_planet$precision&&((ThresholdSwitchBlockEntity)(Object)this).getTypeOfCurrentTarget()==ThresholdSwitchBlockEntity.ThresholdType.FLUID)
            cir.setReturnValue(Component.translatable("around_planet.threshold.amount",amount));
    }
}
