package io.github.astelev.around_planet.compat;

import io.github.astelev.around_planet.thermal.ThermalContact;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class CreateNuclearIntegration {
  public static boolean enabled() {
    return net.neoforged.fml.ModList.get().isLoaded("createnuclear");
  }

  public static boolean replacesUranium() {
    return enabled() || CrownsIntegration.enabled();
  }

  public static ThermalContact contact(BlockEntity be) {
    return be instanceof CreateNuclearPort port ? port.aroundPlanet$thermalState() : null;
  }

  private CreateNuclearIntegration() {}
}
