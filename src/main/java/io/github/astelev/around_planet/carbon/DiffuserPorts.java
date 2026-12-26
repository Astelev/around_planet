package io.github.astelev.around_planet.carbon;

import io.github.astelev.around_planet.compat.petrochem.BreathingGases;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.*;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** South outputs the supply gas; other sides output CO2. Inputs are fluid-routed. */
public final class DiffuserPorts implements IFluidHandler {
  private final FluidTank oxygen, carbon;
  private final Consumer<FluidStack> remember;
  private final Map<Direction, IFluidHandler> sides = new EnumMap<>(Direction.class);

  public DiffuserPorts(FluidTank oxygen, FluidTank carbon) {
    this(oxygen, carbon, s -> {});
  }

  public DiffuserPorts(FluidTank oxygen, FluidTank carbon, Consumer<FluidStack> remember) {
    this.oxygen = oxygen;
    this.carbon = carbon;
    this.remember = remember;
    for (var side : Direction.values())
      sides.put(
          side,
          new IFluidHandler() {
            public int getTanks() {
              return 2;
            }

            public FluidStack getFluidInTank(int i) {
              return DiffuserPorts.this.getFluidInTank(i);
            }

            public int getTankCapacity(int i) {
              return DiffuserPorts.this.getTankCapacity(i);
            }

            public boolean isFluidValid(int i, FluidStack s) {
              return DiffuserPorts.this.isFluidValid(i, s);
            }

            public int fill(FluidStack s, FluidAction a) {
              return DiffuserPorts.this.fill(s, a);
            }

            public FluidStack drain(int n, FluidAction a) {
              var out = (side == Direction.SOUTH ? oxygen : carbon).drain(n, a);
              if (a.execute()) remember.accept(out);
              return out;
            }

            public FluidStack drain(FluidStack s, FluidAction a) {
              var out =
                  (side == Direction.SOUTH ? oxygen : carbon).drain(BreathingGases.canonical(s), a);
              if (a.execute()) remember.accept(out);
              return out;
            }
          });
  }

  public IFluidHandler side(Direction side) {
    return side == null ? this : sides.get(side);
  }

  private FluidTank tank(int i) {
    return i == 0 ? oxygen : i == 1 ? carbon : null;
  }

  public int getTanks() {
    return 2;
  }

  public FluidStack getFluidInTank(int i) {
    var t = tank(i);
    return t == null ? FluidStack.EMPTY : t.getFluid();
  }

  public int getTankCapacity(int i) {
    var t = tank(i);
    return t == null ? 0 : t.getCapacity();
  }

  public boolean isFluidValid(int i, FluidStack s) {
    var t = tank(i);
    return t != null && t.isFluidValid(BreathingGases.canonical(s));
  }

  public int fill(FluidStack s, FluidAction a) {
    var gas = BreathingGases.canonical(s);
    if (oxygen.isFluidValid(gas)) {
      int n = oxygen.fill(gas, a);
      if (a.execute() && n > 0) remember.accept(gas);
      return n;
    }
    return carbon.fill(s, a);
  }

  public FluidStack drain(FluidStack s, FluidAction a) {
    var out =
        carbon.isFluidValid(s) ? carbon.drain(s, a) : oxygen.drain(BreathingGases.canonical(s), a);
    if (a.execute()) remember.accept(out);
    return out;
  }

  public FluidStack drain(int n, FluidAction a) {
    var out = oxygen.drain(n, a);
    if (out.isEmpty()) out = carbon.drain(n, a);
    if (a.execute()) remember.accept(out);
    return out;
  }
}
