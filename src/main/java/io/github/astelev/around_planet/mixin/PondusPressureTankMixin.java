package io.github.astelev.around_planet.mixin;

import io.github.astelev.around_planet.gas.PressureTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reuse Pondus' own mass calculation/distribution for the new Create-compatible container. */
@Pseudo @Mixin(targets="org.fractalinteractive.ci.pondus_inventory_fi.mass.CreateMultiblockHelper",remap=false)
public abstract class PondusPressureTankMixin {
 @Inject(method="isCreateMultiblock",at=@At("HEAD"),cancellable=true)
 private static void around_planet$recognize(BlockEntity be,CallbackInfoReturnable<Boolean> ci){if(be instanceof PressureTankBlockEntity||io.github.astelev.around_planet.compat.PondusMassCompatibility.fluidVessel(be))ci.setReturnValue(true);}
 @Inject(method="getController",at=@At("HEAD"),cancellable=true)
 private static void around_planet$controller(BlockEntity be,CallbackInfoReturnable<BlockEntity> ci){if(be instanceof PressureTankBlockEntity tank)ci.setReturnValue(tank.getControllerBE());}
 @Inject(method="getBlockCount",at=@At("HEAD"),cancellable=true)
 private static void around_planet$count(BlockEntity be,CallbackInfoReturnable<Integer> ci){if(be instanceof PressureTankBlockEntity tank)ci.setReturnValue(tank.getWidth()*tank.getWidth()*tank.getHeight());}
 @Inject(method="getAllPositions",at=@At("HEAD"),cancellable=true)
 private static void around_planet$positions(BlockEntity be,CallbackInfoReturnable<java.util.List<BlockPos>> ci){if(be instanceof PressureTankBlockEntity tank)ci.setReturnValue(tank.memberPositions());}
}
