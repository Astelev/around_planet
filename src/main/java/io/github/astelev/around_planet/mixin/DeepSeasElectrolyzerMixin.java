package io.github.astelev.around_planet.mixin;

import io.github.astelev.around_planet.PlanetConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import io.github.astelev.around_planet.fuel.*;
import io.github.astelev.around_planet.compat.petrochem.BreathingGases;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** Change both output capacity guard and actual output, leaving input and FE per cycle native. */
@Pseudo
@Mixin(
    targets = "com.maxenonyme.createsubmarine.submarine.block.entity.ElectrolyzerBlockEntity",
    remap = false)
public abstract class DeepSeasElectrolyzerMixin implements HydrogenOutput {
  @Shadow @Final @Mutable public IFluidHandler combinedFluidHandler;
  @Shadow @Final public FluidTank oxygenTank;
  @Unique private FluidTank around_planet$gas;
  @Override public FluidTank around_planet$hydrogen(){return around_planet$gas;}

  @Inject(method="<init>",at=@At("RETURN"))
  private void around_planet$gasTank(CallbackInfo ci){
    var owner=(net.minecraft.world.level.block.entity.BlockEntity)(Object)this;
    around_planet$gas=new FluidTank(8000, BreathingGases::hydrogen){
      @Override protected void onContentsChanged(){owner.setChanged();}
    };
    oxygenTank.setValidator(BreathingGases::oxygen);
    combinedFluidHandler=new ElectrolyzerGasHandler(combinedFluidHandler,around_planet$gas,()->owner.getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING).getCounterClockWise());
  }

  @Inject(method="tick",at=@At("HEAD"))
  private void around_planet$migrateGas(CallbackInfo ci){BreathingGases.migrate(around_planet$gas);BreathingGases.migrate(oxygenTank);}

  // This is the native input guard, after alternator generation and before any consumption.
  @Redirect(method="tick",at=@At(value="INVOKE",target="Lnet/neoforged/neoforge/fluids/capability/templates/FluidTank;getFluidAmount()I",ordinal=0))
  private int around_planet$requireBothOutputs(FluidTank tank){
    if(PlanetConfig.ELECTROLYZER_HYDROGEN.get()&&around_planet$gas.getSpace()<20*PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.get())return 0;
    return tank.getFluidAmount();
  }

  @Redirect(method="tick",at=@At(value="INVOKE",target="Lnet/neoforged/neoforge/fluids/capability/templates/FluidTank;fill(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)I"))
  private int around_planet$pairedGas(FluidTank tank,FluidStack stack,IFluidHandler.FluidAction action){
    BreathingGases.migrate(tank);
    int made=tank.fill(BreathingGases.canonical(stack),action);
    if(PlanetConfig.ELECTROLYZER_HYDROGEN.get()&&made>0)around_planet$gas.fill(new FluidStack(BreathingGases.hydrogen(),made*2),action);
    return made;
  }

  @Inject(method="write",at=@At("RETURN"))
  private void around_planet$saveGas(CompoundTag n,HolderLookup.Provider r,boolean packet,CallbackInfo ci){n.put("AroundPlanetHydrogen",around_planet$gas.writeToNBT(r,new CompoundTag()));}
  @Inject(method="read",at=@At("RETURN"))
  private void around_planet$loadGas(CompoundTag n,HolderLookup.Provider r,boolean packet,CallbackInfo ci){around_planet$gas.readFromNBT(r,n.getCompound("AroundPlanetHydrogen"));BreathingGases.migrate(around_planet$gas);BreathingGases.migrate(oxygenTank);}
  @ModifyConstant(
      method = "tick",
      constant = {@Constant(intValue = 10, ordinal = 1), @Constant(intValue = 10, ordinal = 3)},
      require = 2)
  private int around_planet$oxygenYield(int original) {
    return original * PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.get();
  }
}
