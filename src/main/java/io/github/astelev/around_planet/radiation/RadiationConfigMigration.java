package io.github.astelev.around_planet.radiation;

import com.electronwill.nightconfig.core.*;
import net.neoforged.fml.config.*;

/** Preserve the old recovery strength at the sickness threshold, and the old safe-sleep limit. */
public final class RadiationConfigMigration implements IConfigSpec {
  private static boolean needs(UnmodifiableCommentedConfig c) {
    return !c.contains("balanceRevision") || oldRecovery(c);
  }

  private static boolean oldRecovery(UnmodifiableCommentedConfig c) {
    return c.contains("naturalRecoveryPerSecond") && !c.contains("naturalRecoveryCoefficient");
  }

  public static void migrate(CommentedConfig c) {
    if (oldRecovery(c) && c.get("naturalRecoveryPerSecond") instanceof Number n) {
      double old = n.doubleValue();
      double threshold = c.get("sicknessThreshold") instanceof Number t ? t.doubleValue() : 100;
      if (Double.isFinite(old) && old >= 0 && Double.isFinite(threshold) && threshold > 0) {
        c.set("naturalRecoveryCoefficient", Math.clamp(old / threshold, 0, 1));
        if (!c.contains("safeSleepExposure")) c.set("safeSleepExposure", old);
      }
    }
    if (!c.contains("balanceRevision")) {
      upgrade(c, "moonBackground", .15, .5);
      upgrade(c, "marsBackground", .5, 1.1);
      upgrade(c, "spaceBackgroundAtEarth", 1, 2);
      upgrade(c, "earthMagneticMultiplier", .05, .2);
      upgrade(c, "naturalRecoveryCoefficient", .001, .005);
      upgrade(c, "safeSleepExposure", .1, .5);
      upgrade(c, "sicknessThreshold", 100, 200);
      c.set("balanceRevision", 1);
    }
  }

  private static void upgrade(CommentedConfig c, String key, double oldValue, double newValue) {
    if (c.get(key) instanceof Number n && Double.compare(n.doubleValue(), oldValue) == 0)
      c.set(key, newValue);
  }

  public boolean isEmpty() {
    return RadiationConfig.SPEC.isEmpty();
  }

  public void validateSpec(ModConfig c) {
    RadiationConfig.SPEC.validateSpec(c);
  }

  public boolean isCorrect(UnmodifiableCommentedConfig c) {
    return !needs(c) && RadiationConfig.SPEC.isCorrect(c);
  }

  public void correct(CommentedConfig c) {
    migrate(c);
    RadiationConfig.SPEC.correct(c);
  }

  public void acceptConfig(ILoadedConfig c) {
    if (c != null) migrate(c.config());
    RadiationConfig.SPEC.acceptConfig(c);
  }
}
