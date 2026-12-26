package io.github.astelev.around_planet.compat.computer;

import io.github.astelev.around_planet.gas.*;
import java.util.*;

/** Shared, validated server-side API for both computer backends. */
public final class GaugeControl {
  public final TankGaugeBlockEntity machine;

  public GaugeControl(TankGaugeBlockEntity machine) {
    this.machine = machine;
  }

  public String type() {
    return "around_planet_" + machine.kind().id;
  }

  private void check() {
    var level = machine.getLevel();
    if (level == null || level.isClientSide || machine.isRemoved())
      throw new IllegalStateException("Instrument is no longer available");
    if (!level.getServer().isSameThread())
      throw new IllegalStateException("Instrument calls require the server thread");
    if (!level.hasChunkAt(machine.getBlockPos())
        || level.getBlockEntity(machine.getBlockPos()) != machine)
      throw new IllegalStateException("Instrument is no longer available");
  }

  public Map<String, Object> settings() {
    check();
    var result = new LinkedHashMap<String, Object>();
    result.put("kind", machine.kind().id);
    if (machine.kind() == GaugeKind.DOSIMETER) {
      result.put("zero", machine.rangeZero);
      result.put("full", machine.rangeFull);
    } else {
      result.put("threshold", machine.threshold);
      result.put("below", machine.below);
    }
    return result;
  }

  public Map<String, Object> state() {
    check();
    machine.sample();
    var result = new LinkedHashMap<String, Object>(settings());
    result.put("reading", machine.reading);
    result.put("valid", machine.valid);
    result.put("unit", machine.unit());
    result.put("signal", machine.signal());
    return result;
  }

  public double reading() {
    return ((Number) state().get("reading")).doubleValue();
  }

  public boolean setRange(double zero, double full) {
    check();
    if (machine.kind() != GaugeKind.DOSIMETER)
      throw new IllegalArgumentException("This instrument uses setThreshold, not setRange");
    if (!GaugeKind.validRange(zero, full))
      throw new IllegalArgumentException(
          "Range endpoints must be finite, distinct and between 0 and 1e30 Bq");
    return machine.configureRange(zero, full);
  }

  public boolean setThreshold(double value, boolean below) {
    check();
    if (machine.kind() == GaugeKind.DOSIMETER)
      throw new IllegalArgumentException("Dosimeter uses setRange");
    if (!machine.kind().valid(value))
      throw new IllegalArgumentException("Threshold outside instrument range");
    return machine.configure(value, below);
  }
}
