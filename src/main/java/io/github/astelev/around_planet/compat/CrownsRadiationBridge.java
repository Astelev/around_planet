package io.github.astelev.around_planet.compat;

import com.rae.crowns.content.nuclear.fuel_assembly.AssemblyBlockEntity;
import io.github.astelev.around_planet.radiation.RadiationSources;
import io.github.astelev.around_planet.thermal.ThermalRuntime;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Same activity and units as Crowns goggles; only already loaded fuel assemblies are measured. */
final class CrownsRadiationBridge {
  static double activityBq(Level level, Vec3 center, double radius) {
    double sum = 0;
    for (var be : ThermalRuntime.loaded(level))
      if (be instanceof AssemblyBlockEntity source
          && RadiationSources.within(
              RadiationSources.center(level, be.getBlockPos()), center, radius)) {
        sum +=
            RadiationSources.sanitize((double) source.getRadioactiveActivity() * 20 * 1000000)
                * io.github.astelev.around_planet.radiation.RadiationShielding.sourceFactor(
                    RadiationSources.center(level, be.getBlockPos()));
        if (sum >= RadiationSources.MAX_BQ) return RadiationSources.MAX_BQ;
      }
    return sum;
  }

  private CrownsRadiationBridge() {}
}
