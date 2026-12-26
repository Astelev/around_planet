package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.compat.computer.*;
import io.github.astelev.around_planet.gas.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class ComputerGaugeGameTests {
  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "computerGauges",
      timeoutTicks = 160)
  public static void nativeComputerBackendsConfigureAllGaugesAndUpdateRealRedstone(GameTestHelper h)
      throws Exception {
    var l = h.getLevel();
    int index = 0;
    for (var kind : GaugeKind.values()) {
      var p = h.absolutePos(new BlockPos(4 + index++ * 4, 5, 4));
      l.setBlockAndUpdate(p.west(), Blocks.STONE.defaultBlockState());
      var block =
          kind == GaugeKind.DOSIMETER
              ? PressureTankRegistry.DOSIMETER.get()
              : kind == GaugeKind.BAROMETER
                  ? PressureTankRegistry.BAROMETER.get()
                  : PressureTankRegistry.THERMOMETER.get();
      l.setBlockAndUpdate(
          p, block.defaultBlockState().setValue(TankGaugeBlock.FACING, Direction.EAST));
      var be = (TankGaugeBlockEntity) l.getBlockEntity(p);
      var control = new GaugeControl(be);
      if (kind == GaugeKind.DOSIMETER) {
        var id =
            net.minecraft.resources.ResourceLocation.parse("around_planet:computer_gauge_fixture");
        io.github.astelev.around_planet.radiation.RadiationSources.register(
            id, (world, center, radius) -> world == l ? 1e12 : 0);
        try {
          control.setRange(0, 2e12);
          h.assertTrue(be.signal() == 7, "Range did not update actual redstone");
          control.setRange(2e12, 0);
          h.assertTrue(be.signal() == 7, "Inverted range not supported");
          try {
            control.setRange(1, 1);
            h.fail("Equal range accepted");
          } catch (IllegalArgumentException expected) {
          }
          h.assertTrue(be.rangeZero == 2e12 && be.rangeFull == 0, "Invalid range changed settings");
        } finally {
          io.github.astelev.around_planet.radiation.RadiationSources.unregister(id);
        }
      } else {
        control.setThreshold(kind == GaugeKind.THERMOMETER ? -120 : 12, true);
        try {
          control.setThreshold(Double.NaN, false);
          h.fail("NaN threshold accepted");
        } catch (IllegalArgumentException expected) {
        }
      }
      var copy = new TankGaugeBlockEntity(p, be.getBlockState());
      copy.loadWithComponents(be.saveWithFullMetadata(l.registryAccess()), l.registryAccess());
      h.assertTrue(
          copy.rangeZero == be.rangeZero
              && copy.rangeFull == be.rangeFull
              && copy.threshold == be.threshold
              && copy.below == be.below,
          "Computer settings not saved");
      boolean cc = net.neoforged.fml.ModList.get().isLoaded("computercraft"),
          gg = net.neoforged.fml.ModList.get().isLoaded("gadgetsngizmos");
      if (cc) {
        var peripheral = l.getCapability(CcInstruments.CAPABILITY, p, Direction.UP);
        h.assertTrue(
            peripheral instanceof CcInstrumentPeripheral
                && peripheral.getType().equals(control.type()),
            "CC capability missing for " + kind);
        var api = (CcInstrumentPeripheral) peripheral;
        if (kind == GaugeKind.DOSIMETER) api.setRange(0, 4e12);
        else api.setThreshold(20, false);
        h.assertTrue(
            api.getSettings().equals(control.settings()), "CC settings disagree with instrument");
      }
      if (gg) {
        var binding =
            com.rieno.gadgetsandgizmos.lib.script.ScriptPeripheralRegistry.resolve(
                be, Direction.UP);
        h.assertTrue(
            binding instanceof GadgetsInstrumentPeripheral, "Gadgets instrument provider missing");
        var methods = new com.rieno.gadgetsandgizmos.lib.script.ScriptMethods().bind(binding);
        if (kind == GaugeKind.DOSIMETER) methods.call("setRange", java.util.List.of(0d, 8e12));
        else methods.call("setThreshold", java.util.List.of(30d, true));
        var state = (java.util.Map<?, ?>) methods.call("getState", java.util.List.of())[0];
        h.assertTrue(state.get("kind").equals(kind.id), "Gadgets state has wrong instrument kind");
        if (cc)
          h.assertTrue(
              ((CcInstrumentPeripheral)
                      l.getCapability(CcInstruments.CAPABILITY, p, Direction.SOUTH))
                  .getSettings()
                  .equals(control.settings()),
              "CC did not see Gadgets settings");
        var describe =
            Class.forName("com.rieno.gadgetsandgizmos.content.advanced.AccLuaHost")
                .getMethod(
                    "describe",
                    net.minecraft.world.level.block.entity.BlockEntity.class,
                    Direction.class,
                    String.class,
                    java.util.List.class,
                    java.util.List.class);
        var catalog =
            describe.invoke(
                null, be, Direction.UP, "gauge", java.util.List.of(), java.util.List.of());
        h.assertTrue(
            catalog.getClass().getMethod("type").invoke(catalog).equals(control.type()),
            "Contraption network discovery failed");
      }
      var rejected =
          java.util.concurrent.CompletableFuture.supplyAsync(
                  () -> {
                    try {
                      control.state();
                      return false;
                    } catch (IllegalStateException expected) {
                      return true;
                    }
                  })
              .join();
      h.assertTrue(rejected, "Worker thread read world state directly");
      l.removeBlock(p, false);
      try {
        control.settings();
        h.fail("Stale gauge reference accepted");
      } catch (IllegalStateException expected) {
      }
    }
    h.succeed();
  }
}
