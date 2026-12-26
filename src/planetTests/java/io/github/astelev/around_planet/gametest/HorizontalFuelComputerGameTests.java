package io.github.astelev.around_planet.gametest;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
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
public final class HorizontalFuelComputerGameTests {
  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "fuelVesselX",
      timeoutTicks = 300)
  public static void horizontalXFuelSelectionAndRequestedBurn(GameTestHelper h) {
    fixture(h, Direction.Axis.X);
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "fuelVesselZ",
      timeoutTicks = 300)
  public static void horizontalZFuelSelectionAndRequestedBurn(GameTestHelper h) {
    fixture(h, Direction.Axis.Z);
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "fuelVerticalMass",
      timeoutTicks = 300)
  public static void verticalCreateFuelMassMatchesNativeDrain(GameTestHelper h) {
    fixture(h, Direction.Axis.Y);
  }

  private static void fixture(GameTestHelper h, Direction.Axis axis) {
    var level = h.getLevel();
    var p = h.absolutePos(new BlockPos(1, 3, 1));
    var positions = new ArrayList<BlockPos>();
    var block =
        BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse(
                axis == Direction.Axis.Y ? "create:fluid_tank" : "create_connected:fluid_vessel"));
    int sx = axis == Direction.Axis.X ? 3 : 2,
        sy = axis == Direction.Axis.Y ? 3 : 2,
        sz = axis == Direction.Axis.Z ? 3 : 2;
    for (int x = 0; x < sx; x++)
      for (int y = 0; y < sy; y++)
        for (int z = 0; z < sz; z++) {
          var pos = p.offset(x, y, z);
          positions.add(pos);
          level.setBlockAndUpdate(
              pos,
              axis == Direction.Axis.Y
                  ? block.defaultBlockState()
                  : block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, axis));
        }
    for (int x = sx; x < 4; x++) {
      var bridge = p.offset(x, 0, 0);
      positions.add(bridge);
      level.setBlockAndUpdate(
          bridge, net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState());
    }
    var cp = p.offset(4, 0, 0);
    var ep = cp.east();
    positions.add(cp);
    positions.add(ep);
    level.setBlockAndUpdate(cp, FuelComputerRegistry.BLOCK.get().defaultBlockState());
    level.setBlockAndUpdate(ep, PropulsionRegistry.THERMAL.get().defaultBlockState());
    h.runAfterDelay(
        25,
        () -> {
          var root =
              positions.stream()
                  .map(level::getBlockEntity)
                  .filter(FluidTankBlockEntity.class::isInstance)
                  .map(FluidTankBlockEntity.class::cast)
                  .filter(FluidTankBlockEntity::isController)
                  .findFirst()
                  .orElseThrow();
          h.assertTrue(root.getTotalTankSize() == 12, "Vessel did not form");
          var fluid = io.github.astelev.around_planet.fuel.CryogenicFluids.OXYGEN.get();
          root.getTankInventory().fill(new FluidStack(fluid, 8000), FluidAction.EXECUTE);
          var member = level.getBlockEntity(p.offset(sx - 1, sy - 1, sz - 1));
          var box = FuelSelection.bounds(member);
          h.assertTrue(
              box != null && box.getXsize() == sx && box.getYsize() == sy && box.getZsize() == sz,
              "Horizontal selection bounds incorrect: " + box);
          var item = new ItemStack(FuelComputerRegistry.ITEM.get());
          h.assertTrue(
              FuelComputerItem.bind(item, member) && FuelComputerItem.targets(item).size() == 1,
              "Cannot bind member");
          h.assertTrue(
              FuelComputerItem.bind(item, root) && FuelComputerItem.targets(item).isEmpty(),
              "Another cell did not deselect full tank");
          FuelComputerItem.bind(item, member);
          FuelComputerItem.bind(item, level.getBlockEntity(ep));
          h.assertTrue(
              ((FuelComputerBlockEntity) level.getBlockEntity(cp)).importLinks(item),
              "Cannot import world links");
          var c = SubLevelContainer.getContainer(level);
          var ship =
              SubLevelAssemblyHelper.assembleBlocks(
                  level,
                  p,
                  positions,
                  new BoundingBox3i(
                      p.getX(),
                      p.getY(),
                      p.getZ(),
                      ep.getX(),
                      p.getY() + sy - 1,
                      p.getZ() + sz - 1));
          c.addForceLoadTicket(
              ship,
              dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,
              net.minecraft.util.Unit.INSTANCE);
          h.runAfterDelay(
              30,
              () -> {
                try {
                  var cells =
                      ship.getPlot().getLoadedChunks().stream()
                          .flatMap(v -> v.getChunk().getBlockEntities().values().stream())
                          .toList();
                  var tanks =
                      cells.stream()
                          .filter(FluidTankBlockEntity.class::isInstance)
                          .map(FluidTankBlockEntity.class::cast)
                          .toList();
                  var controller =
                      tanks.stream()
                          .filter(FluidTankBlockEntity::isController)
                          .findFirst()
                          .orElseThrow(
                              () ->
                                  new AssertionError(
                                      "Horizontal controller missing after assembly: " + cells));
                  for (var cell : tanks)
                    if (cell != controller) cell.setController(controller.getBlockPos());
                  var computer =
                      cells.stream()
                          .filter(FuelComputerBlockEntity.class::isInstance)
                          .map(FuelComputerBlockEntity.class::cast)
                          .findFirst()
                          .orElseThrow(
                              () ->
                                  new AssertionError("Computer split from tank fixture: " + cells));
                  ship.buildMassTracker();
                  ship.updateMergedMassData(0);
                  computer.calculate();
                  h.assertTrue(
                      computer.report.getString("Status").equals("ready")
                          && computer.report.getInt("Tanks") == 2
                          && computer.report.getDouble("Oxygen") == 8000,
                      "Horizontal fuel not counted: " + computer.report);
                  FuelComputerGameTests.assertNativeFuelMass(
                      h, ship, computer, controller, controller.getTankInventory());
                  double full = computer.report.getDouble("DeltaV");
                  h.assertTrue(full > 0, "Horizontal fuel gives no reserve");
                  computer.configure(2000, full / 2);
                  h.assertTrue(
                      computer.report.getBoolean("RequestedReachable")
                          && computer.report.getDouble("RequestedBurnSeconds") > 0
                          && computer.report.getDouble("RequestedBurnSeconds")
                              < computer.report.getDouble("BurnSeconds"),
                      "Partial burn report incorrect: " + computer.report);
                  var copy =
                      new FuelComputerBlockEntity(computer.getBlockPos(), computer.getBlockState());
                  copy.loadWithComponents(
                      computer.saveWithFullMetadata(level.registryAccess()),
                      level.registryAccess());
                  h.assertTrue(copy.requestedDeltaV() == full / 2, "Requested dv lost on reload");
                  h.assertTrue(
                      !computer.configure(2000, Double.NaN)
                          && !computer.configure(2000, -1)
                          && computer.requestedDeltaV() == full / 2,
                      "Invalid goal changed settings");
                  computer.configure(2000, full + 1);
                  h.assertTrue(
                      !computer.report.getBoolean("RequestedReachable"),
                      "Impossible burn accepted");
                  h.assertTrue(
                      controller.getTankInventory().getFluidAmount() == 8000,
                      "Planning consumed real fuel");
                  var payload =
                      new FuelComputerPayload.Plan(computer.getBlockPos(), 2000, full / 2);
                  var buf =
                      new net.minecraft.network.RegistryFriendlyByteBuf(
                          io.netty.buffer.Unpooled.buffer(), level.registryAccess());
                  try {
                    FuelComputerPayload.Plan.CODEC.encode(buf, payload);
                    h.assertTrue(
                        payload.equals(FuelComputerPayload.Plan.CODEC.decode(buf)),
                        "Plan packet lost target");
                  } finally {
                    buf.release();
                  }
                  h.succeed();
                } finally {
                  if (!ship.isRemoved())
                    c.removeSubLevel(
                        ship, dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);
                }
              });
        });
  }
}
