package io.github.astelev.around_planet.radiation;

/** Bounded dose math. The obsolete stagnant counter remains readable for old player saves. */
public record RadiationDose(double dose, int stage, int stagnantSeconds) {
  public static final double MAX = 1e9;

  public RadiationDose {
    dose = Double.isFinite(dose) ? Math.clamp(dose, 0, MAX) : 0;
    stage = Math.clamp(stage, 0, 3);
    stagnantSeconds = Math.clamp(stagnantSeconds, 0, 86400);
  }

  public static double recovery(double dose, double coefficient) {
    return Math.min(dose, Math.max(0, dose * coefficient));
  }

  public static int level(double dose, double first, double second, double third) {
    if (dose < first) return 0;
    if (dose < Math.max(first, second)) return 1;
    return dose < Math.max(Math.max(first, second), third) ? 2 : 3;
  }

  public RadiationDose atDose(double value, double first, double second, double third) {
    var bounded = new RadiationDose(value, 0, 0);
    return new RadiationDose(bounded.dose, level(bounded.dose, first, second, third), 0);
  }

  /** Snapshot net exposure at falling asleep, charged for the actual orbital jump only. */
  public static double sleepDelta(double dose, double exposure, double coefficient, long ticks) {
    return .1 * (exposure - recovery(dose, coefficient)) * Math.max(0, ticks) / 20d;
  }

  public RadiationDose step(
      double exposure, double recovery, double first, double second, double third) {
    return atDose(dose + Math.max(0, exposure) - Math.max(0, recovery), first, second, third);
  }
}
