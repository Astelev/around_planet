package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.client.*;
import io.github.astelev.around_planet.radio.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;

@net.neoforged.fml.common.EventBusSubscriber(
    modid = "around_planet",
    value = net.neoforged.api.distmarker.Dist.CLIENT)
public final class RecoveryClientSmoke {
  private static int ticks, phase, start;
  private static volatile Throwable failure;
  private static Screen map;
  private static RadioPayload.Beacon beacon;
  private static io.github.astelev.around_planet.fuelcomputer.FuelComputerBlockEntity
      screenComputer;
  private static net.minecraft.nbt.CompoundTag layoutReport;

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e)
      throws Exception {
    if (!Boolean.getBoolean("around_planet.recoverySmoke")) return;
    var mc = Minecraft.getInstance();
    mc.options.pauseOnLostFocus = false;
    ticks++;
    if (failure != null) throw new AssertionError("Recovery fixture", failure);
    if (ticks > 3000)
      throw new AssertionError("Recovery smoke timeout phase=" + phase + " screen=" + mc.screen);
    if (mc.screen != null
        && (mc.screen.getClass().getSimpleName().contains("Import")
            || mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen))
      for (var w : mc.screen.children())
        if (w instanceof Button b
            && (b.getMessage().getString().equals("Skip")
                || b.getMessage().getString().contains("I know"))) {
          b.onPress();
          return;
        }
    if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null || ticks < 100)
      return;
    if (phase == 0) {
      phase = 1;
      start = ticks;
      mc.getSingleplayerServer()
          .execute(
              () -> {
                try {
                  var l = mc.getSingleplayerServer().overworld();
                  var p = new BlockPos(64, 200, 64);
                  l.setBlockAndUpdate(p, RadioRegistry.BLOCK.get().defaultBlockState());
                  ((RadioRelayBlockEntity) l.getBlockEntity(p))
                      .configure("Recovery smoke", 131072, false);
                  l.setBlockAndUpdate(
                      p.east(),
                      io.github.astelev.around_planet.fuelcomputer.FuelComputerRegistry.BLOCK
                          .get()
                          .defaultBlockState());
                  var player = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                  player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                  player.teleportTo(l, 64, 204, 74, 0, 0);
                  player.setNoGravity(true);
                } catch (Throwable t) {
                  failure = t;
                }
              });
      return;
    }
    if (phase == 1 && ticks - start > 80) {
      var session =
          Class.forName("xaero.map.WorldMapSession").getMethod("getCurrentSession").invoke(null);
      if (session == null) return;
      var processor = session.getClass().getMethod("getMapProcessor").invoke(session);
      var cls = Class.forName("xaero.map.gui.GuiMap");
      map =
          (Screen)
              cls.getConstructor(
                      Screen.class,
                      Screen.class,
                      Class.forName("xaero.map.MapProcessor"),
                      net.minecraft.world.entity.Entity.class)
                  .newInstance(null, null, processor, mc.player);
      mc.setScreen(map);
      phase = 2;
      start = ticks;
      return;
    }
    if (phase == 2) {
      for (var w : mc.screen.children())
        if (w instanceof Button b
            && b.visible
            && b.active
            && b.getMessage().getString().equals("Confirm")) {
          b.onPress();
          return;
        }
      beacon =
          RadioMapClient.beacons().stream()
              .filter(b -> b.marker().name().equals("Recovery smoke"))
              .findFirst()
              .orElse(null);
      if (beacon == null || ticks - start < 100) return;
      if (!RadioMapClient.center(map, beacon))
        throw new AssertionError("Relay list cannot focus coordinate");
      phase = 3;
      start = ticks;
      return;
    }
    if (phase == 3 && ticks - start > 120) {
      var processor = map.getClass().getMethod("getMapProcessor").invoke(map);
      var world = processor.getClass().getMethod("getMapWorld").invoke(processor);
      if (!world
          .getClass()
          .getMethod("getCurrentDimensionId")
          .invoke(world)
          .equals(net.minecraft.world.level.Level.OVERWORLD))
        throw new AssertionError("Wrong map dimension");
      if (Math.abs(number(map, "cameraX") - beacon.marker().x()) > 1
          || Math.abs(number(map, "cameraZ") - beacon.marker().z()) > 1)
        throw new AssertionError("Relay list focus lost");
      var button =
          map.children().stream()
              .filter(Button.class::isInstance)
              .map(Button.class::cast)
              .filter(
                  b ->
                      b.getMessage().equals(Component.translatable("around_planet.radio.map_list")))
              .findFirst()
              .orElseThrow();
      if (button.getY() < map.height / 2 || button.getX() + button.getWidth() > map.width - 20)
        throw new AssertionError("Relay button overlaps compass or Xaero toolbar");
      net.minecraft.client.Screenshot.grab(
          mc.gameDirectory, "radio146-map.png", mc.getMainRenderTarget(), m -> {});
      try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
        int found = 0;
        for (int y = image.getHeight() / 2 - 22; y <= image.getHeight() / 2 + 22; y++)
          for (int x = image.getWidth() / 2 - 22; x <= image.getWidth() / 2 + 22; x++) {
            int c = image.getPixelRGBA(x, y);
            if ((c & 255) > 70 && (c & 255) < 180 && (c >> 8 & 255) > 200 && (c >> 16 & 255) > 170)
              found++;
          }
        if (found < 4)
          throw new AssertionError("Relay pin is not drawn at focused coordinate: pixels=" + found);
      }
      var be =
          (io.github.astelev.around_planet.fuelcomputer.FuelComputerBlockEntity)
              mc.level.getBlockEntity(new BlockPos(65, 200, 64));
      if (be == null) throw new AssertionError("Computer fixture not received");
      be.report.putString("Status", "ready");
      be.report.putDouble("DeltaV", 1100);
      be.report.putDouble("WetMass", 4000);
      be.report.putDouble("FinalMass", 1300);
      be.report.putBoolean("RequestedReachable", true);
      be.report.putDouble("RequestedDeltaV", 500);
      be.report.putDouble("RequestedBurnSeconds", 157.4);
      be.report.putDouble("RequestedBurnedMass", 1574);
      be.report.putDouble("RequestedEndMass", 2426);
      screenComputer = be;
      layoutReport = be.report.copy();
      mc.setScreen(new FuelComputerScreen(be));
      phase = 4;
      start = ticks;
      return;
    }
    if (phase == 4) screenComputer.report = layoutReport.copy();
    if (phase == 4 && ticks - start > 20) {
      if (!(mc.screen instanceof FuelComputerScreen))
        throw new AssertionError("Fuel computer screen unexpectedly closed");
      for (var w : mc.screen.children())
        if (w instanceof net.minecraft.client.gui.components.AbstractWidget b)
          if (b.getX() < 0
              || b.getY() < 0
              || b.getRight() > mc.screen.width
              || b.getBottom() > mc.screen.height)
            throw new AssertionError("Fuel computer widget outside viewport");
      net.minecraft.client.Screenshot.grab(
          mc.gameDirectory, "fuel146-plan.png", mc.getMainRenderTarget(), m -> {});
      AroundPlanet.LOGGER.info(
          "RECOVERY_CLIENT_PASS Xaero relay pin rendered; focus and dimension; lower button;"
              + " requested burn screen initialized");
      mc.stop();
      phase = 5;
    }
  }

  private static double number(Object o, String n) throws Exception {
    var f = o.getClass().getDeclaredField(n);
    f.setAccessible(true);
    return f.getDouble(o);
  }
}
