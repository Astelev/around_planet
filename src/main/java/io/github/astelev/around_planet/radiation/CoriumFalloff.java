package io.github.astelev.around_planet.radiation;

public final class CoriumFalloff {
  public static double radius(int blocks, double perBlock, double maximum) {
    return Math.min(maximum, Math.max(0, blocks) * perBlock);
  }

  public static double activity(
      int blocks, double perBlock, double maximum, double distance, double radius) {
    if (radius <= 0 || distance >= radius || blocks <= 0) return 0;
    double fade = 1 - Math.max(0, distance) / radius;
    return Math.min(maximum, blocks * perBlock) * fade * fade;
  }

  private CoriumFalloff() {}
}
