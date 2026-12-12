package io.github.astelev.around_planet.mixin;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Water-plant bonemeal uses a separate path without the normal BonemealEvent. */
@Mixin(BoneMealItem.class)
public abstract class VacuumWaterPlantMixin {
    @Inject(method="growWaterPlant",at=@At("HEAD"),cancellable=true)
    private static void around_planet$oxygen(ItemStack stack,Level level,BlockPos pos,Direction face,CallbackInfoReturnable<Boolean> cir){if(level instanceof ServerLevel server&&io.github.astelev.around_planet.lifesupport.VacuumPlantGrowth.blocked(server,pos))cir.setReturnValue(false);}
}
