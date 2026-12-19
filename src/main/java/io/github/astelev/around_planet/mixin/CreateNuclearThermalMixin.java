package io.github.astelev.around_planet.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.astelev.around_planet.compat.*;
import io.github.astelev.around_planet.thermal.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.nuclearteam.createnuclear.CNDataComponents;
import net.nuclearteam.createnuclear.content.multiblock.controller.ReactorControllerBlockEntity;
import net.nuclearteam.createnuclear.infrastructure.config.CNConfigs;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(value = ReactorControllerBlockEntity.class, remap = false)
public abstract class CreateNuclearThermalMixin implements CreateNuclearPort {
  @Unique
  private final CreateNuclearThermalState aroundPlanet$heat = new CreateNuclearThermalState();

  public CreateNuclearThermalState aroundPlanet$thermalState() {
    return aroundPlanet$heat;
  }

  @ModifyExpressionValue(
      method = "handleAssembledState",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/nuclearteam/createnuclear/content/multiblock/controller/service/IReactorHeatUpdateCoordinator;calculateAndWriteHeat(Lnet/minecraft/world/item/ItemStack;Lnet/nuclearteam/createnuclear/content/logistics/BigFluidStack;Lnet/nuclearteam/createnuclear/content/multiblock/reactorLogic/HeatBalance;ILnet/nuclearteam/createnuclear/content/multiblock/controller/ReactorControllerInventory;Lnet/minecraft/world/level/Level;Lnet/nuclearteam/createnuclear/content/multiblock/controller/display/ReactorDisplayState;)I"))
  private int aroundPlanet$allocate(int raw) {
    var self = (ReactorControllerBlockEntity) (Object) this;
    var be = (BlockEntity) (Object) this;
    if (be.getLevel() == null || be.getLevel().isClientSide) return raw;
    int size = self.getMultiblockSize();
    var cfg = CNConfigs.server().reactorHeat;
    int danger =
        switch (size) {
          case 7 -> cfg.size7Danger.get();
          case 9 -> cfg.size9Danger.get();
          default -> cfg.size5Danger.get();
        };
    var out =
        aroundPlanet$heat.generate(
            raw, danger, be.getLevel().getGameTime(), Math.pow(Math.max(5, size) / 5d, 3));
    if (!self.getConfiguredPattern().isEmpty())
      self.getConfiguredPattern().set(CNDataComponents.HEAT, (float) out.temperatureHeat());
    be.setChanged();
    return out.heat();
  }

  @ModifyExpressionValue(
      method = "handleAssembledState",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/nuclearteam/createnuclear/content/multiblock/controller/service/IReactorHeatUpdateCoordinator;updateHeatOnly(Lnet/minecraft/world/item/ItemStack;Lnet/nuclearteam/createnuclear/content/multiblock/controller/display/ReactorDisplayState;Lnet/nuclearteam/createnuclear/content/logistics/BigFluidStack;Lnet/nuclearteam/createnuclear/content/multiblock/reactorLogic/HeatBalance;ILnet/nuclearteam/createnuclear/content/multiblock/controller/ReactorControllerInventory;Lnet/minecraft/world/level/Level;Z)I"))
  private int aroundPlanet$idleHeat(int ignored) {
    return aroundPlanet$allocate(0);
  }

  @Inject(method = "tick", at = @At("TAIL"))
  private void aroundPlanet$track(CallbackInfo ci) {
    var be = (BlockEntity) (Object) this;
    aroundPlanet$heat.capacity(
        Math.pow(
            Math.max(5, ((ReactorControllerBlockEntity) (Object) this).getMultiblockSize()) / 5d,
            3));
    ThermalRuntime.add(be);
  }

  @Inject(method = "write", at = @At("TAIL"))
  private void aroundPlanet$save(
      CompoundTag tag, HolderLookup.Provider lookup, boolean client, CallbackInfo ci) {
    aroundPlanet$heat.save(tag);
  }

  @Inject(method = "read", at = @At("TAIL"))
  private void aroundPlanet$load(
      CompoundTag tag, HolderLookup.Provider lookup, boolean client, CallbackInfo ci) {
    aroundPlanet$heat.load(tag);
  }
}
