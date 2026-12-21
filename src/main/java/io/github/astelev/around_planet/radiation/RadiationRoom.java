package io.github.astelev.around_planet.radiation;

import java.util.function.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Existing Deep Seas room geometry, with receiver/source points transformed into its block chart.
 */
public record RadiationRoom(
    Object token,
    long revision,
    Iterable<BlockPos> hull,
    Predicate<BlockPos> internal,
    Function<Vec3, Vec3> local,
    Function<Vec3, Vec3> world) {
  public boolean containsSource(Vec3 world) {
    var p = BlockPos.containing(local.apply(world));
    if (internal.test(p)) return true;
    for (var d : net.minecraft.core.Direction.values())
      if (internal.test(p.relative(d))) return true;
    return false;
  }
}
