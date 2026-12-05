package io.github.astelev.around_planet.gametest;

import com.maxenonyme.createsubmarine.submarine.block.entity.OxygeneDiffuserBlockEntity;
import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.*;
import io.github.astelev.around_planet.*;
import io.github.astelev.around_planet.space.MoonSurface;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = "around_planet", value = net.neoforged.api.distmarker.Dist.CLIENT)
public final class ShipSyncClientSmoke {
  private static int ticks, phase, start, round;
  private static volatile Throwable failure;
  private static volatile ServerSubLevel ship;
  private static volatile OxygeneDiffuserBlockEntity diffuser;
  private static volatile Map<UUID, Map<BlockPos, BlockState>> expected;
  private static volatile boolean ready;
  private static long probeReports;
  private static net.minecraft.world.level.chunk.LevelChunkSection corrupted;
  private static BlockPos corruptPos;
  private static BlockState correctState;
  private static BlockPos mineTarget;
  private static final org.joml.Vector3d ANCHOR = new org.joml.Vector3d(0, 240, 0);

  @SubscribeEvent
  public static void serverTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
    var s = ship;
    if (s == null || s.isRemoved()) return;
    try {
      var source = diffuser;
      if (source != null && !source.isRemoved())
        source.oxygenTank.fill(
            new net.neoforged.neoforge.fluids.FluidStack(
                net.minecraft.core.registries.BuiltInRegistries.FLUID.get(
                    net.minecraft.resources.ResourceLocation.parse("create_submarine:oxygen")),
                1000),
            net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
      var pipe = SubLevelContainer.getContainer(s.getLevel()).physicsSystem().getPipeline();
      pipe.teleport(s, ANCHOR, new org.joml.Quaterniond());
      pipe.resetVelocity(s);
      s.updateBoundingBox();
      s.updateLastPose();
    } catch (Throwable t) {
      failure = t;
    }
  }

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
    var mc = Minecraft.getInstance();
    mc.options.pauseOnLostFocus = false;
    if (mc.screen != null
        && mc.screen.getClass().getName().contains("pondus")
        && mc.screen.getClass().getSimpleName().contains("Import"))
      for (var w : mc.screen.children())
        if (w instanceof net.minecraft.client.gui.components.Button b
            && b.getMessage().getString().equals("Skip")) {
          b.onPress();
          return;
        }
    if (mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen)
      for (var w : mc.screen.children())
        if (w instanceof net.minecraft.client.gui.components.Button b
            && b.getMessage().getString().contains("I know")) {
          b.onPress();
          return;
        }
    if (++ticks > 3000)
      throw new AssertionError("Ship sync timeout phase=" + phase + " round=" + round);
    if (failure != null) throw new AssertionError("Ship sync fixture", failure);
    if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null || ticks < 100)
      return;
    if (phase == 0) {
      phase = 1;
      start = ticks;
      mc.options.renderDistance().set(3);
      server(mc, () -> setup(mc));
      return;
    }
    if (ship == null || !mc.level.dimension().equals(MoonSurface.dimension())) return;
    if (phase == 1 && ticks - start > 180) {
      server(
          mc,
          () -> {
            if (!CompartmentTracker.hasAnySealed(ship.getUniqueId()))
              throw new AssertionError("Native diffuser did not seal cabin");
            snapshot();
            ready = true;
          });
      phase = 2;
      start = ticks;
      return;
    }
    if (phase == 2 && ready && ticks - start > 30) {
      compare(mc);
      phase = 3;
      start = ticks;
      ready = false;
      server(mc, () -> edit(round));
      return;
    }
    if (phase == 3 && ticks - start > 45 && ready) {
      compare(mc);
      if (++round < 5) {
        start = ticks;
        ready = false;
        server(mc, () -> edit(round));
        return;
      }
      phase = 4;
      start = ticks;
      ready = false;
      server(
          mc,
          () -> {
            if (diffuser.isRemoved() || diffuser.oxygenTank.getFluidAmount() == 0)
              throw new AssertionError("Diffuser inactive before split");
            var p = diffuser.getBlockPos();
            for (int z = -2; z <= 2; z++)
              for (int y = -1; y <= 3; y++) ship.getLevel().removeBlock(p.offset(2, y, z), false);
            snapshot();
            ready = true;
          });
      return;
    }
    if (phase == 4 && ticks - start > 100 && ready) {
      server(mc, ShipSyncClientSmoke::snapshot);
      phase = 5;
      start = ticks;
      return;
    }
    if (phase == 5 && ticks - start > 30) {
      compare(mc);
      probeReports = io.github.astelev.around_planet.client.ShipSyncProbeClient.reports;
      server(
          mc,
          () ->
              io.github.astelev.around_planet.compat.ShipSyncProbe.send(
                  mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst()));
      phase = 6;
      start = ticks;
      return;
    }
    if (phase == 6
        && ticks - start > 30
        && io.github.astelev.around_planet.client.ShipSyncProbeClient.reports > probeReports) {
      if (io.github.astelev.around_planet.client.ShipSyncProbeClient.lastDifferences != 0)
        throw new AssertionError("Probe falsely reported healthy ship mismatch");
      var entry = expected.get(ship.getUniqueId()).entrySet().iterator().next();
      var chunk = mc.level.getChunkAt(entry.getKey());
      corrupted = null;
      for (int i = 0; i < chunk.getSections().length; i++)
        if (chunk.getSection(i).hasOnlyAir()) {
          corrupted = chunk.getSection(i);
          corruptPos =
              new BlockPos(
                  chunk.getPos().getMinBlockX() + 5,
                  (chunk.getSectionYFromSectionIndex(i) << 4) + 5,
                  chunk.getPos().getMinBlockZ() + 5);
          break;
        }
      if (corrupted == null) throw new AssertionError("No empty section for raw ghost fixture");
      correctState = Blocks.AIR.defaultBlockState();
      corrupted
          .getStates()
          .set(
              corruptPos.getX() & 15,
              corruptPos.getY() & 15,
              corruptPos.getZ() & 15,
              Blocks.DIAMOND_BLOCK.defaultBlockState());
      if (!corrupted.hasOnlyAir())
        throw new AssertionError("Ghost fixture repaired its cached empty flag");
      probeReports = io.github.astelev.around_planet.client.ShipSyncProbeClient.reports;
      server(
          mc,
          () ->
              io.github.astelev.around_planet.compat.ShipSyncProbe.send(
                  mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst()));
      phase = 7;
      start = ticks;
      return;
    }
    if (phase == 7
        && ticks - start > 20
        && io.github.astelev.around_planet.client.ShipSyncProbeClient.reports > probeReports) {
      if (io.github.astelev.around_planet.client.ShipSyncProbeClient.lastDifferences < 1)
        throw new AssertionError("Probe missed deliberately stale client block state");
      if (corrupted.getBlockState(
              corruptPos.getX() & 15, corruptPos.getY() & 15, corruptPos.getZ() & 15)
          != Blocks.DIAMOND_BLOCK.defaultBlockState())
        throw new AssertionError("Probe changed world state instead of only reading it");
      corrupted
          .getStates()
          .set(
              corruptPos.getX() & 15, corruptPos.getY() & 15, corruptPos.getZ() & 15, correctState);
      mineTarget =
          expected.get(ship.getUniqueId()).keySet().stream()
              .max(java.util.Comparator.comparingInt(BlockPos::getY))
              .orElseThrow();
      phase = 10;
      start = ticks;
      ready = false;
      server(
          mc,
          () -> {
            var world =
                ship.logicalPose()
                    .transformPosition(
                        new org.joml.Vector3d(
                            mineTarget.getX() + .5,
                            mineTarget.getY() + .5,
                            mineTarget.getZ() + .5));
            var player = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            player.teleportTo(
                ship.getLevel(), world.x, world.y + 3 - player.getEyeHeight(), world.z, 0, 90);
            ready = true;
          });
      return;
    }
    if (phase == 10 && ticks - start > 40 && ready) {
      if (!mc.gameMode.startDestroyBlock(mineTarget, net.minecraft.core.Direction.UP))
        throw new AssertionError("Native client mining did not start");
      phase = 11;
      start = ticks;
      ready = false;
      return;
    }
    if (phase == 11 && ticks - start > 40) {
      server(
          mc,
          () -> {
            var chunk = ship.getLevel().getChunkAt(mineTarget);
            var actual =
                chunk
                    .getSection(chunk.getSectionIndex(mineTarget.getY()))
                    .getBlockState(
                        mineTarget.getX() & 15, mineTarget.getY() & 15, mineTarget.getZ() & 15);
            if (!actual.isAir())
              throw new AssertionError("Native client dig rejected by server at " + mineTarget);
            snapshot();
            ready = true;
          });
      phase = 12;
      start = ticks;
      return;
    }
    if (phase == 12 && ticks - start > 30 && ready) {
      compare(mc);
      AroundPlanet.LOGGER.info(
          "SHIP_SYNC_CLIENT_PASS rounds=5 naturalSplit=true activeDiffuserDuringSplit=true"
              + " nativeClientMining=true trackedShips={} diagnosticHealthyMatch=true"
              + " deliberateClientMismatchDetected=true probeReadOnly=true"
              + " staleEmptyMetadataGhostDetected=true",
          expected.size());
      net.minecraft.client.Screenshot.grab(
          mc.gameDirectory, "ship81-sync.png", mc.getMainRenderTarget(), m -> {});
      mc.stop();
      phase = 13;
    }
  }

  private static void setup(Minecraft mc) {
    PlanetConfig.ENABLED.set(true);
    var l = mc.getSingleplayerServer().getLevel(MoonSurface.dimension());
    for (var previous : List.copyOf(SubLevelContainer.getContainer(l).getAllSubLevels()))
      SubLevelContainer.getContainer(l)
          .removeSubLevel(
              previous, dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);
    var p = new BlockPos(30, 280, 30);
    var blocks = new ArrayList<BlockPos>();
    for (int x = 0; x <= 8; x++)
      for (int y = 0; y <= 4; y++)
        for (int z = 0; z <= 4; z++)
          if (x == 0 || x == 4 || x == 8 || y == 0 || y == 4 || z == 0 || z == 4) {
            var at = p.offset(x, y, z);
            l.setBlockAndUpdate(at, Blocks.IRON_BLOCK.defaultBlockState());
            blocks.add(at);
          } else l.removeBlock(p.offset(x, y, z), false);
    var machine = p.offset(2, 1, 2);
    l.setBlockAndUpdate(machine.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
    blocks.add(machine.west());
    l.setBlockAndUpdate(
        machine,
        net.minecraft.core.registries.BuiltInRegistries.BLOCK
            .get(
                net.minecraft.resources.ResourceLocation.parse("create_submarine:oxygene_diffuser"))
            .defaultBlockState());
    blocks.add(machine);
    ((OxygeneDiffuserBlockEntity) l.getBlockEntity(machine))
        .oxygenTank.fill(
            new net.neoforged.neoforge.fluids.FluidStack(
                net.minecraft.core.registries.BuiltInRegistries.FLUID.get(
                    net.minecraft.resources.ResourceLocation.parse("create_submarine:oxygen")),
                10000),
            net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
    ship =
        SubLevelAssemblyHelper.assembleBlocks(
            l, p, blocks, new BoundingBox3i(30, 280, 30, 38, 284, 34));
    ship.setName("ship_sync_81");
    var c = SubLevelContainer.getContainer(l);
    c.physicsSystem().getPipeline().teleport(ship, ANCHOR, new org.joml.Quaterniond());
    ship.updateBoundingBox();
    ship.updateLastPose();
    c.physicsSystem().getPipeline().resetVelocity(ship);
    c.addForceLoadTicket(
        ship,
        dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,
        net.minecraft.util.Unit.INSTANCE);
    diffuser =
        ship.getPlot().getLoadedChunks().stream()
            .flatMap(h -> h.getChunk().getBlockEntities().values().stream())
            .filter(OxygeneDiffuserBlockEntity.class::isInstance)
            .map(OxygeneDiffuserBlockEntity.class::cast)
            .findFirst()
            .orElseThrow();
    var player = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
    player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
    player.setNoGravity(true);
    player.getAbilities().flying = true;
    player.onUpdateAbilities();
    player.teleportTo(l, ANCHOR.x, ANCHOR.y + 5, ANCHOR.z + 14, 180, 10);
  }

  private static void edit(int round) {
    var p = diffuser.getBlockPos();
    var l = ship.getLevel();
    if (round == 0) {
      for (int x = 0; x < 2; x++)
        for (int z = 0; z < 2; z++)
          if (x != 0 || z != 0)
            l.setBlockAndUpdate(p.offset(x, 1, z), Blocks.GOLD_BLOCK.defaultBlockState());
    } else if (round == 1) {
      for (int x = 0; x < 2; x++)
        for (int z = 0; z < 2; z++) if (x != 0 || z != 0) l.removeBlock(p.offset(x, 1, z), false);
    } else if (round == 2) {
      for (int y = 0; y < 3; y++) l.removeBlock(p.offset(-2, y, 0), false);
    } else if (round == 3) {
      for (int y = 0; y < 3; y++)
        l.setBlockAndUpdate(p.offset(-2, y, 0), Blocks.IRON_BLOCK.defaultBlockState());
    } else {
      l.setBlockAndUpdate(p.above().east(), Blocks.GOLD_BLOCK.defaultBlockState());
    }
    snapshot();
    ready = true;
  }

  private static Map<BlockPos, BlockState> blocks(SubLevel s) {
    var result = new HashMap<BlockPos, BlockState>();
    for (var h : s.getPlot().getLoadedChunks()) {
      var c = h.getChunk();
      if (c == null) continue;
      for (int i = 0; i < c.getSections().length; i++) {
        var section = c.getSection(i);

        int by = c.getSectionYFromSectionIndex(i) << 4;
        for (int x = 0; x < 16; x++)
          for (int y = 0; y < 16; y++)
            for (int z = 0; z < 16; z++) {
              var state = section.getBlockState(x, y, z);
              if (!state.isAir())
                result.put(
                    new BlockPos(
                        c.getPos().getMinBlockX() + x, by + y, c.getPos().getMinBlockZ() + z),
                    state);
            }
      }
    }
    return Map.copyOf(result);
  }

  private static void snapshot() {
    var result = new HashMap<UUID, Map<BlockPos, BlockState>>();
    for (var s : SubLevelContainer.getContainer(ship.getLevel()).getAllSubLevels())
      if (s == ship || s.logicalPose().position().distance(ANCHOR) < 100)
        result.put(s.getUniqueId(), blocks(s));
    expected = Map.copyOf(result);
  }

  private static void compare(Minecraft mc) {
    for (var e : expected.entrySet()) {
      var client = SubLevelContainer.getContainer(mc.level).getSubLevel(e.getKey());
      if (client == null) throw new AssertionError("Missing client ship " + e.getKey());
      var actual = blocks(client);
      if (!actual.equals(e.getValue())) {
        var missing = new HashSet<>(e.getValue().keySet());
        missing.removeAll(actual.keySet());
        var ghosts = new HashSet<>(actual.keySet());
        ghosts.removeAll(e.getValue().keySet());
        throw new AssertionError(
            "SHIP_SYNC_MISMATCH round="
                + round
                + " expected="
                + e.getValue().size()
                + " actual="
                + actual.size()
                + " missing="
                + missing
                + " ghosts="
                + ghosts);
      }
    }
    AroundPlanet.LOGGER.info("SHIP_SYNC_MATCH round={} ships={}", round, expected.size());
  }

  private static void server(Minecraft mc, Runnable run) {
    mc.getSingleplayerServer()
        .execute(
            () -> {
              try {
                run.run();
              } catch (Throwable t) {
                failure = t;
              }
            });
  }
}
