package io.github.astelev.around_planet.radiation;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.*;
import net.neoforged.neoforge.registries.*;

public final class RadiationEffects {
  private static final DeferredRegister<MobEffect> EFFECTS =
      DeferredRegister.create(Registries.MOB_EFFECT, "around_planet");
  public static final DeferredHolder<MobEffect, MobEffect> SICKNESS =
      EFFECTS.register(
          "radiation_sickness", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x82923a) {});

  public static void register(net.neoforged.bus.api.IEventBus bus) {
    EFFECTS.register(bus);
  }

  private RadiationEffects() {}
}
