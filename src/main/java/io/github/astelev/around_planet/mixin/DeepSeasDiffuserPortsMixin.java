package io.github.astelev.around_planet.mixin;

import com.maxenonyme.createsubmarine.submarine.block.entity.OxygeneDiffuserBlockEntity;
import io.github.astelev.around_planet.carbon.CarbonCycle;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="com.maxenonyme.createsubmarine.CreateSubmarine",remap=false)
public abstract class DeepSeasDiffuserPortsMixin {
    @Inject(method="lambda$registerCapabilities$94",at=@At("RETURN"),cancellable=true)
    private static void around_planet$ports(OxygeneDiffuserBlockEntity source,Direction side,CallbackInfoReturnable<IFluidHandler> cir){cir.setReturnValue(((CarbonCycle)source).around_planet$carbon().ports.side(side));}
}
