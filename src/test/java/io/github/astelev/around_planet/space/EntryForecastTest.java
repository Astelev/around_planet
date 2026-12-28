package io.github.astelev.around_planet.space;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class EntryForecastTest {
  private final PlanetGeometry earth = new PlanetGeometry(Math.PI * 20000, Math.PI * 20000);

  private ManeuverPreview preview(SpaceTrajectory p, long end) {
    return new ManeuverPreview(
        List.of(
            new ManeuverPreview.Segment(
                List.of(
                    new ManeuverPreview.Point(0, p.initial().position()),
                    new ManeuverPreview.Point(end, p.at(end).position())),
                false,
                p,
                false,
                end)),
        List.of());
  }

  @Test
  void longitudeUsesRotationAtFutureContactNotOpeningTime() {
    var path =
        new SpaceTrajectory(
            CelestialSystem.EARTH,
            0,
            new SpaceState(new SpaceVector(0, 28000, 0), new SpaceVector(0, -100, 0)),
            0);
    var settings = new EntryForecast.Settings(.3, .005, 4000, 1600, 0, 50, 800);
    var contact = EntryForecast.predict(preview(path, 1280), 0, earth, null, settings).getFirst();
    assertEquals(1280, contact.tick(), .001);
    assertEquals(21600, contact.position().length(), .001);
    assertEquals(earth.wrapX(-(.3 + .005 * 64) * earth.radius()), contact.surface().x(), .01);
    assertEquals(1600, contact.surface().y(), .001);
  }

  @Test
  void dragCanDelayContactBeyondUnbrakedPreviewEndpoint() {
    var path =
        new SpaceTrajectory(
            CelestialSystem.EARTH,
            0,
            new SpaceState(new SpaceVector(0, 28000, 0), new SpaceVector(0, -200, 0)),
            0);
    var settings = new EntryForecast.Settings(0, 0, 4000, 1600, .012, 50, 800);
    var contact = EntryForecast.predict(preview(path, 640), 0, earth, null, settings).getFirst();
    assertTrue(contact.tick() > 640);
    assertEquals(21600, contact.position().length(), .001);
  }

  @Test
  void lateBurnIsNotSkippedWhenItOccursJustAboveTheHandoffShell() {
    var path =
        new SpaceTrajectory(
            CelestialSystem.EARTH,
            0,
            new SpaceState(new SpaceVector(0, 28000, 0), new SpaceVector(0, -100, 0)),
            0);
    var node = new ManeuverNode(UUID.randomUUID(), 1279, 0, 0, 1000);
    var after = path.impulse(1279, new SpaceVector(0, 1000, 0));
    var first =
        new ManeuverPreview.Segment(
            List.of(
                new ManeuverPreview.Point(0, path.initial().position()),
                new ManeuverPreview.Point(1279, path.at(1279).position())),
            false,
            path);
    var second =
        new ManeuverPreview.Segment(
            List.of(
                new ManeuverPreview.Point(1279, after.initial().position()),
                new ManeuverPreview.Point(2000, after.at(2000).position())),
            true,
            after);
    var preview =
        new ManeuverPreview(
            List.of(first, second),
            List.of(new ManeuverPreview.Mark(node, after.initial().position(), after)));
    assertTrue(
        EntryForecast.predict(
                preview, 0, earth, null, new EntryForecast.Settings(0, 0, 4000, 1600, 0, 50, 800))
            .isEmpty());
  }

  @Test
  void stableOrbitDoesNotInventLanding() {
    double mu = 9.81 * earth.radius() * earth.radius(), r = 30000;
    var p =
        new SpaceTrajectory(
            CelestialSystem.EARTH,
            0,
            new SpaceState(new SpaceVector(0, r, 0), new SpaceVector(Math.sqrt(mu / r), 0, 0)),
            mu);
    assertTrue(
        EntryForecast.predict(preview(p, 20000), 0, earth, null, EntryForecast.Settings.defaults())
            .isEmpty());
  }

  @Test
  void lunarCoordinatesUseSynchronousRotationAtFutureHandoff() {
    var sys = new CelestialSystem(earth.radius(), 9.81 * earth.radius() * earth.radius(), 0, 1600);
    var planet = MoonSurface.geometry(sys);
    var p =
        new SpaceTrajectory(
            CelestialSystem.MOON,
            0,
            new SpaceState(
                new SpaceVector(0, planet.radius() + 10000, 0), new SpaceVector(0, -100, 0)),
            0);
    var c =
        EntryForecast.predict(
                preview(p, 2000),
                0,
                earth,
                sys,
                new EntryForecast.Settings(2, .5, 4000, 1600, .012, 50, 1100))
            .getFirst();
    assertEquals(1780, c.tick(), .001);
    assertEquals((-Math.PI/2-sys.motion()*c.tick()/20)*planet.radius(), c.surface().x(), .001);
    assertEquals(1100, c.surface().y(), .001);
  }
}
