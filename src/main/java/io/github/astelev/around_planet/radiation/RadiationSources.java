package io.github.astelev.around_planet.radiation;

import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Measurement providers plus ambient equivalent activity. Bq is activity, not absorbed dose. */
public final class RadiationSources {
  public static final double MAX_BQ = 1e30;

  /**
   * Called on the server thread. Center is in world coordinates, radius in blocks; return Bq. Do
   * not load chunks. Extended emitters may define their own reach beyond this nominal local radius.
   */
  @FunctionalInterface
  public interface Provider {
    double activityBq(Level level, Vec3 center, double radius);
  }

  private static final java.util.Map<ResourceLocation, Provider> PROVIDERS =
      new ConcurrentHashMap<>();

  static {
    register(ResourceLocation.parse("around_planet:corium"), CoriumRadiation::activity);
    register(
        ResourceLocation.parse("around_planet:fuel_rods"),
        (level, center, radius) -> {
          double sum = 0;
          for (var rod : RadiationRuntime.loaded(level))
            if (rod.decay() < 1 && within(center(level, rod.getBlockPos()), center, radius))
              sum += RadiationConfig.ROD.get();
          return sum;
        });
    register(
        ResourceLocation.parse("around_planet:crowns"),
        (level, center, radius) ->
            io.github.astelev.around_planet.compat.CrownsIntegration.activityBq(
                level, center, radius));
  }

  public static void register(ResourceLocation id, Provider provider) {
    PROVIDERS.put(java.util.Objects.requireNonNull(id), java.util.Objects.requireNonNull(provider));
  }

  public static void unregister(ResourceLocation id) {
    PROVIDERS.remove(id);
  }

  public static Vec3 center(Level level, BlockPos pos) {
    if (net.neoforged.fml.ModList.get().isLoaded("sable")) {
      var p = io.github.astelev.around_planet.compat.SpaceSensorNavigation.worldPoint(level, pos);
      return new Vec3(p.x, p.y, p.z);
    }
    return Vec3.atCenterOf(pos);
  }

  public static double sanitize(double value) {
    return value > 0 ? Math.min(value, MAX_BQ) : 0;
  }

  public static boolean within(Vec3 source, Vec3 center, double radius) {
    return radius >= 0 && source.distanceToSqr(center) <= radius * radius + 1e-9;
  }

  public static double measure(Level level, BlockPos pos, double radius) {
    if (level == null || level.isClientSide || !Double.isFinite(radius) || radius < 0) return 0;
    Vec3 center = center(level, pos);
    double sum =
        RadiationEnvironment.background(level, center) * RadiationConfig.ACTIVITY_SCALE.get();
    for (var provider : PROVIDERS.values()) {
      sum += sanitize(provider.activityBq(level, center, radius));
      if (sum >= MAX_BQ) return MAX_BQ;
    }
    return sum;
  }

  private RadiationSources() {}
}
