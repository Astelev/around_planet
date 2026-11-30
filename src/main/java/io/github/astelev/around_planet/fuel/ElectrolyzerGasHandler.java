package io.github.astelev.around_planet.fuel;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** Retain native water/oxygen routing and append a drain-only hydrogen tank. */
public record ElectrolyzerGasHandler(IFluidHandler nativeHandler, FluidTank hydrogen)
    implements IFluidHandler {
  public int getTanks(){return nativeHandler.getTanks()+1;}
  private boolean gas(int tank){return tank==nativeHandler.getTanks();}
  public FluidStack getFluidInTank(int tank){return gas(tank)?hydrogen.getFluid():nativeHandler.getFluidInTank(tank);}
  public int getTankCapacity(int tank){return gas(tank)?hydrogen.getCapacity():nativeHandler.getTankCapacity(tank);}
  public boolean isFluidValid(int tank,FluidStack stack){return !gas(tank)&&nativeHandler.isFluidValid(tank,stack);}
  public int fill(FluidStack stack,FluidAction action){return nativeHandler.fill(stack,action);}
  public FluidStack drain(FluidStack stack,FluidAction action){return FluidStack.isSameFluidSameComponents(stack,hydrogen.getFluid())?hydrogen.drain(stack,action):nativeHandler.drain(stack,action);}
  public FluidStack drain(int amount,FluidAction action){var oxygen=nativeHandler.drain(amount,action);return oxygen.isEmpty()?hydrogen.drain(amount,action):oxygen;}
}
