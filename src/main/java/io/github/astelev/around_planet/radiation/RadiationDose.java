package io.github.astelev.around_planet.radiation;

/** A bounded, deterministic one-second step, independent of world time warps. */
public record RadiationDose(double dose, int stage, int stagnantSeconds) {
  public static final double MAX = 1e9;

  public RadiationDose {
    dose = Double.isFinite(dose) ? Math.clamp(dose, 0, MAX) : 0;
    stage = Math.clamp(stage, 0, 5);
    stagnantSeconds = Math.clamp(stagnantSeconds, 0, 86400);
  }

  public static double recovery(double dose, double coefficient) {
    return Math.min(dose, Math.max(0, dose * coefficient));
  }

  public RadiationDose step(double exposure, double recovery, double threshold, int escalation) {
    double next = Math.clamp(dose + Math.max(0, exposure) - Math.max(0, recovery), 0, MAX);
    if (next < threshold) return new RadiationDose(next, 0, 0);
    int level = Math.max(1, stage);
    int seconds = next + 1e-9 >= dose ? stagnantSeconds + 1 : 0;
    if (seconds >= escalation) {
      level = Math.min(5, level + 1);
      seconds = 0;
    }
    return new RadiationDose(next, level, seconds);
  }

  public RadiationDose recover(double amount, double threshold) {
    double next = Math.max(0, dose - Math.max(0, amount));
    return new RadiationDose(next, next < threshold ? 0 : stage, 0);
  }
}
