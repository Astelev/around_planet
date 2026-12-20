package io.github.astelev.around_planet.gametest;

import com.maxenonyme.createsubmarine.submarine.block.entity.OxygeneDiffuserBlockEntity;
import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.carbon.*;
import io.github.astelev.around_planet.compat.petrochem.BreathingGases;
import io.github.astelev.around_planet.fuel.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class PetrochemGameTests {
  private static net.minecraft.world.level.material.Fluid fluid(String id) {
    return BreathingGases.fluid(id);
  }

  private static OxygeneDiffuserBlockEntity diffuser(GameTestHelper h, BlockPos p) {
    h.getLevel()
        .setBlockAndUpdate(
            p,
            BuiltInRegistries.BLOCK
                .get(ResourceLocation.parse("create_submarine:oxygene_diffuser"))
                .defaultBlockState());
    return (OxygeneDiffuserBlockEntity) h.getLevel().getBlockEntity(p);
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "petrochemIntake",
      timeoutTicks = 100)
  public static void intakeUsesAirAndExplicitOverridesRemainPossible(GameTestHelper h) {
    var old = PlanetConfig.ATMOSPHERIC_GASES.get();
    try {
      h.assertTrue(
          !net.neoforged.fml.ModList.get().isLoaded("petrochem") || BreathingGases.petrochem(),
          "Petrochem is loaded but gas IDs were not resolved");
      var config = com.electronwill.nightconfig.core.CommentedConfig.inMemory();
      config.set(
          "lifeSupport.atmosphericIntake.gases",
          java.util.List.of("minecraft:overworld=create_submarine:oxygen"));
      io.github.astelev.around_planet.PlanetConfigMigration.migrateAtmosphericGases(
          config, BreathingGases.petrochem());
      PlanetConfig.ATMOSPHERIC_GASES.set(config.get("lifeSupport.atmosphericIntake.gases"));
      var expected = BreathingGases.petrochem() ? BreathingGases.air() : BreathingGases.oxygen();
      h.assertTrue(
          io.github.astelev.around_planet.intake.AtmosphericGases.gas(h.getLevel())
              .isSame(expected),
          "Stock intake mapping was not unified");
      PlanetConfig.ATMOSPHERIC_GASES.set(java.util.List.of("minecraft:overworld=minecraft:water"));
      h.assertTrue(
          io.github.astelev.around_planet.intake.AtmosphericGases.gas(h.getLevel())
              .isSame(net.minecraft.world.level.material.Fluids.WATER),
          "Explicit dimension mapping overwritten");
      if (BreathingGases.petrochem()) {
        PlanetConfig.ATMOSPHERIC_GASES.set(
            java.util.List.of("minecraft:overworld=petrochem:oxygen"));
        h.assertTrue(
            io.github.astelev.around_planet.intake.AtmosphericGases.gas(h.getLevel())
                .isSame(BreathingGases.oxygen()),
            "Explicit pure oxygen mapping overwritten");
      }
      h.succeed();
    } finally {
      PlanetConfig.ATMOSPHERIC_GASES.set(old);
    }
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "petrochemMixing",
      timeoutTicks = 100)
  public static void nativeBasinSplitsAirIntoBothGases(GameTestHelper h) {
    var key = ResourceLocation.parse("around_planet:petrochem/air_separation");
    var holder = h.getLevel().getRecipeManager().byKey(key);
    if (!BreathingGases.petrochem()) {
      h.assertTrue(holder.isEmpty(), "Petrochem recipe loaded without optional mod");
      h.succeed();
      return;
    }
    var l = h.getLevel();
    var p = h.absolutePos(new BlockPos(2, 3, 2));
    l.setBlockAndUpdate(
        p, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:basin")).defaultBlockState());
    h.runAfterDelay(
        3,
        () -> {
          var basin =
              (com.simibubi.create.content.processing.basin.BasinBlockEntity) l.getBlockEntity(p);
          h.assertTrue(
              basin
                      .inputTank
                      .getPrimaryHandler()
                      .fill(new FluidStack(BreathingGases.air(), 1000), FluidAction.EXECUTE)
                  == 1000,
              "Basin rejected Petrochem virtual air");
          var recipe = holder.orElseThrow().value();
          h.assertTrue(
              com.simibubi.create.content.processing.basin.BasinRecipe.match(basin, recipe),
              "Native mixer recipe did not match air");
          h.assertTrue(
              com.simibubi.create.content.processing.basin.BasinRecipe.apply(basin, recipe),
              "Native basin could not apply separation");
          var output = basin.getTanks().getSecond().getCapability();
          h.assertTrue(
              output
                          .drain(new FluidStack(BreathingGases.oxygen(), 210), FluidAction.SIMULATE)
                          .getAmount()
                      == 210
                  && output
                          .drain(
                              new FluidStack(fluid("petrochem:nitrogen"), 790),
                              FluidAction.SIMULATE)
                          .getAmount()
                      == 790,
              "Air output ratio or output identities wrong");
          h.assertTrue(basin.inputTank.isEmpty(), "Separation did not consume air");
          h.succeed();
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "petrochemCarbon",
      timeoutTicks = 100)
  public static void supplyGasModeSurvivesEmptyTankSimulationAndSave(GameTestHelper h) {
    var l = h.getLevel();
    var p = h.absolutePos(new BlockPos(2, 3, 2));
    var be = diffuser(h, p);
    var c = ((CarbonCycle) be).around_planet$carbon();
    var input = BreathingGases.petrochem() ? BreathingGases.air() : BreathingGases.oxygen();
    var port = l.getCapability(Capabilities.FluidHandler.BLOCK, p, Direction.SOUTH);
    h.assertTrue(
        port.fill(new FluidStack(input, 300), FluidAction.EXECUTE) == 300,
        "Diffuser rejected breathing gas");
    var before = c.regeneratedGas();
    port.fill(new FluidStack(BreathingGases.oxygen(), 100), FluidAction.SIMULATE);
    port.drain(1000, FluidAction.SIMULATE);
    h.assertTrue(
        c.regeneratedGas() == before && c.oxygen.getFluidAmount() == 300 && c.carbon.isEmpty(),
        "Simulation changed mode or inventory");
    c.consume(300, FluidAction.EXECUTE);
    h.assertTrue(
        c.oxygen.isEmpty() && c.carbon.getFluidAmount() == 300 && c.regeneratedGas() == input,
        "Consumed gas did not become CO2 or lost return type");
    var saved = be.saveWithFullMetadata(l.registryAccess());
    var copy =
        (CarbonCycle)
            net.minecraft.world.level.block.entity.BlockEntity.loadStatic(
                p, be.getBlockState(), saved, l.registryAccess());
    h.assertTrue(
        copy.around_planet$carbon().regeneratedGas() == input,
        "Empty tank lost gas mode after save");
    h.assertTrue(
        copy.around_planet$carbon().regenerate(120) == 120
            && copy.around_planet$carbon().oxygen.getFluid().is(input)
            && copy.around_planet$carbon().carbon.getFluidAmount() == 180,
        "CO2 regenerated wrong gas or violated conservation");
    c.oxygen.setFluid(FluidStack.EMPTY);
    port.fill(new FluidStack(BreathingGases.oxygen(), 100), FluidAction.EXECUTE);
    c.consume(100, FluidAction.EXECUTE);
    h.assertTrue(
        c.regeneratedGas() == BreathingGases.oxygen(),
        "Switching from air to oxygen did not change regeneration");
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "petrochemCylinder",
      timeoutTicks = 100)
  public static void legacyOxygenAndNewOxygenShareCylinderAndDiffuser(GameTestHelper h) {
    var l = h.getLevel();
    var p = h.absolutePos(new BlockPos(2, 3, 2));
    var be = diffuser(h, p);
    var port = l.getCapability(Capabilities.FluidHandler.BLOCK, p, Direction.SOUTH);
    h.assertTrue(
        port.fill(new FluidStack(fluid("create_submarine:oxygen"), 200), FluidAction.EXECUTE) == 200
            && port.fill(new FluidStack(BreathingGases.oxygen(), 300), FluidAction.EXECUTE) == 300,
        "Old and canonical oxygen could not share diffuser");
    h.assertTrue(
        be.oxygenTank.getFluid().is(BreathingGases.oxygen()),
        "Diffuser retained legacy output identity");
    var stack =
        new ItemStack(io.github.astelev.around_planet.suit.SpacesuitRegistry.CYLINDER.get());
    var handler = new io.github.astelev.around_planet.suit.OxygenCylinderItem.Handler(stack);
    h.assertTrue(
        handler.fill(new FluidStack(fluid("create_submarine:oxygen"), 100), FluidAction.EXECUTE)
                == 100
            && handler.fill(new FluidStack(BreathingGases.oxygen(), 100), FluidAction.EXECUTE)
                == 100,
        "Cylinder rejected unified oxygen");
    h.assertTrue(
        handler.drain(200, FluidAction.EXECUTE).is(BreathingGases.oxygen()),
        "Cylinder output was not canonical oxygen");
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "petrochemPlants",
      timeoutTicks = 1200)
  public static void moonPlantsRecycleActualSupplyGasAndSupplyBreathableRoom(GameTestHelper h) {
    var f = StationaryAirGameTests.room(h, 24576, false);
    var old = PlanetConfig.PHOTO_RATE.get();
    PlanetConfig.PHOTO_RATE.set(1000d);
    var c = ((CarbonCycle) f.level().getBlockEntity(f.source())).around_planet$carbon();
    c.oxygen.setFluid(FluidStack.EMPTY);
    var gas = BreathingGases.petrochem() ? BreathingGases.air() : BreathingGases.oxygen();
    c.ports.fill(new FluidStack(gas, 100), FluidAction.EXECUTE);
    c.carbon.fill(new FluidStack(CryogenicFluids.CARBON_DIOXIDE.get(), 1900), FluidAction.EXECUTE);
    var plant = f.base().offset(3, 2, 2);
    f.level().setBlockAndUpdate(plant.below(), Blocks.FARMLAND.defaultBlockState());
    f.level().setBlockAndUpdate(plant, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
    f.level().setBlockAndUpdate(plant.above(2), Blocks.GLOWSTONE.defaultBlockState());
    StationaryAirGameTests.readyAir(
        h,
        f,
        80,
        new Runnable() {
          public void run() {
            var cycle = ((CarbonCycle) f.level().getBlockEntity(f.source())).around_planet$carbon();
            if (cycle.litUnits < 1) {
              h.runAfterDelay(5, this);
              return;
            }
            // Observe an interval, not an instantaneous rate at the consumption/conversion
            // boundary.
            cycle.ports.side(Direction.SOUTH).drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
            int before = cycle.carbon.getFluidAmount();
            h.runAfterDelay(
                60,
                () -> {
                  try {
                    var current =
                        ((CarbonCycle) f.level().getBlockEntity(f.source())).around_planet$carbon();
                    h.assertTrue(
                        current.oxygen.getFluidAmount() > 0
                            && current.carbon.getFluidAmount() < before,
                        "Lit plants did not recycle CO2: lit="
                            + current.litUnits
                            + " gas="
                            + current.oxygen.getFluidAmount()
                            + " co2="
                            + current.carbon.getFluidAmount()
                            + " before="
                            + before);
                    h.assertTrue(
                        current.oxygen.getFluid().is(gas) && current.regeneratedGas() == gas,
                        "Plants changed supply gas type");
                    h.assertTrue(
                        current.oxygen.getFluidAmount() + current.carbon.getFluidAmount() == before,
                        "Room cycle created/lost gas");
                    h.assertTrue(f.air(f.inside()), "Supply gas did not oxygenate moon base");
                    h.succeed();
                  } finally {
                    PlanetConfig.PHOTO_RATE.set(old);
                    f.clean();
                  }
                });
          }
        });
  }
}
