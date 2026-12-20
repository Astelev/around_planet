package io.github.astelev.around_planet.radiation;

public final class SolarRadiation {
  public static double rate(
      double base,
      double reference,
      double distance,
      double minimum,
      boolean protectedZone,
      double multiplier) {
    return Math.min(
        1e6,
        base
            * Math.pow(reference / Math.max(minimum, distance), 2)
            * (protectedZone ? multiplier : 1));
  }

  private SolarRadiation() {}
}
