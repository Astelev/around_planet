package io.github.astelev.around_planet.radiation;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class RadiationConfig {
  public static final ModConfigSpec SPEC;
  public static final ModConfigSpec.BooleanValue ENABLED;
  public static final ModConfigSpec.DoubleValue EARTH,
      MOON,
      MARS,
      SPACE,
      EARTH_SHIELD,
      DECAY,
      SAFE_SLEEP,
      CORIUM_ACTIVITY,
      CORIUM_MAX_ACTIVITY,
      CORIUM_RADIUS,
      CORIUM_MAX_RADIUS,
      THRESHOLD,
      ACTIVITY_SCALE,
      MAX_RATE,
      SLEEP,
      MILK,
      APPLE,
      ENCHANTED_APPLE,
      ROD;
  public static final ModConfigSpec.IntValue ESCALATION;

  static {
    var b = new ModConfigSpec.Builder();
    ENABLED = b.define("enabled", true);
    b.comment("Gameplay radiation units per real simulation second. Not SI absorbed-dose units.");
    EARTH = b.defineInRange("earthBackground", .01, 0, 1000000);
    MOON = b.defineInRange("moonBackground", .15, 0, 1000000);
    MARS = b.defineInRange("marsBackground", .5, 0, 1000000);
    SPACE =
        b.comment(
                "Unshielded solar radiation at Earth's orbital distance; inverse-square with"
                    + " heliocentric distance.")
            .defineInRange("spaceBackgroundAtEarth", 1d, 0, 1000000);
    EARTH_SHIELD =
        b.comment(
                "Multiplier throughout Earth's sphere of influence, including the Moon. Surface"
                    + " backgrounds are separate.")
            .defineInRange("earthMagneticMultiplier", .05, 0, 1);
    DECAY =
        b.comment(
                "Fraction of current dose recovered per second. 0.001 = 0.1 percent/s; recovery is"
                    + " linear in dose, dose over time decays exponentially.")
            .defineInRange("naturalRecoveryCoefficient", .001, 0, 1);
    SAFE_SLEEP =
        b.comment("Maximum external exposure for safe sleep, independent of accumulated dose.")
            .defineInRange("safeSleepExposure", .1, 0, 1000000);
    THRESHOLD = b.defineInRange("sicknessThreshold", 100d, .001, 1000000000);
    ACTIVITY_SCALE =
        b.comment(
                "Bq of nearby source activity per gameplay exposure unit/second. Background is"
                    + " displayed as equivalent activity using the same scale; Bq is not an"
                    + " absorbed dose.")
            .defineInRange("activityPerExposureUnit", 1e12, 1, 1e30);
    MAX_RATE = b.defineInRange("maximumExposurePerSecond", 20d, 0, 1000000);
    ESCALATION =
        b.comment(
                "Seconds above threshold without falling dose before sickness gains a level;"
                    + " maximum level 5.")
            .defineInRange("escalationSeconds", 120, 1, 86400);
    SLEEP =
        b.comment(
                "Dose removed after actual night-skipping sleep, only if exposure was at or below"
                    + " safeSleepExposure on entering bed and at wake-up.")
            .defineInRange("sleepRecovery", 80d, 0, 1000000000);
    MILK = b.defineInRange("milkRecovery", 20d, 0, 1000000000);
    APPLE = b.defineInRange("goldenAppleRecovery", 40d, 0, 1000000000);
    ENCHANTED_APPLE = b.defineInRange("enchantedGoldenAppleRecovery", 100d, 0, 1000000000);
    ROD =
        b.comment(
                "Equivalent activity of one autonomous fuel rod; independent of redstone and heat"
                    + " output.")
            .defineInRange("fuelRodActivity", 2e12, 0, 1e30);
    CORIUM_ACTIVITY = b.defineInRange("coriumActivityPerBlock", 2e12, 0, 1e30);
    CORIUM_MAX_ACTIVITY =
        b.comment("Maximum activity of one connected corium deposit before distance falloff.")
            .defineInRange("coriumMaxActivity", 2.6e13, 0, 1e30);
    CORIUM_RADIUS = b.defineInRange("coriumRadiusPerBlock", 4d, 0, 50);
    CORIUM_MAX_RADIUS = b.defineInRange("coriumMaxRadius", 50d, 0, 50);
    SPEC = b.build();
  }

  private RadiationConfig() {}
}
