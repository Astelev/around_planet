package io.github.astelev.around_planet.radiation;

import io.github.astelev.around_planet.space.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class RadiationEnvironment {
  public static double background(Level level, Vec3 world) {
    if (!(level instanceof ServerLevel server) || !RadiationConfig.ENABLED.get()) return 0;
    if (level.dimension().equals(MoonSurface.dimension())) return RadiationConfig.MOON.get();
    if (level.dimension().equals(MarsSurface.dimension())) return RadiationConfig.MARS.get();
    if (!level.dimension().equals(Level.OVERWORLD)) return 0;
    if (SpaceCells.contains(level, world.x, world.y, world.z)) {
      var cells = SpaceCells.get(server);
      var cell =
          cells.all().stream()
              .filter(c -> c.contains(world.x, world.y, world.z))
              .findFirst()
              .orElse(null);
      if (cell != null) {
        var data = SpaceOrbitData.get(server.getServer());
        var system = data.system();
        var path = data.get(cell.id()).orElse(null);
        var nav = data.navigation(cell.id()).orElse(null);
        if (system != null && path != null && nav != null) {
          var offset =
              nav.frame()
                  .toCosmic(
                      new SpaceVector(world.x - cell.x(), world.y - cell.y(), world.z - cell.z()));
          var p =
              system
                  .global(
                      path.primary(),
                      new SpaceState(
                          data.sample(cell.id(), level.getGameTime()).position().add(offset),
                          SpaceVector.ZERO),
                      level.getGameTime())
                  .position();
          return solar(system, p, level.getGameTime());
        }
      }
      return RadiationConfig.SPACE.get() * RadiationConfig.EARTH_SHIELD.get();
    }
    return world.y >= io.github.astelev.around_planet.PlanetConfig.SPACE_ENTRY.get()
        ? RadiationConfig.SPACE.get() * RadiationConfig.EARTH_SHIELD.get()
        : RadiationConfig.EARTH.get();
  }

  public static double solar(CelestialSystem system, SpaceVector global, long tick) {
    return SolarRadiation.rate(
        RadiationConfig.SPACE.get(),
        system.earthDistance(),
        global.length(),
        system.sunRadius(),
        global.subtract(system.earth(tick).position()).length() <= system.earthSoi(),
        RadiationConfig.EARTH_SHIELD.get());
  }

  private RadiationEnvironment() {}
}
