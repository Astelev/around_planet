package io.github.astelev.around_planet.space;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class SurfaceMapGeometryTest {
  @Test
  void lunarChartMatchesItsRectangularWorldBorders() {
    var moon = MoonScale.fromEarthCircumference(131072);
    var chart = SurfaceMapGeometry.chart(CelestialSystem.MOON, moon.radius());
    assertEquals(moon.boundaryX(), chart.halfX(), 1e-8);
    assertEquals(moon.boundaryZ(), chart.halfZ(), 1e-8);
    var point = chart.position(1000, 0, chart.halfZ() * .7);
    assertEquals(chart.halfZ() * .7, chart.surface(point).z(), 1e-8);
  }

  @Test
  void presentMarkerUsesCurrentRotationWhileKeepingFutureGeographicCoordinates() {
    var p = new PlanetGeometry(Math.PI * 20000, Math.PI * 20000);
    var now = new PlanetSpin(.2, .005);
    var future = new PlanetSpin(.8, .005);
    var geo = new SpaceVector(12500, 2000, -4000);
    var marker = SurfaceMapGeometry.surface(p, geo, now, false);
    var site = now.surface(p, marker);
    assertEquals(geo.x(), site.x(), 1e-6);
    assertEquals(geo.z(), site.z(), 1e-6);
    assertTrue(marker.subtract(future.position(p, geo.x(), 0, geo.z())).length() > 5000);
  }

  @Test
  void moonMarkerDoesNotInheritEarthRotation() {
    var p = new PlanetGeometry(18000, 18000);
    var geo = new SpaceVector(-9000, 800, 5000);
    assertEquals(
        SurfaceMapGeometry.surface(p, geo, new PlanetSpin(0, 1), true),
        SurfaceMapGeometry.surface(p, geo, new PlanetSpin(2, 1), true));
  }

  @Test
  void nearestOpaqueBodyWinsPickingAndReturnsActualSurface() {
    var camera = new OrbitCamera();
    camera.fit(new SpaceState(new SpaceVector(1, 0, 0), SpaceVector.ZERO), 100);
    camera.pitch = 0;
    var back =
        new OrbitSurfaces.Body(CelestialSystem.EARTH, SpaceVector.ZERO, 10, SpaceVector.ZERO);
    var front =
        new OrbitSurfaces.Body(
            CelestialSystem.MOON, new SpaceVector(0, -20, 0), 4, SpaceVector.ZERO);
    var hit = SurfaceMapGeometry.pick(List.of(back, front), camera, 200, 150, 200, 150, 300);
    assertEquals(CelestialSystem.MOON, hit.body().primary());
    assertEquals(4, hit.relative().length(), 1e-9);
    assertTrue(hit.relative().y() < 0);
    assertNull(SurfaceMapGeometry.pick(List.of(back, front), camera, 0, 0, 200, 150, 300));
  }

  @Test
  void offCentrePickingAndProjectionRoundTripAfterPanAndRotation() {
    var c = new OrbitCamera();
    c.fit(new SpaceState(new SpaceVector(1, 1, 0), SpaceVector.ZERO), 400);
    c.yaw = .5;
    c.pitch = .3;
    c.focus = new SpaceVector(4, -10, 7);
    var body =
        new OrbitSurfaces.Body(
            CelestialSystem.EARTH, new SpaceVector(30, 10, 0), 90, SpaceVector.ZERO);
    var center = c.project(body.center(), 200, 180, 300);
    double mx = center.x() + 8, my = center.y() - 9;
    var hit = SurfaceMapGeometry.pick(List.of(body), c, mx, my, 200, 180, 300);
    assertNotNull(hit);
    var point = c.project(body.center().add(hit.relative()), 200, 180, 300);
    assertEquals(mx, point.x(), 1e-8);
    assertEquals(my, point.y(), 1e-8);
  }
}
