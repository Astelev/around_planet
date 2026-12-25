package io.github.astelev.around_planet.fuelcomputer;

import java.util.*;

/** Ideal, simultaneous full-throttle burns; depletion events are integrated analytically. */
public final class DeltaV {
  public record Engine(double flow, double speed, Map<String, Double> mixture, boolean anyLiquid) {
    public Engine {
      mixture = Map.copyOf(mixture);
    }
  }

  public record Result(double dv, double burned, double remainingMass, double seconds) {}

  public static Result calculate(
      double wetMass, Map<String, Double> supplies, List<Engine> engines) {
    return integrate(wetMass, supplies, engines, Double.POSITIVE_INFINITY);
  }

  public record BurnPlan(Result result, boolean reachable) {}

  public static BurnPlan forDeltaV(
      double wetMass, Map<String, Double> supplies, List<Engine> engines, double requested) {
    if (!Double.isFinite(requested) || requested < 0 || !Double.isFinite(wetMass) || wetMass <= 0)
      return new BurnPlan(new Result(0, 0, Math.max(0, wetMass), 0), false);
    var result = integrate(wetMass, supplies, engines, requested);
    return new BurnPlan(result, Double.isFinite(result.dv()) && result.dv() >= requested);
  }

  private static Result integrate(
      double wetMass, Map<String, Double> supplies, List<Engine> engines, double requested) {
    if (!Double.isFinite(wetMass) || wetMass <= 0) return new Result(0, 0, 0, 0);
    if (requested == 0) return new Result(0, 0, wetMass, 0);
    var fuel = new TreeMap<String, Double>();
    supplies.forEach(
        (key, mass) -> {
          if (Double.isFinite(mass) && mass > 0) fuel.put(key, mass);
        });
    double mass = wetMass, dv = 0, seconds = 0;
    // Each event empties a resource. Recompute the working-fluid mixture after depletion.
    for (int step = 0; step <= supplies.size(); step++) {
      var rates = new TreeMap<String, Double>();
      double flow = 0, force = 0;
      for (var engine : engines) {
        if (!Double.isFinite(engine.flow)
            || engine.flow <= 0
            || !Double.isFinite(engine.speed)
            || engine.speed <= 0) continue;
        Map<String, Double> mix = engine.mixture;
        if (engine.anyLiquid) {
          double total =
              fuel.entrySet().stream()
                  .filter(e -> !e.getKey().startsWith("solid:"))
                  .mapToDouble(Map.Entry::getValue)
                  .sum();
          if (total <= 1e-10) continue;
          mix = new TreeMap<>();
          for (var entry : fuel.entrySet())
            if (!entry.getKey().startsWith("solid:") && entry.getValue() > 1e-10)
              mix.put(entry.getKey(), entry.getValue() / total);
        }
        if (mix.isEmpty()
            || mix.entrySet().stream()
                .anyMatch(
                    e ->
                        !Double.isFinite(e.getValue())
                            || e.getValue() <= 0
                            || fuel.getOrDefault(e.getKey(), 0d) <= 1e-10)) continue;
        double sum = mix.values().stream().mapToDouble(Double::doubleValue).sum();
        if (Math.abs(sum - 1) > 1e-6) continue;
        for (var entry : mix.entrySet())
          rates.merge(entry.getKey(), engine.flow * entry.getValue(), Double::sum);
        flow += engine.flow;
        force += engine.flow * engine.speed;
      }
      if (!(flow > 0) || !Double.isFinite(flow) || !Double.isFinite(force)) break;
      double duration = Double.POSITIVE_INFINITY;
      for (var rate : rates.entrySet())
        duration = Math.min(duration, fuel.getOrDefault(rate.getKey(), 0d) / rate.getValue());
      if (!Double.isFinite(duration) || duration <= 0) break;
      double used = flow * duration;
      // Refuse inconsistent mass accounting instead of reporting an infinite/fictional reserve.
      if (used >= mass) return new Result(Double.NaN, wetMass - mass, mass, seconds);
      double exhaust = force / flow;
      double phaseDv = exhaust * Math.log1p(used / (mass - used));
      if (requested - dv <= phaseDv + 1e-10) {
        double partialFuel = Math.min(used, mass * -Math.expm1(-(requested - dv) / exhaust));
        return new Result(
            requested,
            wetMass - mass + partialFuel,
            mass - partialFuel,
            seconds + partialFuel / flow);
      }
      dv += phaseDv;
      mass -= used;
      seconds += duration;
      final double elapsed = duration;
      for (var rate : rates.entrySet())
        fuel.computeIfPresent(
            rate.getKey(), (key, value) -> Math.max(0, value - rate.getValue() * elapsed));
    }
    return new Result(dv, wetMass - mass, mass, seconds);
  }

  private DeltaV() {}
}
