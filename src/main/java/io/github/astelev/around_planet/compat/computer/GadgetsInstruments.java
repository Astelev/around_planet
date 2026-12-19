package io.github.astelev.around_planet.compat.computer;

import com.rieno.gadgetsandgizmos.lib.script.ScriptPeripheralRegistry;
import net.minecraft.resources.ResourceLocation;

public final class GadgetsInstruments {
  public static void register() {
    ScriptPeripheralRegistry.register(
        ResourceLocation.fromNamespaceAndPath("around_planet", "instrument_controls"),
        1000,
        (target, side) ->
            target instanceof io.github.astelev.around_planet.gas.TankGaugeBlockEntity machine
                ? new GadgetsInstrumentPeripheral(machine)
                : null);
  }

  private GadgetsInstruments() {}
}
