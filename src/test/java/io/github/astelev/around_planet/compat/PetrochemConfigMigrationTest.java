package io.github.astelev.around_planet.compat;

import static org.junit.jupiter.api.Assertions.*;

import io.github.astelev.around_planet.compat.petrochem.AtmosphericGasMigration;
import java.util.List;
import org.junit.jupiter.api.Test;

class PetrochemConfigMigrationTest {
  @Test
  void upgradesStockEarthEntryAndKeepsMars() {
    var old =
        List.of(
            "minecraft:overworld=create_submarine:oxygen",
            "around_planet:mars=around_planet:carbon_dioxide");
    assertTrue(AtmosphericGasMigration.needed(old, true));
    var updated = AtmosphericGasMigration.migrate(old, true);
    assertEquals(
        List.of(
            "minecraft:overworld=petrochem:air", "around_planet:mars=around_planet:carbon_dioxide"),
        updated);
    assertFalse(AtmosphericGasMigration.needed(updated, true));
  }

  @Test
  void customOxygenAndDisabledDimensionRemainUnchanged() {
    var custom = List.of("minecraft:overworld=petrochem:oxygen");
    assertSame(custom, AtmosphericGasMigration.migrate(custom, true));
    assertFalse(AtmosphericGasMigration.needed(custom, true));
    assertTrue(AtmosphericGasMigration.migrate(List.of(), true).isEmpty());
  }

  @Test
  void withoutPetrochemDoesNotMigrate() {
    var old = List.of("minecraft:overworld=create_submarine:oxygen");
    assertSame(old, AtmosphericGasMigration.migrate(old, false));
    assertFalse(AtmosphericGasMigration.needed(old, false));
  }
}
