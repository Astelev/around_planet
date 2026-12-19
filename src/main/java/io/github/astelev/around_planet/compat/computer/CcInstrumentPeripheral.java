package io.github.astelev.around_planet.compat.computer;

import dan200.computercraft.api.lua.*;
import dan200.computercraft.api.peripheral.IPeripheral;
import io.github.astelev.around_planet.gas.TankGaugeBlockEntity;
import java.util.Map;

public final class CcInstrumentPeripheral implements IPeripheral {
  private final GaugeControl control;

  public CcInstrumentPeripheral(TankGaugeBlockEntity machine) {
    control = new GaugeControl(machine);
  }

  @Override
  public String getType() {
    return control.type();
  }

  @Override
  public Object getTarget() {
    return control.machine;
  }

  @Override
  public boolean equals(IPeripheral other) {
    return other instanceof CcInstrumentPeripheral p && p.control.machine == control.machine;
  }

  @LuaFunction(mainThread = true)
  public Map<String, Object> getState() throws LuaException {
    try {
      return control.state();
    } catch (IllegalArgumentException | IllegalStateException ex) {
      throw new LuaException(ex.getMessage());
    }
  }

  @LuaFunction(mainThread = true)
  public Map<String, Object> getSettings() throws LuaException {
    try {
      return control.settings();
    } catch (IllegalArgumentException | IllegalStateException ex) {
      throw new LuaException(ex.getMessage());
    }
  }

  @LuaFunction(mainThread = true)
  public double getReading() throws LuaException {
    try {
      return control.reading();
    } catch (IllegalArgumentException | IllegalStateException ex) {
      throw new LuaException(ex.getMessage());
    }
  }

  @LuaFunction(mainThread = true)
  public boolean setRange(double zero, double full) throws LuaException {
    try {
      return control.setRange(zero, full);
    } catch (IllegalArgumentException | IllegalStateException ex) {
      throw new LuaException(ex.getMessage());
    }
  }

  @LuaFunction(mainThread = true)
  public boolean setThreshold(double value, boolean below) throws LuaException {
    try {
      return control.setThreshold(value, below);
    } catch (IllegalArgumentException | IllegalStateException ex) {
      throw new LuaException(ex.getMessage());
    }
  }
}
