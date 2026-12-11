package io.github.astelev.around_planet.thermal;

/**
 * Immediate feed-forward correction of a NEW energy change; no integral error or delayed command.
 */
public final class ThermalDamping {
  public static double correction(double deltaEnergy, double gain) {
    if (deltaEnergy == 0 || !Double.isFinite(deltaEnergy) || !Double.isFinite(gain)) return 0;
    return -deltaEnergy * Math.clamp(gain, 0, .99);
  }

  public static double boundedTransfer(
      double wanted, double availableHeat, double freeStorage, int availableFE, double fePerUnit) {
    if (!Double.isFinite(wanted)
        || !Double.isFinite(fePerUnit)
        || fePerUnit <= 0
        || availableFE <= 0) return 0;
    double resource = wanted > 0 ? availableHeat : freeStorage;
    if (!Double.isFinite(resource) || resource <= 0) return 0;
    return Math.copySign(
        Math.min(Math.abs(wanted), Math.min(resource, availableFE / fePerUnit)), wanted);
  }

  private ThermalDamping() {}
}
