package io.github.astelev.around_planet.compat.petrochem;

import java.util.ArrayList;
import java.util.List;

/** Updates only the shipped Earth mapping, preserving pack-specific dimension entries. */
public final class AtmosphericGasMigration {
  private static boolean stock(Object entry) {
    return entry instanceof String s
        && s.replace(" ", "").equals("minecraft:overworld=create_submarine:oxygen");
  }

  public static boolean needed(Object entries, boolean petrochem) {
    return petrochem
        && entries instanceof List<?> list
        && list.stream().anyMatch(AtmosphericGasMigration::stock);
  }

  public static List<?> migrate(List<?> entries, boolean petrochem) {
    if (!needed(entries, petrochem)) return entries;
    var result = new ArrayList<Object>(entries.size());
    for (var entry : entries)
      result.add(stock(entry) ? "minecraft:overworld=petrochem:air" : entry);
    return result;
  }

  private AtmosphericGasMigration() {}
}
