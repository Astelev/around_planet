package io.github.astelev.around_planet.space;

import java.util.*;

/** Predicts the surface-physics handoff, not terrain touchdown. No world/trajectory mutations. */
public final class EntryForecast {
  public record Settings(
      double spinAngle,
      double spinOmega,
      double top,
      double bottom,
      double drag,
      double handoffSpeed,
      double moonAltitude) {
    public static Settings defaults() {
      return new Settings(0, PlanetSpin.OMEGA, 4000, 1600, .012, 50, 800);
    }

    public PlanetSpin spin(double seconds) {
      return new PlanetSpin(spinAngle + spinOmega * seconds, spinOmega);
    }

    public Atmosphere atmosphere() {
      return new Atmosphere(top, bottom, drag, handoffSpeed);
    }
  }

  public record Contact(
      String primary, double tick, SpaceVector position, SpaceVector surface, boolean planned) {}

  public static List<Contact> predict(
      ManeuverPreview preview,
      long now,
      PlanetGeometry earth,
      CelestialSystem system,
      Settings settings) {
    var result = new ArrayList<Contact>();
    if (preview == null) return result;
    int remainingSteps = 6000;
    for (var segment : preview.segments()) {
      if (segment.points().isEmpty() || CelestialSystem.SUN.equals(segment.trajectory().primary()))
        continue;
      boolean mars=CelestialSystem.MARS.equals(segment.trajectory().primary());boolean moon = CelestialSystem.MOON.equals(segment.trajectory().primary())||mars;
      if (!moon && !CelestialSystem.EARTH.equals(segment.trajectory().primary())) continue;
      if (moon && system == null) continue;
      var planet = mars?MarsScale.fromEarthRadius(system.earthRadius()).geometry():moon ? MoonScale.fromEarthRadius(system.earthRadius()).geometry() : earth;
      long from = Math.max(now, segment.points().getFirst().tick()), until = segment.validUntil();
      if (until <= from) continue;
      var path = segment.trajectory();
      double shell = planet.radius() + (moon ? settings.moonAltitude() : settings.bottom());
      double seconds = crossing(path, from, until, moon ? shell : planet.radius() + settings.top());
      if (!Double.isFinite(seconds)) continue;
      var state = path.afterSeconds((from - path.epochTick()) / 20.0 + seconds);
      double tick = from + seconds * 20;
      if (!moon) {
        var atmosphere = settings.atmosphere();
        double end = until;
        if (!segment.sphereBoundary()
            && segment.points().getLast().position().length() <= shell + 10
            && preview.nodes().stream()
                .noneMatch(mark -> mark.node().tick() == segment.points().getLast().tick()))
          end =
              Math.max(
                  end, tick + 12000); // Kepler preview stops early; drag delays the actual handoff.

        while (state.position().length() > shell + 1e-5 && tick < end && remainingSteps-- > 0) {
          double dt = Math.min(.1, (end - tick) / 20.0);
          var next =
              path.mu() == 0
                  ? new SpaceState(
                      state.position().add(state.velocity().scale(dt)), state.velocity())
                  : KeplerMotion.at(state, path.mu(), dt);
          var hit = planet.inwardCrossing(state.position(), next.position(), settings.bottom());
          if (hit.isPresent()) {
            double fraction =
                hit.get().subtract(state.position()).length()
                    / Math.max(1e-12, next.position().subtract(state.position()).length());
            tick += dt * 20 * fraction;
            state = new SpaceState(hit.get(), next.velocity());
            break;
          }
          tick += dt * 20;
          next =
              new SpaceState(
                  next.position(),
                  settings.spin((tick - now) / 20.0).damp(atmosphere, next, planet.radius(), dt));
          state = next;
          if (state.position().length() > planet.radius() + settings.top() + 1
              && state.position().dot(state.velocity()) > 0) break;
        }
        if (state.position().length() > shell + .01) continue;
      }
      var position = state.position().scale(shell / state.position().length());
      var surface =
          moon
              ? BodyRotation.at(system,path.primary(),tick).surface(planet,position)
              : settings.spin((tick - now) / 20.0).surface(planet, position);
      result.add(new Contact(path.primary(), tick, position, surface, segment.planned()));
      // A handoff ends orbital propagation; later legs after it are not a second landing.
      break;
    }
    return List.copyOf(result);
  }

  static double crossing(SpaceTrajectory path, long from, long until, double shell) {
    var state = path.at(from);
    if (state.position().length() <= shell + 1e-5 && state.position().dot(state.velocity()) < 0)
      return 0;
    var ellipse = EllipticArc.of(state, path.mu());
    if (ellipse != null) {
      double seconds = ellipse.inwardCrossing(shell);
      return seconds <= (until - from) / 20.0 ? seconds : Double.POSITIVE_INFINITY;
    }
    long limit = OrbitWarp.atmosphere(path, from, until - from, shell);
    if (limit >= until - from) return Double.POSITIVE_INFINITY;
    double lo = limit / 20.0, hi = Math.min((until - from) / 20.0, lo + .15);
    if (path.afterSeconds((from - path.epochTick()) / 20.0 + hi).position().length() > shell)
      return Double.POSITIVE_INFINITY;
    for (int i = 0; i < 40; i++) {
      double mid = (lo + hi) / 2;
      if (path.afterSeconds((from - path.epochTick()) / 20.0 + mid).position().length() > shell)
        lo = mid;
      else hi = mid;
    }
    return (lo + hi) / 2;
  }

  private EntryForecast() {}
}
