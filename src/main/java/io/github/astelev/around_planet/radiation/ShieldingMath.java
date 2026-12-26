package io.github.astelev.around_planet.radiation;

public final class ShieldingMath {
  public static double transmission(double opticalThickness) {
    return Math.exp(-Math.max(0, opticalThickness));
  }

  public static double backgroundDepth(double depth, double halfDepth) {
    return Math.pow(.5, Math.max(0, depth) / halfDepth);
  }

  private ShieldingMath() {}
}
