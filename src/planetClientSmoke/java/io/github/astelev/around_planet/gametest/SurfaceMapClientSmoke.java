package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.*;
import io.github.astelev.around_planet.client.*;
import io.github.astelev.around_planet.network.ManeuverPayload;
import io.github.astelev.around_planet.space.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.SubscribeEvent;

@net.neoforged.fml.common.EventBusSubscriber(
    modid = "around_planet",
    value = net.neoforged.api.distmarker.Dist.CLIENT)
public final class SurfaceMapClientSmoke {
  private static final UUID ID = UUID.fromString("00000000-0000-0000-1111-000000000068");
  private static int ticks, phase, start;
  private static volatile Throwable failure;
  private static OrbitMapScreen parent;
  private static boolean moon;
  private static Object savedWorld, savedDimension;

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
    var mc = Minecraft.getInstance();
    mc.options.pauseOnLostFocus = false;
    ticks++;
    if (failure != null) throw new AssertionError("Surface map fixture", failure);
    if (ticks > 2600) throw new AssertionError("Surface map timeout phase=" + phase);
    if (mc.screen != null
        && (mc.screen.getClass().getSimpleName().contains("Import")
            || mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen))
      for (var w : mc.screen.children())
        if (w instanceof net.minecraft.client.gui.components.Button b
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
      server(
          mc,
          () -> {
            var l = mc.getSingleplayerServer().overworld();
            mc.getSingleplayerServer()
                .getPlayerList()
                .getPlayers()
                .getFirst()
                .teleportTo(l, 40000, 6144, 0, 0, 0);
            SolarClientSmoke.setup(mc);
            l.getGameRules()
                .getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT)
                .set(true, l.getServer());
            path(mc, false);
          });
      return;
    }
    if (phase == 1) {
      if (SpaceHud.current() == null
          || !SpaceHud.current().active()
          || ManeuverClient.current() == null) return;
      if (!(mc.screen instanceof OrbitMapScreen)) {
        mc.setScreen(new OrbitMapScreen());
        start = ticks;
        return;
      }
      if (ticks - start < 35) return;
      var map = (OrbitMapScreen) mc.screen;
      var entry = field(map, "entryForecast");
      var list = (List<?>) field(entry, "contacts");
      if (list.isEmpty()) return;
      var contact = (EntryForecast.Contact) list.getFirst();
      if (moon != contact.primary().equals(CelestialSystem.MOON)) return;
      var method = entry.getClass().getDeclaredMethods();
      SpaceVector site = null;
      try {
        var m = entry.getClass().getDeclaredMethod("surfacePosition", EntryForecast.Contact.class);
        m.setAccessible(true);
        site = (SpaceVector) m.invoke(entry, contact);
      } catch (ReflectiveOperationException x) {
        throw new AssertionError(x);
      }
      double r =
          moon
              ? ManeuverClient.current().system().moonRadius()
              : ManeuverClient.current().system().earthRadius();
      require(Math.abs(site.length() - r) < 1, "Surface pin is not on present globe");
      var camera = (OrbitCamera) field(map, "camera");
      var right = new SpaceVector(-site.y(), site.x(), 0);
      camera.fit(new SpaceState(right, SpaceVector.ZERO), r * 1.6);
      camera.pitch = 0;
      camera.yaw = 0;
      parent = map;
      phase = 2;
      start = ticks;
      return;
    }
    if (phase == 2) {
      if (ticks - start < 10) return;
      shot(mc, "surface84-globe-" + moon + ".png");
      var project = OrbitMapScreen.class.getDeclaredMethods();
      double x, y;
      try {
        var m = OrbitMapScreen.class.getDeclaredMethod("project", SpaceVector.class);
        m.setAccessible(true);
        var p = (OrbitCamera.Point) m.invoke(parent, SpaceVector.ZERO);
        x = p.x();
        y = p.y();
      } catch (ReflectiveOperationException z) {
        throw new AssertionError(z);
      }
      parent.mouseClicked(x, y, 0);
      parent.mouseReleased(x, y, 0);
      phase = 3;
      start = ticks;
      return;
    }
    if (phase == 3) {
      if (ticks - start > 10
          && mc.screen != null
          && mc.screen.getClass().getName().equals("xaero.map.gui.GuiMap"))
        for (var widget : mc.screen.children())
          if (widget instanceof net.minecraft.client.gui.components.Button button
              && button.visible
              && button.active
              && button.getMessage().getString().equals("Confirm")) {
            button.onPress();
            start = ticks;
            return;
          }
      if (ticks - start < 70) return;
      boolean xaero = net.neoforged.fml.ModList.get().isLoaded("xaeroworldmap");
      require(
          mc.level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD),
          "Opening map teleported the player");
      if (xaero) {
        require(
            mc.screen.getClass().getName().equals("xaero.map.gui.GuiMap"),
            "Expected Xaero map, got " + mc.screen.getClass());
        try {
          var processor = mc.screen.getClass().getMethod("getMapProcessor").invoke(mc.screen);
          var world = processor.getClass().getMethod("getMapWorld").invoke(processor);
          var dim = world.getClass().getMethod("getCurrentDimensionId").invoke(world);
          require(
              dim.equals(
                  moon ? MoonSurface.dimension() : net.minecraft.world.level.Level.OVERWORLD),
              "Wrong viewed dimension: " + dim);
        } catch (ReflectiveOperationException z) {
          throw new AssertionError(z);
        }
      } else require(mc.screen instanceof PlanetSurfaceMapScreen, "Fallback atlas did not open");
      shot(mc, "surface84-debug-" + moon + ".png");
      try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
        int found = 0;
        for (int dy = -14; dy <= 14; dy++)
          for (int dx = -14; dx <= 14; dx++) {
            int c = image.getPixelRGBA(image.getWidth() / 2 + dx, image.getHeight() / 2 + dy);
            if ((c & 255) > 60 && (c & 255) < 160 && (c >> 8 & 255) > 210 && (c >> 16 & 255) > 170)
              found++;
          }
        if (xaero) require(found > 2, "Xaero entry pin not drawn at focused coordinate");
        else {
          int bright = 0;
          for (int y = 10; y < 55; y++)
            for (int x = 10; x < image.getWidth() / 3; x++) {
              int pixel = image.getPixelRGBA(x, y);
              if ((pixel & 255) > 180 && (pixel >> 8 & 255) > 180 && (pixel >> 16 & 255) > 180)
                bright++;
            }
          require(bright > 10, "Fallback map title was blurred by the default screen background");
        }
      }
      if (xaero)
        try {
          var f = XaeroSurfaceMap.class.getDeclaredField("active");
          f.setAccessible(true);
          var view = f.get(null);
          savedWorld = field(view, "world");
          savedDimension = field(view, "oldDimension");
        } catch (ReflectiveOperationException z) {
          throw new AssertionError(z);
        }
      shot(mc, "surface84-map-" + moon + ".png");
      mc.setScreen(parent);
      phase = 4;
      start = ticks;
      return;
    }
    if (phase == 4) {
      if (ticks - start < 15) return;
      if (net.neoforged.fml.ModList.get().isLoaded("xaeroworldmap"))
        try {
          var f = XaeroSurfaceMap.class.getDeclaredField("active");
          f.setAccessible(true);
          require(f.get(null) == null, "Temporary pin survived leaving Xaero");
          require(
              Objects.equals(
                  savedDimension,
                  savedWorld.getClass().getMethod("getCustomDimensionId").invoke(savedWorld)),
              "Previous dimension selection was not restored");
        } catch (ReflectiveOperationException z) {
          throw new AssertionError(z);
        }
      if (!moon) {
        moon = true;
        phase = 1;
        start = ticks;
        server(mc, () -> path(mc, true));
        return;
      }
      AroundPlanet.LOGGER.info(
          "SURFACE_MAP_CLIENT_PASS optionalXaero={} Earth and Moon; globe click; correct dimension"
              + " without teleport; entry overlay; return to orbit map",
          net.neoforged.fml.ModList.get().isLoaded("xaeroworldmap"));
      mc.stop();
      phase = 5;
    }
  }

  private static Object field(Object receiver, String name) {
    try {
      var f = receiver.getClass().getDeclaredField(name);
      f.setAccessible(true);
      return f.get(receiver);
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
  }

  private static void path(Minecraft mc, boolean moon) {
    var l = mc.getSingleplayerServer().overworld();
    var d = SpaceOrbitData.get(l.getServer());
    var sys = d.system();
    String p = moon ? CelestialSystem.MOON : CelestialSystem.EARTH;
    d.put(
        ID,
        new SpaceTrajectory(
            p,
            l.getGameTime(),
            new SpaceState(
                new SpaceVector(0, sys.radius(p) + 10000, 0),
                new SpaceVector(moon ? 30 : 100, moon ? -100 : -160, 0)),
            sys.mu(p)));
    ManeuverPayload.refresh(l.players().getFirst(), ID);
  }

  private static void shot(Minecraft mc, String name) {
    net.minecraft.client.Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), m -> {});
  }

  private static void server(Minecraft mc, Runnable task) {
    mc.getSingleplayerServer()
        .execute(
            () -> {
              try {
                task.run();
              } catch (Throwable t) {
                failure = t;
              }
            });
  }

  private static void require(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
  }
}
