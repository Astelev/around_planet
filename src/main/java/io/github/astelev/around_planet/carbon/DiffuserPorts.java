package io.github.astelev.around_planet.carbon;

import java.util.*;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.*;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** Independent, stable source fluids: south outputs oxygen, every other side outputs CO2. Inputs are fluid-routed. */
public final class DiffuserPorts implements IFluidHandler {
    private final FluidTank oxygen,carbon;
    private final Map<Direction,IFluidHandler> sides=new EnumMap<>(Direction.class);
    public DiffuserPorts(FluidTank oxygen,FluidTank carbon){this.oxygen=oxygen;this.carbon=carbon;for(var side:Direction.values())sides.put(side,new IFluidHandler(){
        public int getTanks(){return 2;}public FluidStack getFluidInTank(int i){return DiffuserPorts.this.getFluidInTank(i);}public int getTankCapacity(int i){return DiffuserPorts.this.getTankCapacity(i);}public boolean isFluidValid(int i,FluidStack s){return DiffuserPorts.this.isFluidValid(i,s);}public int fill(FluidStack s,FluidAction a){return DiffuserPorts.this.fill(s,a);}
        public FluidStack drain(int n,FluidAction a){return (side==Direction.SOUTH?oxygen:carbon).drain(n,a);}public FluidStack drain(FluidStack s,FluidAction a){return (side==Direction.SOUTH?oxygen:carbon).drain(s,a);}
    });}
    public IFluidHandler side(Direction side){return side==null?this:sides.get(side);}
    private FluidTank tank(int i){return i==0?oxygen:i==1?carbon:null;}
    public int getTanks(){return 2;}public FluidStack getFluidInTank(int i){var t=tank(i);return t==null?FluidStack.EMPTY:t.getFluid();}public int getTankCapacity(int i){var t=tank(i);return t==null?0:t.getCapacity();}public boolean isFluidValid(int i,FluidStack s){var t=tank(i);return t!=null&&t.isFluidValid(s);}
    public int fill(FluidStack s,FluidAction a){if(oxygen.isFluidValid(s))return oxygen.fill(s,a);return carbon.fill(s,a);}
    public FluidStack drain(FluidStack s,FluidAction a){return carbon.isFluidValid(s)?carbon.drain(s,a):oxygen.drain(s,a);}
    public FluidStack drain(int n,FluidAction a){var out=oxygen.drain(n,a);return out.isEmpty()?carbon.drain(n,a):out;}
}
