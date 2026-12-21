package io.github.astelev.around_planet.radiation;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RadiationDoseTest {
  @Test
  void earthRecoversWhileMarsAccumulates() {
    assertEquals(9.91, new RadiationDose(10, 0, 0).step(.01, .1, 100, 120).dose(), 1e-8);
    assertEquals(10.4, new RadiationDose(10, 0, 0).step(.5, .1, 100, 120).dose(), 1e-8);
  }

  @Test
  void crossingThresholdStartsSickness() {
    assertEquals(1, new RadiationDose(99.9, 0, 0).step(1, .1, 100, 120).stage());
  }

  @Test
  void constantDoseEscalatesAfterConfiguredInterval() {
    assertEquals(3, new RadiationDose(150, 2, 119).step(.1, .1, 100, 120).stage());
  }

  @Test
  void fallingDoseStopsEscalation() {
    var next = new RadiationDose(150, 2, 119).step(0, .1, 100, 120);
    assertEquals(2, next.stage());
    assertEquals(0, next.stagnantSeconds());
  }

  @Test
  void foodBelowThresholdClearsSickness() {
    assertEquals(new RadiationDose(90, 0, 0), new RadiationDose(130, 3, 100).recover(40, 100));
  }

  @Test
  void doseCannotBeNegativeAndLevelIsBounded() {
    assertEquals(0, new RadiationDose(5, 1, 0).recover(100, 100).dose());
    assertEquals(5, new RadiationDose(150, 5, 119).step(1, 0, 100, 120).stage());
    assertEquals(0, new RadiationDose(Double.NaN, 0, 0).dose());
  }

  @Test
  void inverseSquareAndEarthProtection() {
    assertEquals(4, SolarRadiation.rate(1, 100, 50, 1, false, .05), 1e-9);
    assertEquals(.05, SolarRadiation.rate(1, 100, 100, 1, true, .05), 1e-9);
    assertTrue(SolarRadiation.rate(1, 100, 152.4, 1, false, .05) > .05);
    assertEquals(1e6, SolarRadiation.rate(1, 100, 0, .001, false, .05));
  }

  @Test
  void localMorningWorksAcrossSeamAndCustomDay() {
    double period = 1500;
    for (double x : new double[] {0, 65536, -65536, 32768}) {
      double wait =
          io.github.astelev.around_planet.space.PlanetSpin.ticksUntilMorning(
              18000, x, 131072, period);
      assertTrue(wait > 0 && wait <= period * 20);
      double phase =
          io.github.astelev.around_planet.space.PlanetSpin.localTime(
              (long) Math.ceil(18000 + wait), x, 131072, period);
      assertTrue(io.github.astelev.around_planet.space.PlanetSpin.skyDarken(phase, 0, 0) < 4);
    }
  }

  @Test
  void recoveryRateIsLinearInDoseAndDecayHasExpectedHalfLife() {
    assertEquals(.1, RadiationDose.recovery(100, .001), 1e-12);
    assertEquals(.5, RadiationDose.recovery(500, .001), 1e-12);
    var d = new RadiationDose(100, 0, 0);
    for (int i = 0; i < 693; i++) d = d.step(0, RadiationDose.recovery(d.dose(), .001), 100, 120);
    assertEquals(50, d.dose(), .05);
    assertEquals(0, RadiationDose.recovery(0, .001));
  }

  @Test
  void backgroundProducesEquilibriumInsteadOfNegativeDose() {
    var d = new RadiationDose(10, 0, 0);
    for (int i = 0; i < 1000; i++)
      d = d.step(.01, RadiationDose.recovery(d.dose(), .001), 100, 120);
    assertEquals(10, d.dose(), 1e-8);
  }

  @Test
  void coriumRadiusAddsAndStopsAtFifty() {
    assertEquals(4, CoriumFalloff.radius(1, 4, 50));
    assertEquals(20, CoriumFalloff.radius(5, 4, 50));
    assertEquals(50, CoriumFalloff.radius(13, 4, 50));
    assertEquals(50, CoriumFalloff.radius(100000, 4, 50));
  }

  @Test
  void coriumFadesSmoothlyAndActivityIsCapped() {
    assertEquals(0, CoriumFalloff.activity(13, 2e12, 2.6e13, 50, 50));
    assertEquals(6.5e12, CoriumFalloff.activity(13, 2e12, 2.6e13, 25, 50), 1);
    assertEquals(2.6e13, CoriumFalloff.activity(10000, 2e12, 2.6e13, 0, 50), 1);
  }

  @Test
  void materialOpticalDepthAndBurialAreMonotonic() {
    assertEquals(1, ShieldingMath.transmission(0));
    assertTrue(ShieldingMath.transmission(.6) < ShieldingMath.transmission(.03));
    assertEquals(Math.exp(-1.2), ShieldingMath.transmission(1.2), 1e-12);
    assertEquals(.5, ShieldingMath.backgroundDepth(32, 32), 1e-12);
    assertEquals(.25, ShieldingMath.backgroundDepth(64, 32), 1e-12);
    assertEquals(1, ShieldingMath.backgroundDepth(-10, 32));
  }
}
