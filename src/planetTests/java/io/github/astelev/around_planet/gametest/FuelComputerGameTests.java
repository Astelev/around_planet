package io.github.astelev.around_planet.gametest;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import io.github.astelev.around_planet.fuel.*;
import io.github.astelev.around_planet.fuelcomputer.*;
import io.github.astelev.around_planet.propulsion.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class FuelComputerGameTests {
  private static FuelComputerBlockEntity computer(
      net.minecraft.server.level.ServerLevel l, BlockPos p) {
    l.setBlockAndUpdate(p, FuelComputerRegistry.BLOCK.get().defaultBlockState());
    return (FuelComputerBlockEntity) l.getBlockEntity(p);
  }

  private static PropulsionBlockEntity engine(
      net.minecraft.server.level.ServerLevel l, BlockPos p, boolean thermal) {
    l.setBlockAndUpdate(
        p,
        (thermal ? PropulsionRegistry.THERMAL : PropulsionRegistry.LIQUID)
            .get()
            .defaultBlockState());
    return (PropulsionBlockEntity) l.getBlockEntity(p);
  }

  private static ServerSubLevel assemble(GameTestHelper h, BlockPos anchor, List<BlockPos> blocks) {
    return SubLevelAssemblyHelper.assembleBlocks(
        h.getLevel(),
        anchor,
        blocks,
        new BoundingBox3i(
            anchor.getX() - 5,
            anchor.getY() - 2,
            anchor.getZ() - 5,
            anchor.getX() + 5,
            anchor.getY() + 5,
            anchor.getZ() + 5));
  }

  private static <T> T find(ServerSubLevel ship, Class<T> cls) {
    return ship.getPlot().getLoadedChunks().stream()
        .flatMap(c -> c.getChunk().getBlockEntities().values().stream())
        .filter(cls::isInstance)
        .map(cls::cast)
        .findFirst()
        .orElseThrow();
  }

  private static void remove(GameTestHelper h, ServerSubLevel ship) {
    if (!ship.isRemoved())
      SubLevelContainer.getContainer(h.getLevel())
          .removeSubLevel(ship, SubLevelRemovalReason.REMOVED);
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "fuelComputerSelection",
      timeoutTicks = 120)
  public static void largeCreateAndPressureTanksHaveOneSelectionAndFullBounds(GameTestHelper h) {
    if (!net.neoforged.fml.ModList.get().isLoaded("create")) {
      h.succeed();
      return;
    }
    var l = h.getLevel();
    var p = h.absolutePos(new BlockPos(1, 2, 1));
    for (boolean pressure : new boolean[] {false, true}) {
      var block =
          pressure
              ? io.github.astelev.around_planet.gas.PressureTankRegistry.BLOCK.get()
              : net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
                  net.minecraft.resources.ResourceLocation.parse("create:fluid_tank"));
      for (int x = 0; x < 3; x++)
        for (int y = 0; y < 2; y++)
          for (int z = 0; z < 3; z++)
            l.setBlockAndUpdate(p.offset(x, y, z), block.defaultBlockState());
      if (pressure)
        ((io.github.astelev.around_planet.gas.PressureTankBlockEntity) l.getBlockEntity(p))
            .rebuildConnectivity();
      else
        com.simibubi.create.api.connectivity.ConnectivityHandler.formMulti(
            (com.simibubi.create.content.fluids.tank.FluidTankBlockEntity) l.getBlockEntity(p));
      var top = l.getBlockEntity(p.offset(2, 1, 2));
      var root = FuelSelection.root(top);
      var box = FuelSelection.bounds(top);
      h.assertTrue(
          root != null
              && box != null
              && box.getXsize() == 3
              && box.getYsize() == 2
              && box.getZsize() == 3,
          "Incorrect full tank bounds pressure=" + pressure + " box=" + box);
      var item = new ItemStack(FuelComputerRegistry.ITEM.get());
      h.assertTrue(
          FuelComputerItem.bind(item, top)
              && FuelComputerItem.targets(item).equals(List.of(root.getBlockPos())),
          "Selection did not normalize member to controller");
      h.assertTrue(
          FuelComputerItem.bind(item, l.getBlockEntity(p))
              && FuelComputerItem.targets(item).isEmpty(),
          "Another tank member did not deselect");
      // Items from alpha.135 can contain several member positions; one click removes all of them.
      net.minecraft.world.item.component.CustomData.update(
          net.minecraft.core.component.DataComponents.CUSTOM_DATA,
          item,
          n -> {
            var data = n.getCompound("FuelComputer");
            data.putLongArray("Targets", new long[] {p.asLong(), p.offset(2, 1, 2).asLong()});
            n.put("FuelComputer", data);
          });
      h.assertTrue(
          FuelComputerItem.bind(item, l.getBlockEntity(p.offset(1, 0, 1)))
              && FuelComputerItem.targets(item).isEmpty(),
          "Legacy member links were not removed together");
      for (int x = 0; x < 3; x++)
        for (int y = 0; y < 2; y++)
          for (int z = 0; z < 3; z++) l.removeBlock(p.offset(x, y, z), false);
    }
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "fuelComputerSplit",
      timeoutTicks = 120)
  public static void linksOutsideTheComputerBodyAreRejected(GameTestHelper h) {
    h.runAfterDelay(
        3,
        () -> {
          var l = h.getLevel();
          var p = h.absolutePos(new BlockPos(2, 3, 2));
          var c = computer(l, p);
          var e = engine(l, p.east(), false);
          var item = new ItemStack(FuelComputerRegistry.ITEM.get());
          FuelComputerItem.bind(item, e);
          c.importLinks(item);
          var ship = assemble(h, p, List.of(p));
          try {
            c = find(ship, FuelComputerBlockEntity.class);
            c.calculate();
            h.assertTrue(
                !c.report.getString("Status").equals("ready") && !c.report.contains("DeltaV"),
                "Computer used fuel outside its physical body");
            h.succeed();
          } finally {
            remove(h, ship);
          }
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "fuelComputerPlace",
      timeoutTicks = 100)
  public static void realShiftClickSelectionAndPlacementTransferTheItemLinks(GameTestHelper h) {
    var l = h.getLevel();
    var p = h.absolutePos(new BlockPos(2, 3, 2));
    var e = engine(l, p.east(), false);
    var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l);
    var item = new ItemStack(FuelComputerRegistry.ITEM.get());
    var previous = player.getMainHandItem().copy();
    boolean crouched = player.isShiftKeyDown();
    try {
      player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, item);
      player.setShiftKeyDown(true);
      var select =
          new net.minecraft.world.item.context.UseOnContext(
              player,
              net.minecraft.world.InteractionHand.MAIN_HAND,
              new net.minecraft.world.phys.BlockHitResult(
                  e.getBlockPos().getCenter(), Direction.UP, e.getBlockPos(), false));
      h.assertTrue(
          FuelComputerRegistry.ITEM.get().onItemUseFirst(item, select).consumesAction()
              && FuelComputerItem.targets(item).equals(List.of(e.getBlockPos())),
          "Real Shift+RMB did not bind engine");
      l.setBlockAndUpdate(
          p.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
      player.setShiftKeyDown(false);
      var place =
          new net.minecraft.world.item.context.UseOnContext(
              player,
              net.minecraft.world.InteractionHand.MAIN_HAND,
              new net.minecraft.world.phys.BlockHitResult(
                  p.below().getCenter(), Direction.UP, p.below(), false));
      h.assertTrue(
          FuelComputerRegistry.ITEM.get().useOn(place).consumesAction()
              && l.getBlockEntity(p) instanceof FuelComputerBlockEntity,
          "Computer placement failed");
      var c = (FuelComputerBlockEntity) l.getBlockEntity(p);
      h.assertTrue(c.targets().equals(List.of(e.getBlockPos())), "Placement lost selected links");
      h.assertTrue(
          c.importLinks(new ItemStack(FuelComputerRegistry.ITEM.get())) && c.targets().isEmpty(),
          "Empty item could not clear placed links");
      h.succeed();
    } finally {
      player.setShiftKeyDown(crouched);
      player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, previous);
    }
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "fuelComputerLiquid",
      timeoutTicks = 120)
  public static void itemLinksSurviveAssemblyAndComputeMixtureLimitedReserveWithoutBurning(
      GameTestHelper h) {
    h.runAfterDelay(
        3,
        () -> {
          var l = h.getLevel();
          var p = h.absolutePos(new BlockPos(2, 3, 2));
          var computer = computer(l, p);
          var engine = engine(l, p.east(), false);
          engine.rocket.restore(1000, 1000);
          var item = new ItemStack(FuelComputerRegistry.ITEM.get());
          h.assertTrue(
              FuelComputerItem.bind(item, engine) && computer.importLinks(item),
              "World bindings failed");
          var ship = assemble(h, p, List.of(p, p.east()));
          try {
            var c = find(ship, FuelComputerBlockEntity.class);
            var e = find(ship, PropulsionBlockEntity.class);
            ship.updateMergedMassData(0);
            c.calculate();
            h.assertTrue(
                c.report.getString("Status").equals("ready"),
                "Computer rejected native body: " + c.report);
            double wet = ship.getMassTracker().getMass();
            var burn =
                RocketFuelParameters.hydrolox()
                    .burn(
                        1000,
                        1000,
                        1e9,
                        FuelMassBridge.kgPerMb(e, false),
                        FuelMassBridge.kgPerMb(e, true));
            double expected =
                RocketFuelParameters.hydrolox().exhaustSpeed()
                    * Math.log(wet / (wet - burn.mass()));
            h.assertTrue(
                Math.abs(c.report.getDouble("DeltaV") - expected) < 1e-7,
                "Mixture-limited dv differs from engine fuel math");
            h.assertTrue(
                e.rocket.fuel() == 1000 && e.rocket.oxidizer() == 1000,
                "Computer consumed real fuel");
            l.removeBlock(e.getBlockPos(), false);
            c.calculate();
            h.assertTrue(
                java.util.Set.of("missing", "no_ship").contains(c.report.getString("Status"))
                    && !c.report.contains("DeltaV"),
                "Missing engine left stale reserve: " + c.report);
            h.succeed();
          } finally {
            remove(h, ship);
          }
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "fuelComputerThermal",
      timeoutTicks = 120)
  public static void temperatureIsOnlyAnAssumptionAndInvalidValuesAreRejected(GameTestHelper h) {
    h.runAfterDelay(
        3,
        () -> {
          var l = h.getLevel();
          var p = h.absolutePos(new BlockPos(2, 3, 2));
          var c = computer(l, p);
          var e = engine(l, p.east(), true);
          e.thermal.tank.fill(
              new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000),
              FluidAction.EXECUTE);
          var item = new ItemStack(FuelComputerRegistry.ITEM.get());
          FuelComputerItem.bind(item, e);
          c.importLinks(item);
          var ship = assemble(h, p, List.of(p, p.east()));
          try {
            c = find(ship, FuelComputerBlockEntity.class);
            e = find(ship, PropulsionBlockEntity.class);
            ship.updateMergedMassData(0);
            double actual = e.thermal.temperature();
            h.assertTrue(c.configure(523), "Temperature rejected");
            double low = c.report.getDouble("DeltaV");
            c.configure(2023);
            double high = c.report.getDouble("DeltaV");
            h.assertTrue(
                low > 0 && Math.abs(high / low - 2) < 1e-7,
                "Thermal dv does not follow sqrt(T-23): " + c.report);
            h.assertTrue(
                !c.configure(Double.NaN) && !c.configure(0) && c.temperature() == 2023,
                "Invalid temperature changed settings");
            h.assertTrue(
                e.thermal.temperature() == actual && e.thermal.tank.getFluidAmount() == 1000,
                "Calculation changed real heat or fluid");
            var moved =
                new FuelComputerBlockEntity(
                    c.getBlockPos().offset(7, 4, 3),
                    c.getBlockState()
                        .rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90));
            moved.loadWithComponents(
                c.saveWithFullMetadata(l.registryAccess()), l.registryAccess());
            var relative =
                e.getBlockPos()
                    .subtract(c.getBlockPos())
                    .rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90);
            h.assertTrue(
                moved.temperature() == 2023
                    && moved.targets().equals(List.of(moved.getBlockPos().offset(relative))),
                "NBT links failed translation/rotation");
            h.succeed();
          } finally {
            remove(h, ship);
          }
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "fuelComputerTank",
      timeoutTicks = 120)
  public static void multiblockMembersAreCountedOnceAndNeverDrained(GameTestHelper h) {
    if (!net.neoforged.fml.ModList.get().isLoaded("create")) {
      h.succeed();
      return;
    }
    h.runAfterDelay(
        3,
        () -> {
          var l = h.getLevel();
          var p = h.absolutePos(new BlockPos(2, 3, 2));
          var c = computer(l, p);
          var e = engine(l, p.east(), true);
          var a = p.south();
          var b = a.above();
          var block = io.github.astelev.around_planet.gas.PressureTankRegistry.BLOCK.get();
          l.setBlockAndUpdate(a, block.defaultBlockState());
          l.setBlockAndUpdate(b, block.defaultBlockState());
          var t = (io.github.astelev.around_planet.gas.PressureTankBlockEntity) l.getBlockEntity(a);
          t.rebuildConnectivity();
          t.fluids.fill(
              new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 2000),
              FluidAction.EXECUTE);
          var item = new ItemStack(FuelComputerRegistry.ITEM.get());
          FuelComputerItem.bind(item, e);
          FuelComputerItem.bind(item, t);
          FuelComputerItem.bind(item, l.getBlockEntity(b));
          h.assertTrue(
              FuelComputerItem.targets(item).equals(List.of(e.getBlockPos())),
              "Clicking another tank member did not deselect whole tank");
          FuelComputerItem.bind(item, l.getBlockEntity(b));
          h.assertTrue(
              FuelComputerItem.targets(item).contains(t.getControllerBE().getBlockPos()),
              "Tank member did not bind controller");
          var box = FuelSelection.bounds(t);
          h.assertTrue(
              box.getYsize() == 2 && box.getXsize() == 1 && box.getZsize() == 1,
              "Outline bounds did not include whole tank");
          h.assertTrue(c.importLinks(item), "Tank links failed");
          var ship = assemble(h, p, List.of(p, p.east(), a, b));
          try {
            c = find(ship, FuelComputerBlockEntity.class);
            ship.updateMergedMassData(0);
            c.calculate();
            h.assertTrue(
                c.report.getString("Status").equals("ready"), "Multiblock status: " + c.report);
            h.assertTrue(c.report.getInt("Tanks") == 2, "Multiblock duplicated: " + c.report);
            var root =
                find(ship, io.github.astelev.around_planet.gas.PressureTankBlockEntity.class)
                    .getControllerBE();
            h.assertTrue(
                root != null && root.tank.getFluidAmount() == 2000, "Snapshot drained multiblock");
            double expected =
                2000
                    * FuelMassBridge.storedKgPerMb(
                        root, net.minecraft.world.level.material.Fluids.WATER);
            h.assertTrue(
                Math.abs(c.report.getDouble("FuelMass") - expected) < 1e-9,
                "Multiblock fuel counted twice");
            assertNativeFuelMass(h, ship, c, root, root.tank);
            h.succeed();
          } finally {
            remove(h, ship);
          }
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "fuelComputerSolid",
      timeoutTicks = 120)
  public static void solidMotorIncludesItsOwnColumnOnce(GameTestHelper h) {
    h.runAfterDelay(
        3,
        () -> {
          var l = h.getLevel();
          var p = h.absolutePos(new BlockPos(2, 3, 2));
          var c = computer(l, p);
          var ep = p.east();
          l.setBlockAndUpdate(ep, PropulsionRegistry.SOLID.get().defaultBlockState());
          var e = (PropulsionBlockEntity) l.getBlockEntity(ep);
          var axis =
              e.getBlockState()
                  .getValue(
                      net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING);
          var cp = ep.relative(axis);
          l.setBlockAndUpdate(
              cp,
              io.github.astelev.around_planet.solid.SolidRegistry.COLUMN
                  .get()
                  .defaultBlockState()
                  .setValue(
                      net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS,
                      axis.getAxis()));
          var column =
              (io.github.astelev.around_planet.solid.SolidColumnBlockEntity) l.getBlockEntity(cp);
          column.loadFuel();
          var item = new ItemStack(FuelComputerRegistry.ITEM.get());
          FuelComputerItem.bind(item, e);
          FuelComputerItem.bind(item, column);
          c.importLinks(item);
          var ship = assemble(h, p, List.of(p, ep, cp));
          try {
            c = find(ship, FuelComputerBlockEntity.class);
            ship.updateMergedMassData(0);
            c.calculate();
            h.assertTrue(
                c.report.getString("Status").equals("ready") && c.report.getDouble("DeltaV") > 0,
                "Solid reserve missing: " + c.report);
            column = find(ship, io.github.astelev.around_planet.solid.SolidColumnBlockEntity.class);
            h.assertTrue(
                Math.abs(c.report.getDouble("FuelMass") - column.mass()) < 1e-9,
                "Solid column counted twice");
            h.assertTrue(column.fuel() == 64, "Computer ignited solid motor");
            h.succeed();
          } finally {
            remove(h, ship);
          }
        });
  }

  static void assertNativeFuelMass(
      GameTestHelper h,
      dev.ryanhcode.sable.sublevel.ServerSubLevel ship,
      FuelComputerBlockEntity computer,
      net.minecraft.world.level.block.entity.BlockEntity tank,
      net.neoforged.neoforge.fluids.capability.IFluidHandler inventory) {
    if (!FuelMassBridge.pondus()) return;
    try {
      var registry =
          Class.forName("org.fractalinteractive.ci.pondus_inventory_fi.mass.MassRegistry");
      var type =
          Class.forName("org.fractalinteractive.ci.pondus_inventory_fi.config.BlockMassEntry");
      var state = tank.getBlockState();
      String id =
          net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
      var get =
          registry.getMethod(
              "getBlockMass",
              net.minecraft.world.level.block.Block.class,
              net.minecraft.world.level.block.state.BlockState.class);
      var register = registry.getMethod("registerBlock", String.class, type);
      var old = get.invoke(null, state.getBlock(), state);
      double base = old == null ? 1 : (double) type.getMethod("getBaseMass").invoke(old);
      var globals =
          Class.forName("org.fractalinteractive.ci.pondus_inventory_fi.config.GlobalConfig");
      var global = globals.getMethod("getInstance").invoke(null);
      var fluidModifier = globals.getField("fluidMassModifier");
      double oldFluidModifier = fluidModifier.getDouble(global);
      try {
        for (double coefficient : new double[] {.2, 3}) {
          fluidModifier.setDouble(global, oldFluidModifier * (coefficient == .2 ? .75 : 2));
          // Pondus's native multiblock path uses the raw shared fluid mass, even with an inventory
          // coefficient.
          register.invoke(
              null,
              id,
              type.getConstructor(String.class, String.class, double.class, boolean.class)
                  .newInstance(id, Double.toString(base), coefficient, true));
          ship.buildMassTracker();
          ship.updateMergedMassData(0);
          computer.calculate();
          double reported = computer.report.getDouble("FuelMass");
          double wet = ship.getSelfMassTracker().getMass();
          var snapshot = inventory.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
          ship.buildMassTracker();
          ship.updateMergedMassData(0);
          double actual = wet - ship.getSelfMassTracker().getMass();
          inventory.fill(snapshot, FluidAction.EXECUTE);
          ship.buildMassTracker();
          ship.updateMergedMassData(0);
          h.assertTrue(
              actual >= 0 && Math.abs(reported - actual) < 1e-6,
              "Computer fuel mass differs from physical drain: inventoryMultiplier="
                  + coefficient
                  + " reported="
                  + reported
                  + " actual="
                  + actual);
        }
      } finally {
        fluidModifier.setDouble(global, oldFluidModifier);
        register.invoke(
            null,
            id,
            old == null
                ? type.getConstructor(String.class, String.class, double.class, boolean.class)
                    .newInstance(id, Double.toString(base), 1d, true)
                : old);
        ship.buildMassTracker();
        ship.updateMergedMassData(0);
        computer.calculate();
      }
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
  }
}
