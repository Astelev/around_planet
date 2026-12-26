package io.github.astelev.around_planet.gametest;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import io.github.astelev.around_planet.fuel.*;
import io.github.astelev.around_planet.fuelcomputer.*;
import io.github.astelev.around_planet.propulsion.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class FuelComputerReportedMassGameTests {
  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "fuelReportedMass",
      timeoutTicks = 300)
  public static void fortyEightPointEightHydrogenAndTwentyNinePointSixOxygenUsePhysicalMass(
      GameTestHelper h) {
    if (!FuelMassBridge.pondus()) { h.succeed(); return; }
    var level = h.getLevel();
    var p = h.absolutePos(new BlockPos(1, 3, 1));
    var blocks = new ArrayList<BlockPos>();
    var vessel =
        BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create_connected:fluid_vessel"));
    for (int dz : new int[] {0, 4})
      for (int x = 0; x < 2; x++)
        for (int y = 0; y < 2; y++)
          for (int z = 0; z < 2; z++) {
            var at = p.offset(x, y, z + dz);
            blocks.add(at);
            level.setBlockAndUpdate(
                at,
                vessel
                    .defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
          }
    for (int z : new int[] {2, 3}) {
      var at = p.offset(0, 0, z);
      blocks.add(at);
      level.setBlockAndUpdate(
          at, net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState());
    }
    var cp = p.offset(1, 0, 2);
    var ep = cp.east();
    blocks.add(cp);
    blocks.add(ep);
    level.setBlockAndUpdate(cp, FuelComputerRegistry.BLOCK.get().defaultBlockState());
    level.setBlockAndUpdate(ep, PropulsionRegistry.LIQUID.get().defaultBlockState());
    h.runAfterDelay(
        25,
        () -> {
          var a = ((FluidTankBlockEntity) level.getBlockEntity(p)).getControllerBE();
          var b = ((FluidTankBlockEntity) level.getBlockEntity(p.south(4))).getControllerBE();
          h.assertTrue(
              a != null
                  && b != null
                  && a != b
                  && a.getTotalTankSize() == 8
                  && b.getTotalTankSize() == 8,
              "Fuel reservoirs did not form separately");
          a.getTankInventory()
              .fill(new FluidStack(CryogenicFluids.HYDROGEN.get(), 48800), FluidAction.EXECUTE);
          b.getTankInventory()
              .fill(new FluidStack(CryogenicFluids.OXYGEN.get(), 29600), FluidAction.EXECUTE);
          var item = new ItemStack(FuelComputerRegistry.ITEM.get());
          FuelComputerItem.bind(item, a);
          FuelComputerItem.bind(item, b);
          FuelComputerItem.bind(item, level.getBlockEntity(ep));
          h.assertTrue(
              ((FuelComputerBlockEntity) level.getBlockEntity(cp)).importLinks(item),
              "Cannot import source links");
          var container = SubLevelContainer.getContainer(level);
          var ship =
              SubLevelAssemblyHelper.assembleBlocks(
                  level,
                  p,
                  blocks,
                  new BoundingBox3i(
                      p.getX(), p.getY(), p.getZ(), ep.getX(), p.getY() + 1, p.getZ() + 5));
          container.addForceLoadTicket(
              ship,
              dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,
              net.minecraft.util.Unit.INSTANCE);
          h.runAfterDelay(
              30,
              () -> {
                try {
                  var cells =
                      ship.getPlot().getLoadedChunks().stream()
                          .flatMap(c -> c.getChunk().getBlockEntities().values().stream())
                          .toList();
                  var roots =
                      cells.stream()
                          .filter(FluidTankBlockEntity.class::isInstance)
                          .map(FluidTankBlockEntity.class::cast)
                          .filter(FluidTankBlockEntity::isController)
                          .toList();
                  h.assertTrue(roots.size() == 2, "Reservoir controllers lost");
                  for (var root : roots)
                    for (int x = 0; x < 2; x++)
                      for (int y = 0; y < 2; y++)
                        for (int z = 0; z < 2; z++) {
                          var cell =
                              (FluidTankBlockEntity)
                                  level.getBlockEntity(root.getBlockPos().offset(x, y, z));
                          if (cell != root) cell.setController(root.getBlockPos());
                        }
                  var hydrogen =
                      roots.stream()
                          .filter(
                              r ->
                                  r.getTankInventory()
                                      .getFluid()
                                      .is(CryogenicFluids.HYDROGEN.get()))
                          .findFirst()
                          .orElseThrow();
                  var oxygen =
                      roots.stream()
                          .filter(
                              r -> r.getTankInventory().getFluid().is(CryogenicFluids.OXYGEN.get()))
                          .findFirst()
                          .orElseThrow();
                  var computer =
                      cells.stream()
                          .filter(FuelComputerBlockEntity.class::isInstance)
                          .map(FuelComputerBlockEntity.class::cast)
                          .findFirst()
                          .orElseThrow();
                  double full = mass(ship);
                  computer.calculate();
                  h.assertTrue(
                      computer.report.getString("Status").equals("ready")
                          && computer.report.getDouble("Hydrogen") == 48800
                          && computer.report.getDouble("Oxygen") == 29600,
                      "Incorrect selected volumes: " + computer.report);
                  var report = computer.report.copy();
                  var hs =
                      hydrogen.getTankInventory().drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
                  double hydrogenKg = full - mass(ship);
                  var os = oxygen.getTankInventory().drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
                  double dry = mass(ship), oxygenKg = full - hydrogenKg - dry;
                  hydrogen.getTankInventory().fill(hs, FluidAction.EXECUTE);
                  oxygen.getTankInventory().fill(os, FluidAction.EXECUTE);
                  mass(ship);
                  h.assertTrue(
                      Math.abs(report.getDouble("FuelMass") - (full - dry)) < 1e-6,
                      "Fuel mass differs from actual full-to-empty difference: "
                          + report
                          + " actual="
                          + (full - dry));
                  double oxygenUsed =
                      48800
                          * Bipropellant.HYDROLOX.oxidizerToFuel()
                          * Bipropellant.HYDROLOX.fuelKgPerMb()
                          / Bipropellant.HYDROLOX.oxidizerKgPerMb();
                  double burnable = hydrogenKg + oxygenKg * oxygenUsed / 29600;
                  double expectedDv =
                      RocketFuelParameters.hydrolox().exhaustSpeed()
                          * Math.log(full / (full - burnable));
                  h.assertTrue(
                      Math.abs(report.getDouble("BurnedMass") - burnable) < 1e-6
                          && Math.abs(report.getDouble("DeltaV") - expectedDv) < 1e-6,
                      "Burnable mass or dv differs from measured resource masses: " + report);
                  io.github.astelev.around_planet.AroundPlanet.LOGGER.info(
                      "FUEL_REPORTED_MASS_PASS buckets=48.8/29.6 physical={} reported={}"
                          + " burnable={} leftover={}",
                      full - dry,
                      report.getDouble("FuelMass"),
                      burnable,
                      full - dry - burnable);
                  h.succeed();
                } finally {
                  if (!ship.isRemoved())
                    container.removeSubLevel(
                        ship, dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);
                }
              });
        });
  }

  private static double mass(dev.ryanhcode.sable.sublevel.ServerSubLevel ship) {
    ship.buildMassTracker();
    ship.updateMergedMassData(0);
    return ship.getSelfMassTracker().getMass();
  }
}
