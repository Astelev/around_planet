package io.github.astelev.around_planet.mixin;

import io.github.astelev.around_planet.PlanetConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Change both output capacity guard and actual output, leaving input and FE per cycle native. */
@Pseudo
@Mixin(
    targets = "com.maxenonyme.createsubmarine.submarine.block.entity.ElectrolyzerBlockEntity",
    remap = false)
public abstract class DeepSeasElectrolyzerMixin {
  @ModifyConstant(
      method = "tick",
      constant = {@Constant(intValue = 10, ordinal = 1), @Constant(intValue = 10, ordinal = 3)},
      require = 2)
  private int around_planet$oxygenYield(int original) {
    return original * PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.get();
  }
}
