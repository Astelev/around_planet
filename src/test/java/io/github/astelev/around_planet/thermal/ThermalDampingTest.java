package io.github.astelev.around_planet.thermal;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ThermalDampingTest {
  @Test
  void signTracksChangeNotAbsoluteTemperature() {
    assertEquals(-72, ThermalDamping.correction(80, .9));
    assertEquals(72, ThermalDamping.correction(-80, .9));
    assertEquals(0, ThermalDamping.correction(0, .9));
  }

  @Test
  void correctionCannotCrossPreviousState() {
    for (double delta : new double[] {-1000, -.01, .01, 1000}) {
      double corrected = delta + ThermalDamping.correction(delta, 100);
      assertEquals(Math.signum(delta), Math.signum(corrected));
      assertTrue(Math.abs(corrected) < Math.abs(delta));
    }
  }

  @Test
  void heatAndFeAreFinite() {
    assertEquals(0, ThermalDamping.boundedTransfer(72, 100, 100, 0, 25));
    assertEquals(0, ThermalDamping.boundedTransfer(72, 0, 100, 100000, 25));
    assertEquals(0, ThermalDamping.boundedTransfer(-72, 100, 0, 100000, 25));
    assertEquals(4, ThermalDamping.boundedTransfer(72, 100, 100, 100, 25));
    assertEquals(-4, ThermalDamping.boundedTransfer(-72, 100, 100, 100, 25));
  }

  @Test
  void alternatingPulsesConserveHeatWithoutDelay() {
    double network = 2000, store = 10000, fe = 100000;
    for (int n = 0; n < 10; n++) {
      double delta = 80,
          q =
              ThermalDamping.boundedTransfer(
                  ThermalDamping.correction(delta, .9), store, 20000 - store, (int) fe, 25);
      network += delta + q;
      store -= q;
      fe -= Math.ceil(Math.abs(q) * 25);
      assertEquals(2008, network, 1e-9);
      delta = -80;
      q =
          ThermalDamping.boundedTransfer(
              ThermalDamping.correction(delta, .9), store, 20000 - store, (int) fe, 25);
      network += delta + q;
      store -= q;
      fe -= Math.ceil(Math.abs(q) * 25);
      assertEquals(2000, network, 1e-9);
    }
    assertEquals(10000, store);
    assertTrue(fe < 100000);
  }

  @Test
  void sampledDerivativeHasNoSubdivisionGain() {
    double one = ThermalDamping.correction(80, .9), many = 0;
    for (int i = 0; i < 100; i++) many += ThermalDamping.correction(.8, .9);
    assertEquals(one, many, 1e-9);
    assertEquals(0, ThermalDamping.correction(Double.NaN, .9));
  }
}
