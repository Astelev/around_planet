package io.github.astelev.around_planet.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.astelev.around_planet.fuel.ElectrolyzerGasHandler;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Use the side already supplied by the native capability registration provider. */
@Pseudo
@Mixin(targets="com.maxenonyme.createsubmarine.CreateSubmarine",remap=false)
public abstract class DeepSeasElectrolyzerPortsMixin {
  @ModifyExpressionValue(method="*",at=@At(value="FIELD",target="Lcom/maxenonyme/createsubmarine/submarine/block/entity/ElectrolyzerBlockEntity;combinedFluidHandler:Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;"),require=1)
  private static IFluidHandler around_planet$port(IFluidHandler handler,@Local(argsOnly=true) Direction side){
    return handler instanceof ElectrolyzerGasHandler gas?gas.port(side):handler;
  }
}
