package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.client.FuelComputerOutlines;
import io.github.astelev.around_planet.fuelcomputer.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Render the real selection on a native physical body, then verify it stops with an empty hand. */
@EventBusSubscriber(modid = "around_planet", value = Dist.CLIENT)
public final class FuelSelectionClientSmoke {
  private static int ticks;
  private static long stopped;

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
    if (!Boolean.getBoolean("around_planet.fuelSelectionSmoke")) return;
    var mc = Minecraft.getInstance();
    if (mc.player == null || mc.getSingleplayerServer() == null) return;
    ticks++;
    if (ticks == 20)
      mc.getSingleplayerServer()
          .execute(
              () -> {
                var player = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                var level = player.serverLevel();
                player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                player.setNoGravity(true);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.teleportTo(level, 6, 202, 10, java.util.Set.of(), 153, 15);
                level.setDayTime(6000);
                level.setWeatherParameters(6000, 0, false, false);
                var p = new BlockPos(0, 200, 0);
                var blocks = new java.util.ArrayList<BlockPos>();
                for (int x = -1; x <= 6; x++)
                  for (int z = -1; z <= 4; z++)
                    level.setBlockAndUpdate(
                        new BlockPos(x, 199, z),
                        net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState());
                for (int x = 0; x < 3; x++)
                  for (int y = 0; y < 2; y++)
                    for (int z = 0; z < 3; z++) {
                      var at = p.offset(x, y, z);
                      level.setBlockAndUpdate(
                          at,
                          io.github.astelev.around_planet.gas.PressureTankRegistry.BLOCK
                              .get()
                              .defaultBlockState());
                      blocks.add(at);
                    }
                ((io.github.astelev.around_planet.gas.PressureTankBlockEntity)
                        level.getBlockEntity(p))
                    .rebuildConnectivity();
                var bridge = p.offset(3, 0, 1);
                level.setBlockAndUpdate(
                    bridge, net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState());
                blocks.add(bridge);
                var ep = p.offset(4, 0, 1);
                level.setBlockAndUpdate(
                    ep,
                    io.github.astelev.around_planet.propulsion.PropulsionRegistry.LIQUID
                        .get()
                        .defaultBlockState());
                blocks.add(ep);
                var body =
                    dev.ryanhcode.sable.api.SubLevelAssemblyHelper.assembleBlocks(
                        level,
                        p,
                        blocks,
                        new dev.ryanhcode.sable.companion.math.BoundingBox3i(0, 200, 0, 4, 201, 2));
                var item = new net.minecraft.world.item.ItemStack(FuelComputerRegistry.ITEM.get());
                boolean tank = false, engine = false;
                for (var chunk : body.getPlot().getLoadedChunks())
                  for (var be : chunk.getChunk().getBlockEntities().values()) {
                    if (!tank
                        && be
                            instanceof
                            io.github.astelev.around_planet.gas.PressureTankBlockEntity) {
                      if (!FuelComputerItem.bind(item, be))
                        throw new AssertionError("Tank binding failed");
                      tank = true;
                    }
                    if (!engine
                        && be
                            instanceof
                            io.github.astelev.around_planet.propulsion.PropulsionBlockEntity) {
                      if (!FuelComputerItem.bind(item, be))
                        throw new AssertionError("Engine binding failed");
                      engine = true;
                    }
                  }
                if (!tank || !engine || FuelComputerItem.targets(item).size() != 2)
                  throw new AssertionError("Incomplete native selection");
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, item);
              });
    if (ticks == 200) {
      if (FuelComputerOutlines.boxesDrawn < 10)
        throw new AssertionError("Physical selection outlines never rendered");
      net.minecraft.client.Screenshot.grab(
          mc.gameDirectory, "fuel-selection-alpha136.png", mc.getMainRenderTarget(), m -> {});
      mc.getSingleplayerServer()
          .execute(
              () ->
                  mc.getSingleplayerServer()
                      .getPlayerList()
                      .getPlayers()
                      .getFirst()
                      .setItemInHand(
                          net.minecraft.world.InteractionHand.MAIN_HAND,
                          net.minecraft.world.item.ItemStack.EMPTY));
    }
    if (ticks == 230) stopped = FuelComputerOutlines.boxesDrawn;
    if (ticks == 250) {
      if (FuelComputerOutlines.boxesDrawn != stopped)
        throw new AssertionError("Outlines continued without a held computer");
      io.github.astelev.around_planet.AroundPlanet.LOGGER.info(
          "FUEL_SELECTION PASS: native body, full tank outline, real render calls, empty-hand"
              + " cleanup");
      mc.stop();
    }
  }
}
