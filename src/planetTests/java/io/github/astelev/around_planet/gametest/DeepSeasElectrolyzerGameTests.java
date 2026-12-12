package io.github.astelev.around_planet.gametest;

import com.maxenonyme.createsubmarine.submarine.block.entity.ElectrolyzerBlockEntity;
import io.github.astelev.around_planet.PlanetConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class DeepSeasElectrolyzerGameTests {
  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "electrolyzer",
      timeoutTicks = 100)
  public static void nativeElectrolyzerUsesConfiguredYieldWithoutLosingInputAtFullOutput(
      GameTestHelper h) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(1, 3, 1));
    level.removeBlock(pos.above(), false);
    var oxygen = BuiltInRegistries.FLUID.get(ResourceLocation.parse("create_submarine:oxygen"));
    level.setBlockAndUpdate(
        pos,
        BuiltInRegistries.BLOCK
            .get(ResourceLocation.parse("create_submarine:electrolyzer"))
            .defaultBlockState());
    var be = (ElectrolyzerBlockEntity) level.getBlockEntity(pos);
    int old = PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.get();
    try {
      PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.set(8);
      be.waterTank.fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE);
      be.energyStorage.receiveEnergy(1000, false);
      be.tick();
      h.assertTrue(
          be.waterTank.getFluidAmount() == 100 && be.oxygenTank.isEmpty(),
          "Disabled electrolyzer consumed water");
      be.toggleEnabled();
      be.tick();
      h.assertTrue(
          be.waterTank.getFluidAmount() == 90 && be.oxygenTank.getFluidAmount() == 80,
          "Native tick did not convert water at 1:8: water="
              + be.waterTank.getFluidAmount()
              + " oxygen="
              + be.oxygenTank.getFluidAmount()
              + " FE="
              + be.energyStorage.getEnergyStored()
              + " removed="
              + be.isRemoved());
      h.assertTrue(be.energyStorage.getEnergyStored() == 750, "Native 250 FE cycle changed");
      be.oxygenTank.setFluid(new FluidStack(oxygen, 3980));
      be.tick();
      h.assertTrue(
          be.waterTank.getFluidAmount() == 90
              && be.oxygenTank.getFluidAmount() == 3980
              && be.energyStorage.getEnergyStored() == 750,
          "Full output wasted water/energy or overfilled");
      PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.set(2);
      be.tick();
      h.assertTrue(
          be.waterTank.getFluidAmount() == 80
              && be.oxygenTank.getFluidAmount() == 4000
              && be.energyStorage.getEnergyStored() == 500,
          "Configured output did not fit exactly");
      PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.set(1);
      be.oxygenTank.setFluid(FluidStack.EMPTY);
      be.tick();
      h.assertTrue(
          be.waterTank.getFluidAmount() == 70 && be.oxygenTank.getFluidAmount() == 10,
          "Native 1:1 configuration failed");
      be.energyStorage.extractEnergy(1000, false);
      be.tick();
      h.assertTrue(
          be.waterTank.getFluidAmount() == 70 && be.oxygenTank.getFluidAmount() == 10,
          "Electrolyzer worked without energy");
      be.energyStorage.receiveEnergy(1000, false);
      be.waterTank.setFluid(new FluidStack(Fluids.WATER, 9));
      be.tick();
      h.assertTrue(
          be.waterTank.getFluidAmount() == 9
              && be.oxygenTank.getFluidAmount() == 10
              && be.energyStorage.getEnergyStored() == 1000,
          "Incomplete input batch was consumed");
      h.succeed();
    } finally {
      PlanetConfig.DEEP_SEAS_OXYGEN_PER_WATER.set(old);
      level.removeBlock(pos, false);
    }
  }
}
