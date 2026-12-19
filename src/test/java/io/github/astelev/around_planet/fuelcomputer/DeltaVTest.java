package io.github.astelev.around_planet.fuelcomputer;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class DeltaVTest {
  @Test
  void rocketEquationUsesFinalMassIncludingHull() {
    var r =
        DeltaV.calculate(
            4000,
            Map.of("fuel", 2700d),
            List.of(new DeltaV.Engine(10, 1000, Map.of("fuel", 1d), false)));
    assertEquals(1000 * Math.log(4000d / 1300), r.dv(), 1e-9);
    assertEquals(1300, r.remainingMass(), 1e-9);
    assertEquals(270, r.seconds(), 1e-9);
  }

  @Test
  void limitingOxidizerLeavesExcessHydrogenAsPayload() {
    var r =
        DeltaV.calculate(
            1000,
            Map.of("h", 100d, "o", 200d),
            List.of(new DeltaV.Engine(9, 1000, Map.of("h", 1d / 9, "o", 8d / 9), false)));
    assertEquals(225, r.burned(), 1e-9);
    assertEquals(1000 * Math.log(1000d / 775), r.dv(), 1e-9);
  }

  @Test
  void mixedEnginesStopAtTheirOwnDepletionEvents() {
    var r =
        DeltaV.calculate(
            1000,
            Map.of("a", 50d, "b", 200d),
            List.of(
                new DeltaV.Engine(1, 1000, Map.of("a", 1d), false),
                new DeltaV.Engine(2, 2000, Map.of("b", 1d), false)));
    assertEquals((5000d / 3) * Math.log(1000d / 850) + 2000 * Math.log(850d / 750), r.dv(), 1e-9);
    assertEquals(100, r.seconds(), 1e-9);
  }

  @Test
  void thermalBurnsAnyLiquidButNeverSolid() {
    var r =
        DeltaV.calculate(
            1000,
            Map.of("water", 100d, "h", 50d, "solid:1", 80d),
            List.of(new DeltaV.Engine(1, 2000, Map.of(), true)));
    assertEquals(150, r.burned(), 1e-9);
    assertEquals(2000 * Math.log(1000d / 850), r.dv(), 1e-9);
  }

  @Test
  void coldOrDisabledEnginesCannotInventDeltaV() {
    assertEquals(
        0,
        DeltaV.calculate(
                1000,
                Map.of("f", 100d),
                List.of(new DeltaV.Engine(0, 1000, Map.of("f", 1d), false)))
            .dv());
    assertEquals(
        0,
        DeltaV.calculate(1000, Map.of("f", 100d), List.of(new DeltaV.Engine(10, 0, Map.of(), true)))
            .dv());
  }

  @Test
  void inconsistentMassIsRejectedRatherThanProducingInfiniteReserve() {
    assertTrue(
        Double.isNaN(
            DeltaV.calculate(
                    100,
                    Map.of("f", 100d),
                    List.of(new DeltaV.Engine(1, 1000, Map.of("f", 1d), false)))
                .dv()));
  }

  @Test
  void snapshotsAreNotConsumedByCalculation() {
    var supply = new HashMap<>(Map.of("f", 100d));
    DeltaV.calculate(1000, supply, List.of(new DeltaV.Engine(1, 1000, Map.of("f", 1d), false)));
    assertEquals(100, supply.get("f"));
  }
}
