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
}
