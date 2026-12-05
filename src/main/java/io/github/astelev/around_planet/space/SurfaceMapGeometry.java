package io.github.astelev.around_planet.space;

import java.util.List;

/** Present-time geographic positions and nearest opaque globe picking. */
public final class SurfaceMapGeometry {
  public record Hit(OrbitSurfaces.Body body, SpaceVector relative) {}

  public static PlanetGeometry chart(String primary, double radius) {
    return new PlanetGeometry(
        Math.PI * radius, Math.PI * radius * ((CelestialSystem.MOON.equals(primary)||CelestialSystem.MARS.equals(primary)) ? .5 : 1));
  }

  public static SpaceVector surface(
      PlanetGeometry planet, SpaceVector geographic, PlanetSpin spin, boolean moon) {
    // Slightly outside the mathematical surface to avoid round-off hiding a front marker.
    double lift = Math.max(.001, planet.radius() * 1e-7);
    return moon
        ? planet.position(geographic.x(), lift, geographic.z())
        : spin.position(planet, geographic.x(), lift, geographic.z());
  }

  public static Hit pick(
      List<OrbitSurfaces.Body> bodies,
      OrbitCamera camera,
      double mx,
      double my,
      double cx,
      double cy,
      double size) {
    double scale = camera.scale(size), nearest = Double.NEGATIVE_INFINITY;
    Hit result = null;
    for (var body : bodies) {
      var center = camera.project(body.center(), cx, cy, size);
      double x = (mx - center.x()) / scale, y = (my - center.y()) / scale;
      double square = body.radius() * body.radius() - x * x - y * y;
      if (square < 0) continue;
      double depth = center.depth() + Math.sqrt(square);
      if (depth > nearest) {
        nearest = depth;
        result = new Hit(body, camera.fromView(x, -y, Math.sqrt(square)));
      }
    }
    return result;
  }

  private SurfaceMapGeometry() {}
}
