package io.github.astelev.around_planet.compat.computer;

import com.rieno.gadgetsandgizmos.lib.script.*;
import io.github.astelev.around_planet.gas.TankGaugeBlockEntity;
import java.util.Map;

public final class GadgetsInstrumentPeripheral extends ScriptBlockPeripheral<TankGaugeBlockEntity> {
  private final GaugeControl control;

  public GadgetsInstrumentPeripheral(TankGaugeBlockEntity machine) {
    super(machine, new GaugeControl(machine).type());
    control = new GaugeControl(machine);
  }

  @ScriptFunctionBinding(mainThread = true)
  @ScriptMethodDoc(
      name = "getState",
      signature = "getState(): table",
      description = "Read or configure this instrument using its validated server-side settings")
  public Map<String, Object> getState() {
    try {
      return control.state();
    } catch (IllegalArgumentException | IllegalStateException ex) {
      throw new ScriptException(ex.getMessage());
    }
  }

  @ScriptFunctionBinding(mainThread = true)
  @ScriptMethodDoc(
      name = "getSettings",
      signature = "getSettings(): table",
      description = "Read or configure this instrument using its validated server-side settings")
  public Map<String, Object> getSettings() {
    try {
      return control.settings();
    } catch (IllegalArgumentException | IllegalStateException ex) {
      throw new ScriptException(ex.getMessage());
    }
  }

  @ScriptFunctionBinding(mainThread = true)
  @ScriptMethodDoc(
      name = "getReading",
      signature = "getReading(): number",
      description = "Read or configure this instrument using its validated server-side settings")
  public double getReading() {
    try {
      return control.reading();
    } catch (IllegalArgumentException | IllegalStateException ex) {
      throw new ScriptException(ex.getMessage());
    }
  }

  @ScriptFunctionBinding(mainThread = true)
  @ScriptMethodDoc(
      name = "setRange",
      signature = "setRange(zero: number, full: number): boolean",
      description = "Read or configure this instrument using its validated server-side settings")
  public boolean setRange(double zero, double full) {
    try {
      return control.setRange(zero, full);
    } catch (IllegalArgumentException | IllegalStateException ex) {
      throw new ScriptException(ex.getMessage());
    }
  }

  @ScriptFunctionBinding(mainThread = true)
  @ScriptMethodDoc(
      name = "setThreshold",
      signature = "setThreshold(value: number, below: boolean): boolean",
      description = "Read or configure this instrument using its validated server-side settings")
  public boolean setThreshold(double value, boolean below) {
    try {
      return control.setThreshold(value, below);
    } catch (IllegalArgumentException | IllegalStateException ex) {
      throw new ScriptException(ex.getMessage());
    }
  }
}
