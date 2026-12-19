package io.github.astelev.around_planet.compat;

import io.github.astelev.around_planet.thermal.*;
import net.minecraft.nbt.CompoundTag;

/**
 * CN heat is a per-tick power index. Charge a finite reservoir before allocating surplus to shafts.
 */
public final class CreateNuclearThermalState implements ThermalContact {
  private volatile double temperature = 23, capacity = 20;
  private long suppliedTick = Long.MIN_VALUE;

  public double value() {
    return temperature;
  }

  public double capacity() {
    return capacity;
  }

  public boolean foreign() {
    return true;
  }

  public void set(double value) {
    if (Double.isFinite(value)) temperature = Math.clamp(value, -272.15, 10000000);
  }

  public void capacity(double size) {
    synchronized (ThermalNetworks.class) {
      double next = ThermalConfig.CN_CAPACITY.get() * Math.max(1, size);
      if (next != capacity) {
        temperature = 23 + (temperature - 23) * capacity / next;
        capacity = next;
      }
    }
  }

  public record Output(int heat, int temperatureHeat, double supplied, double generated) {}

  public Output generate(int raw, int danger, long tick, double size) {
    synchronized (ThermalNetworks.class) {
      capacity(size);
      danger = Math.max(1, danger);
      raw = Math.max(0, raw);
      double scale = (ThermalConfig.CN_TEMPERATURE.get() - 23) / danger,
          target = 23 + raw * scale,
          power = (double) raw / danger * ThermalConfig.CN_POWER.get() * Math.max(1, size),
          charge = 0;
      if (tick != suppliedTick) {
        suppliedTick = tick;
        charge = Math.min(power, Math.max(0, (target - temperature) * capacity));
        temperature += charge / capacity;
      }
      // Repeated native calls in a world tick must not allocate the same power twice.
      else power = 0;
      int output =
          power > 0 ? (int) Math.min(raw, Math.floor(raw * Math.max(0, 1 - charge / power))) : 0;
      int shown =
          (int) Math.clamp(Math.floor(Math.max(0, temperature - 23) / scale), 0, Integer.MAX_VALUE);
      return new Output(Math.min(output, shown), shown, charge, power);
    }
  }

  public void save(CompoundTag tag) {
    tag.putDouble("AroundPlanetHeat", temperature);
    tag.putDouble("AroundPlanetHeatCapacity", capacity);
    tag.putLong("AroundPlanetHeatTick", suppliedTick);
  }

  public void load(CompoundTag tag) {
    double cap = tag.getDouble("AroundPlanetHeatCapacity");
    capacity = Double.isFinite(cap) && cap >= 1 ? cap : 20;
    set(tag.contains("AroundPlanetHeat") ? tag.getDouble("AroundPlanetHeat") : 23);
    suppliedTick =
        tag.contains("AroundPlanetHeatTick") ? tag.getLong("AroundPlanetHeatTick") : Long.MIN_VALUE;
  }
}
