package io.github.astelev.around_planet.compat.computer;

import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.capabilities.*;

public final class CcInstruments {
  public static final BlockCapability<IPeripheral, Direction> CAPABILITY =
      BlockCapability.createSided(
          ResourceLocation.fromNamespaceAndPath("computercraft", "peripheral"), IPeripheral.class);

  public static void register(RegisterCapabilitiesEvent event) {
    event.registerBlockEntity(
        CAPABILITY,
        io.github.astelev.around_planet.gas.PressureTankRegistry.GAUGE_TYPE.get(),
        (be, side) -> new CcInstrumentPeripheral(be));
  }

  private CcInstruments() {}
}
