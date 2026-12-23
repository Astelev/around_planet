package io.github.astelev.around_planet.mixin;

import io.github.astelev.around_planet.gas.PressureTankBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Declare a fluid-only supported inventory; Pondus retains all fluid mass coefficients. */
@Pseudo @Mixin(targets="org.fractalinteractive.ci.pondus_inventory_fi.mass.ModdedInventoryHelper",remap=false)
public abstract class PondusPressureInventoryMixin {
 @Inject(method="isModdedInventory",at=@At("HEAD"),cancellable=true)
 private static void around_planet$recognize(BlockEntity be,CallbackInfoReturnable<Boolean> ci){if(be instanceof PressureTankBlockEntity||io.github.astelev.around_planet.compat.PondusMassCompatibility.fluidVessel(be))ci.setReturnValue(true);}
 @Inject(method="getItems",at=@At("HEAD"),cancellable=true)
 private static void around_planet$noItems(BlockEntity be,CallbackInfoReturnable<java.util.List<ItemStack>> ci){if(be instanceof PressureTankBlockEntity||io.github.astelev.around_planet.compat.PondusMassCompatibility.fluidVessel(be))ci.setReturnValue(java.util.List.of());}
}
