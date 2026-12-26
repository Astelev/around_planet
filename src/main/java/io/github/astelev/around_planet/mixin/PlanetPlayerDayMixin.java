package io.github.astelev.around_planet.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.astelev.around_planet.space.*;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

/** Player checks continuing sleep before calling LivingEntity.tick. */
@Mixin(Player.class)
public abstract class PlanetPlayerDayMixin {
  @WrapMethod(method = "tick")
  private void planet$playerClock(Operation<Void> original) {
    var player = (Player) (Object) this;
    if (!PlanetDaylight.enabled(player.level()) || SpaceCells.contains(player)) {
      original.call();
      return;
    }
    try (var scope = PlanetDaylight.scope(player.level(), player.blockPosition())) {
      original.call();
    }
  }
}
