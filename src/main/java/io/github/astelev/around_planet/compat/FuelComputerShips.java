package io.github.astelev.around_planet.compat;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import io.github.astelev.around_planet.fuel.*;
import io.github.astelev.around_planet.fuelcomputer.*;
import io.github.astelev.around_planet.propulsion.*;
import io.github.astelev.around_planet.solid.*;
import io.github.astelev.around_planet.thermal.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Read-only snapshot. Bounded by explicit links; never scans/loads chunks or drains a capability.
 */
public final class FuelComputerShips {
  private static String key(Fluid fluid) {
    return net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid).toString();
  }

  public static CompoundTag calculate(FuelComputerBlockEntity computer) {
    var level = computer.getLevel();
    if (!(Sable.HELPER.getContaining(level, computer.getBlockPos()) instanceof ServerSubLevel ship)
        || ship.isRemoved()
        || ship.getMassTracker().isInvalid()) return FuelComputerBlockEntity.status("no_ship");
    double wet = ship.getMassTracker().getMass();
    if (!Double.isFinite(wet) || wet <= 0) return FuelComputerBlockEntity.status("mass_error");
    if (computer.targets().isEmpty()) return FuelComputerBlockEntity.status("no_links");
    var sources = new LinkedHashMap<BlockPos, BlockEntity>();
    var motors = new ArrayList<PropulsionBlockEntity>();
    for (var p : computer.targets()) {
      if (!level.hasChunkAt(p) || level.getBlockEntity(p) == null)
        return FuelComputerBlockEntity.status("missing");
      var be = level.getBlockEntity(p);
      if (Sable.HELPER.getContaining(level, p) != ship)
        return FuelComputerBlockEntity.status("different_ship");
      if (be instanceof PropulsionBlockEntity motor) {
        if (!motor.liquidEngine()
            && motor.kind() != PropulsionRegistry.Kind.THERMAL
            && motor.kind() != PropulsionRegistry.Kind.SOLID)
          return FuelComputerBlockEntity.status("unsupported");
        motors.add(motor);
      }
      if (net.neoforged.fml.ModList.get().isLoaded("create")) be = FuelComputerTanks.controller(be);
      if (be == null || !level.hasChunkAt(be.getBlockPos()))
        return FuelComputerBlockEntity.status("missing");
      if (Sable.HELPER.getContaining(level, be.getBlockPos()) != ship)
        return FuelComputerBlockEntity.status("different_ship");
      sources.put(be.getBlockPos(), be);
    }
    if (motors.isEmpty()) return FuelComputerBlockEntity.status("no_engines");
    var heading = motors.getFirst().nominalDirection();
    if (motors.stream().anyMatch(e -> e.nominalDirection().dot(heading) < .999))
      return FuelComputerBlockEntity.status("directions");
    // Solid motor columns are physically constrained, unlike the explicitly selected fluid supply.
    var solidKeys = new IdentityHashMap<PropulsionBlockEntity, Map<String, Double>>();
    var claimedColumns = new HashSet<BlockPos>();
    for (var motor : motors)
      if (motor.kind() == PropulsionRegistry.Kind.SOLID) {
        var mixture = new LinkedHashMap<String, Double>();
        Direction axis =
            motor
                .getBlockState()
                .getValue(
                    net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING);
        var p = motor.getBlockPos();
        for (int i = 0; i <= SolidMotor.MAX_COLUMNS; i++) {
          p = p.relative(axis);
          if (!level.hasChunkAt(p)) return FuelComputerBlockEntity.status("missing");
          if (!(level.getBlockEntity(p) instanceof SolidColumnBlockEntity column)
              || column
                      .getBlockState()
                      .getValue(
                          net.minecraft.world.level.block.state.properties.BlockStateProperties
                              .AXIS)
                  != axis.getAxis()) break;
          if (i == SolidMotor.MAX_COLUMNS
              || Sable.HELPER.getContaining(level, p) != ship
              || !claimedColumns.add(p)) return FuelComputerBlockEntity.status("unsupported");
          sources.put(p.immutable(), column);
          mixture.put("solid:" + p.asLong(), column.fuel() * SolidMassBridge.kgPerPortion(column));
        }
        solidKeys.put(motor, mixture);
      }
    var supply = new TreeMap<String, Double>();
    var volumes = new TreeMap<String, Double>();
    var seenHandlers = Collections.newSetFromMap(new IdentityHashMap<IFluidHandler, Boolean>());
    int tanks = 0;
    for (var be : sources.values()) {
      if (be instanceof SolidColumnBlockEntity column) {
        supply.put(
            "solid:" + be.getBlockPos().asLong(),
            column.fuel() * SolidMassBridge.kgPerPortion(column));
        continue;
      }
      if (be instanceof PropulsionBlockEntity motor && motor.liquidEngine()) {
        add(
            supply,
            volumes,
            key(CryogenicFluids.HYDROGEN.get()),
            motor.rocket.fuel(),
            FuelMassBridge.kgPerMb(motor, false));
        add(
            supply,
            volumes,
            key(CryogenicFluids.OXYGEN.get()),
            motor.rocket.oxidizer(),
            FuelMassBridge.kgPerMb(motor, true));
        continue;
      }
      IFluidHandler handler = null;
      if (be instanceof PropulsionBlockEntity motor
          && motor.kind() == PropulsionRegistry.Kind.THERMAL) handler = motor.thermal.tank;
      else {
        handler = level.getCapability(Capabilities.FluidHandler.BLOCK, be.getBlockPos(), null);
        if (handler == null)
          for (var side : Direction.values()) {
            handler = level.getCapability(Capabilities.FluidHandler.BLOCK, be.getBlockPos(), side);
            if (handler != null) break;
          }
      }
      if (handler == null) {
        if (!(be instanceof PropulsionBlockEntity))
          return FuelComputerBlockEntity.status("unsupported");
        continue;
      }
      if (!seenHandlers.add(handler)) continue;
      tanks++;
      if (handler.getTanks() > 256) return FuelComputerBlockEntity.status("unsupported");
      for (int i = 0; i < handler.getTanks(); i++) {
        var fluid = handler.getFluidInTank(i);
        if (!fluid.isEmpty())
          add(
              supply,
              volumes,
              key(fluid.getFluid()),
              fluid.getAmount(),
              FuelMassBridge.storedKgPerMb(be, fluid.getFluid()));
      }
    }
    if (supply.size() > 256) return FuelComputerBlockEntity.status("unsupported");
    double fuelMass = supply.values().stream().mapToDouble(Double::doubleValue).sum();
    if (!Double.isFinite(fuelMass) || fuelMass >= wet)
      return FuelComputerBlockEntity.status("mass_error");
    var plans = new ArrayList<DeltaV.Engine>();
    for (var engine : motors)
      switch (engine.kind()) {
        case LIQUID, GIMBAL -> {
          String h = key(CryogenicFluids.HYDROGEN.get()), o = key(CryogenicFluids.OXYGEN.get());
          double densityH =
              supply.getOrDefault(h, 0d) / Math.max(1e-12, volumes.getOrDefault(h, 0d));
          double densityO =
              supply.getOrDefault(o, 0d) / Math.max(1e-12, volumes.getOrDefault(o, 0d));
          var mix = RocketFuelParameters.hydrolox();
          double ratio = mix.oxidizerToFuel() * mix.fuelKgPerMb() / mix.oxidizerKgPerMb();
          if (densityH > 0 && densityO > 0) {
            double fraction = densityH / (densityH + densityO * ratio);
            plans.add(
                new DeltaV.Engine(
                    engine.controlValue(),
                    mix.exhaustSpeed(),
                    Map.of(h, fraction, o, 1 - fraction),
                    false));
          }
        }
        case THERMAL -> {
          double speed =
              ThermalMath.exhaust(
                  computer.temperature(),
                  ThermalConfig.specificHeat(),
                  ThermalConfig.EFFICIENCY.get());
          double flow =
              engine.thermal.fixedThrust()
                  ? speed > 0
                      ? Math.min(ThermalMotor.maxFlow(), engine.thermal.targetThrust() / speed)
                      : 0
                  : engine.controlValue();
          plans.add(new DeltaV.Engine(flow, speed, Map.of(), true));
        }
        case SOLID -> {
          var mixture = solidKeys.get(engine);
          double total = mixture.values().stream().mapToDouble(Double::doubleValue).sum();
          // A single straight stack, including partial charges, burns at its native fixed flow.
          if (total > 0) {
            var fractions = new TreeMap<String, Double>();
            mixture.forEach(
                (key, mass) -> {
                  if (mass > 0) fractions.put(key, mass / total);
                });
            plans.add(
                new DeltaV.Engine(
                    SolidPropellant.FLOW, SolidPropellant.exhaustSpeed(), fractions, false));
          }
        }
        default -> {}
      }
    var result = DeltaV.calculate(wet, supply, plans);
    if (!Double.isFinite(result.dv())) return FuelComputerBlockEntity.status("mass_error");
    var report = FuelComputerBlockEntity.status("ready");
    report.putDouble("WetMass", wet);
    report.putDouble("FuelMass", fuelMass);
    report.putDouble("BurnedMass", result.burned());
    report.putDouble("FinalMass", result.remainingMass());
    report.putDouble("DeltaV", result.dv());
    report.putDouble("BurnSeconds", result.seconds());
    var requested = DeltaV.forDeltaV(wet, supply, plans, computer.requestedDeltaV());
    report.putDouble("RequestedDeltaV", computer.requestedDeltaV());
    report.putBoolean("RequestedReachable", requested.reachable());
    report.putDouble("RequestedBurnSeconds", requested.result().seconds());
    report.putDouble("RequestedBurnedMass", requested.result().burned());
    report.putDouble("RequestedEndMass", requested.result().remainingMass());
    report.putDouble("Hydrogen", volumes.getOrDefault(key(CryogenicFluids.HYDROGEN.get()), 0d));
    report.putDouble("Oxygen", volumes.getOrDefault(key(CryogenicFluids.OXYGEN.get()), 0d));
    report.putInt("Tanks", tanks);
    report.putInt("Engines", motors.size());
    return report;
  }

  private static void add(
      Map<String, Double> mass, Map<String, Double> volume, String key, double mb, double density) {
    if (mb > 0 && Double.isFinite(mb)) {
      // Volume is observable even when a mass configuration makes a fluid weightless.
      volume.merge(key, mb, Double::sum);
      if (density > 0 && Double.isFinite(density)) mass.merge(key, mb * density, Double::sum);
    }
  }

  private FuelComputerShips() {}
}
