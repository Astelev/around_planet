package io.github.astelev.around_planet.radiation;

import com.electronwill.nightconfig.core.*;
import net.neoforged.fml.config.*;

/** Preserve the old recovery strength at the sickness threshold, and the old safe-sleep limit. */
public final class RadiationConfigMigration implements IConfigSpec {
  private static boolean needs(UnmodifiableCommentedConfig c) {
    return c.contains("naturalRecoveryPerSecond") && !c.contains("naturalRecoveryCoefficient");
  }

  public static void migrate(CommentedConfig c) {
    if (needs(c) && c.get("naturalRecoveryPerSecond") instanceof Number n) {
      double old = n.doubleValue();
      double threshold = c.get("sicknessThreshold") instanceof Number t ? t.doubleValue() : 100;
      if (Double.isFinite(old) && old >= 0 && Double.isFinite(threshold) && threshold > 0) {
        c.set("naturalRecoveryCoefficient", Math.clamp(old / threshold, 0, 1));
        if (!c.contains("safeSleepExposure")) c.set("safeSleepExposure", old);
      }
    }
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
