package io.github.astelev.around_planet.fuel;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.minecraft.core.Direction;
import io.github.astelev.around_planet.compat.petrochem.BreathingGases;

/** Three-tank inventory with independent sided gas outputs and native water input. */
public final class ElectrolyzerGasHandler implements IFluidHandler {
  private final IFluidHandler nativeHandler;
  private final FluidTank hydrogen;
  private final IFluidHandler hydrogenPort,oxygenPort;
  private final java.util.Map<Direction,IFluidHandler> ports=new java.util.EnumMap<>(Direction.class);
  public ElectrolyzerGasHandler(IFluidHandler nativeHandler,FluidTank hydrogen,java.util.function.Supplier<Direction> hydrogenSide){
    this.nativeHandler=nativeHandler;this.hydrogen=hydrogen;
    oxygenPort=new IFluidHandler(){
      public int getTanks(){return nativeHandler.getTanks();}
      public FluidStack getFluidInTank(int i){return nativeHandler.getFluidInTank(i);}
      public int getTankCapacity(int i){return nativeHandler.getTankCapacity(i);}
      public boolean isFluidValid(int i,FluidStack s){return nativeHandler.isFluidValid(i,s);}
      public int fill(FluidStack s,FluidAction a){return nativeHandler.fill(s,a);}
      public FluidStack drain(int n,FluidAction a){return nativeHandler.drain(n,a);}
      public FluidStack drain(FluidStack s,FluidAction a){return drainOxygen(s,a);}
    };
    hydrogenPort=new IFluidHandler(){
      public int getTanks(){return 2;}
      public FluidStack getFluidInTank(int tank){return tank==0?nativeHandler.getFluidInTank(0):hydrogen.getFluid();}
      public int getTankCapacity(int tank){return tank==0?nativeHandler.getTankCapacity(0):hydrogen.getCapacity();}
      public boolean isFluidValid(int tank,FluidStack stack){return tank==0&&nativeHandler.isFluidValid(0,stack);}
      public int fill(FluidStack stack,FluidAction action){return nativeHandler.fill(stack,action);}
      public FluidStack drain(FluidStack stack,FluidAction action){return hydrogen.drain(BreathingGases.canonical(stack),action);}
      public FluidStack drain(int amount,FluidAction action){return hydrogen.drain(amount,action);}
    };
    // Keep side adapters live across wrench rotation, including already cached capabilities.
    for(var side:Direction.values())ports.put(side,new IFluidHandler(){
      private IFluidHandler current(){return side==hydrogenSide.get()?hydrogenPort:oxygenPort;}
      public int getTanks(){return current().getTanks();}
      public FluidStack getFluidInTank(int tank){return current().getFluidInTank(tank);}
      public int getTankCapacity(int tank){return current().getTankCapacity(tank);}
      public boolean isFluidValid(int tank,FluidStack stack){return current().isFluidValid(tank,stack);}
      public int fill(FluidStack stack,FluidAction action){return current().fill(stack,action);}
      public FluidStack drain(FluidStack stack,FluidAction action){return current().drain(stack,action);}
      public FluidStack drain(int amount,FluidAction action){return current().drain(amount,action);}
    });
  }
  /** Separate stable source fluids for pipe discovery; never alternate during SIMULATE. */
  public IFluidHandler port(Direction side){return side==null?this:ports.get(side);}
  public int getTanks(){return nativeHandler.getTanks()+1;}
  private boolean gas(int tank){return tank==nativeHandler.getTanks();}
  public FluidStack getFluidInTank(int tank){return gas(tank)?hydrogen.getFluid():nativeHandler.getFluidInTank(tank);}
  public int getTankCapacity(int tank){return gas(tank)?hydrogen.getCapacity():nativeHandler.getTankCapacity(tank);}
  public boolean isFluidValid(int tank,FluidStack stack){return !gas(tank)&&nativeHandler.isFluidValid(tank,stack);}
  public int fill(FluidStack stack,FluidAction action){return nativeHandler.fill(stack,action);}
  public FluidStack drain(FluidStack stack,FluidAction action){var gas=BreathingGases.canonical(stack);return FluidStack.isSameFluidSameComponents(gas,hydrogen.getFluid())?hydrogen.drain(gas,action):drainOxygen(gas,action);}
  public FluidStack drain(int amount,FluidAction action){var oxygen=nativeHandler.drain(amount,action);return oxygen.isEmpty()?hydrogen.drain(amount,action):oxygen;}
  private FluidStack drainOxygen(FluidStack stack,FluidAction action){var gas=BreathingGases.canonical(stack);return FluidStack.isSameFluidSameComponents(gas,nativeHandler.getFluidInTank(1))?nativeHandler.drain(gas.getAmount(),action):nativeHandler.drain(gas,action);}

}
