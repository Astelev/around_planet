package io.github.astelev.around_planet.gametest;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import io.github.astelev.around_planet.compat.*;
import io.github.astelev.around_planet.space.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.joml.Quaterniond;
import org.joml.Vector3d;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class SpaceDebugLaunchGameTests {
  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "debugLaunch",
      timeoutTicks = 400)
  public static void commandLaunchesLowAssemblyWithInventoryAndCircularOrbit(GameTestHelper h) {
    fixture(h, false);
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "debugMoonLaunch",
      timeoutTicks = 400)
  public static void commandLaunchesFromMoonUsingDimensionalSableAndChosenSpeed(GameTestHelper h) {
    if (!DimensionalTransfers.available()) {
      h.succeed();
      return;
    }
    fixture(h, true);
  }

  private static void fixture(GameTestHelper h, boolean moon) {
    boolean oldEnabled = io.github.astelev.around_planet.PlanetConfig.ENABLED.get();
    io.github.astelev.around_planet.PlanetConfig.ENABLED.set(true);
    var space = h.getLevel().getServer().overworld();
    var level = moon ? space.getServer().getLevel(MoonSurface.dimension()) : space;
    var c = SubLevelContainer.getContainer(level);
    var p = moon ? new BlockPos(5000, 300, 5000) : h.absolutePos(new BlockPos(1, 3, 1));
    level.getChunkAt(p);
    level.setBlockAndUpdate(p, Blocks.IRON_BLOCK.defaultBlockState());
    level.setBlockAndUpdate(p.above(), Blocks.CHEST.defaultBlockState());
    ((ChestBlockEntity) level.getBlockEntity(p.above()))
        .setItem(0, new ItemStack(Items.DIAMOND, 7));
    var ship =
        SubLevelAssemblyHelper.assembleBlocks(
            level,
            p,
            List.of(p, p.above()),
            new BoundingBox3i(p.getX(), p.getY(), p.getZ(), p.getX(), p.getY() + 1, p.getZ()));
    c.physicsSystem()
        .getPipeline()
        .teleport(ship, new Vector3d(100, 300, 100), new Quaterniond().rotateY(.2));
    ship.updateBoundingBox();
    ship.updateLastPose();
    c.addForceLoadTicket(
        ship,
        dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,
        net.minecraft.util.Unit.INSTANCE);
    var player =
        net.neoforged.neoforge.common.util.FakePlayerFactory.get(
            level, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "DebugLaunch"));
    var plot = ship.getPlot().getBoundingBox();
    player.setPos(plot.minX() + .5, plot.minY() + 2, plot.minZ() + .5);
    h.runAfterDelay(
        5,
        () -> {
          try {
            int result =
                level
                    .getServer()
                    .getCommands()
                    .getDispatcher()
                    .execute(
                        "around_planet_space launch 10000" + (moon ? " 50" : ""),
                        player.createCommandSourceStack().withPermission(2));
            h.assertTrue(result == 1, "Debug launch command was rejected");
          } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new AssertionError(e);
          }
        });
    h.succeedWhen(
        () -> {
          var cell = SpaceCells.get(space).forShip(ship.getUniqueId());
          h.assertTrue(cell != null, "Waiting for asynchronous debug launch");
          var path = SpaceOrbitData.get(space.getServer()).get(cell.id()).orElseThrow();
          var destination = SubLevelContainer.getContainer(space);
          var moved =
              (dev.ryanhcode.sable.sublevel.ServerSubLevel)
                  destination.getSubLevel(ship.getUniqueId());
          h.assertTrue(moved != null, "Body missing at destination");
          var state = path.at(level.getGameTime());
          double radius =
              moon
                  ? SpaceOrbitData.get(space.getServer()).system().moonRadius()
                  : new PlanetScale(io.github.astelev.around_planet.PlanetConfig.PLANET_SIZE.get())
                      .radius();
          h.assertTrue(
              Math.abs(state.position().length() - radius - 10000) < .1,
              "Incorrect virtual launch altitude");
          h.assertTrue(
              Math.abs(
                      state.velocity().length()
                          - (moon ? 50 : Math.sqrt(path.mu() / (radius + 10000))))
                  < .1,
              "Launch did not create a circular orbit");
          h.assertTrue(
              Math.abs(path.initial().position().dot(path.initial().velocity())) < 1,
              "Debug orbit is not tangent");
          var chest =
              moved.getPlot().getLoadedChunks().stream()
                  .flatMap(ch -> ch.getChunk().getBlockEntities().values().stream())
                  .filter(ChestBlockEntity.class::isInstance)
                  .map(ChestBlockEntity.class::cast)
                  .findFirst()
                  .orElseThrow();
          h.assertTrue(chest.getItem(0).getCount() == 7, "Command transfer lost inventory");
          h.assertTrue(
              moved.logicalPose().position().y() > space.getMaxBuildHeight() + 24,
              "Ship did not leave the low surface region");
          SpaceCells.get(space).remove(space, cell);
          SpaceOrbitData.get(space.getServer()).remove(cell.id());
          destination.removeSubLevel(moved, SubLevelRemovalReason.REMOVED);
          io.github.astelev.around_planet.PlanetConfig.ENABLED.set(oldEnabled);
        });
  }
}
