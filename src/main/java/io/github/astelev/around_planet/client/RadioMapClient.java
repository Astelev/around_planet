package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.radio.*;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;

@net.neoforged.fml.common.EventBusSubscriber(
    modid = "around_planet",
    value = net.neoforged.api.distmarker.Dist.CLIENT)
public final class RadioMapClient {
  private static List<RadioPayload.Beacon> catalog = List.of();
  private static Class<?> gui;
  private static boolean unavailable, warned;
  private static long lastRequest = -1000;

  private record Focus(Screen screen, RadioPayload.Beacon beacon) {}

  private static Focus pending;

  public static void accept(RadioPayload.Catalog p) {
    catalog = List.copyOf(p.beacons());
  }

  public static List<RadioPayload.Beacon> beacons() {
    return catalog;
  }

  public static String label(RadioPayload.Beacon b) {
    return b.marker().name().isEmpty()
        ? Component.translatable("block.around_planet.radio_relay").getString()
            + " #"
            + b.marker().id().toString().substring(0, 4)
        : b.marker().name();
  }

  private static boolean map(Screen screen) {
    if (screen == null || unavailable || !net.neoforged.fml.ModList.get().isLoaded("xaeroworldmap"))
      return false;
    try {
      if (gui == null) gui = Class.forName("xaero.map.gui.GuiMap");
      return gui.isInstance(screen);
    } catch (ClassNotFoundException | LinkageError e) {
      unavailable = true;
      return false;
    }
  }

  private static Field field(String n) throws ReflectiveOperationException {
    var f = gui.getDeclaredField(n);
    f.setAccessible(true);
    return f;
  }

  private static Object call(Object o, String n, Object... args)
      throws ReflectiveOperationException {
    for (var m : o.getClass().getMethods())
      if (m.getName().equals(n) && m.getParameterCount() == args.length) {
        boolean good = true;
        for (int i = 0; i < args.length; i++)
          if (args[i] != null && !m.getParameterTypes()[i].isInstance(args[i])) good = false;
        if (good) return m.invoke(o, args);
      }
    throw new NoSuchMethodException(n);
  }

  private static Object processor() throws ReflectiveOperationException {
    var s = Class.forName("xaero.map.WorldMapSession").getMethod("getCurrentSession").invoke(null);
    return s == null ? null : call(s, "getMapProcessor");
  }

  private static boolean ready(Object p, Object world) throws ReflectiveOperationException {
    return call(p, "getCurrentWorldId") != null
        && !Boolean.TRUE.equals(call(p, "isWaitingForWorldUpdate"))
        && !Boolean.TRUE.equals(call(p, "isRenderingPaused"))
        && !Boolean.TRUE.equals(call(p, "isCurrentMapLocked"))
        && Boolean.TRUE.equals(call(call(p, "getMapSaveLoad"), "isRegionDetectionComplete"));
  }

  public static boolean center(Screen screen, RadioPayload.Beacon beacon) {
    if (!map(screen)) return false;
    try {
      var p = processor();
      if (p == null) return false;
      var world = call(p, "getMapWorld");
      call(
          world,
          "setCustomDimensionId",
          net.minecraft.resources.ResourceKey.create(
              net.minecraft.core.registries.Registries.DIMENSION, beacon.marker().dimension()));
      call(p, "checkForWorldUpdate");
      field("shouldResetCameraPos").setBoolean(screen, false);
      try {
        field("attachedCamera").setBoolean(null, false);
      } catch (NoSuchFieldException ignored) {
      }
      field("cameraX").setDouble(screen, beacon.marker().x());
      field("cameraZ").setDouble(screen, beacon.marker().z());
      pending = new Focus(screen, beacon);
      return true;
    } catch (ReflectiveOperationException | RuntimeException e) {
      warn(e);
      return false;
    }
  }

  @SubscribeEvent
  public static void init(net.neoforged.neoforge.client.event.ScreenEvent.Init.Post e) {
    if (map(e.getScreen())) {
      var s = e.getScreen();
      e.addListener(
          Button.builder(
                  Component.translatable("around_planet.radio.map_list"),
                  b -> Minecraft.getInstance().setScreen(new RadioLocatorScreen(s)))
              .bounds(Math.max(4, s.width - 168), Math.max(54, s.height - 74), 140, 20)
              .build());
    }
  }

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
    var mc = Minecraft.getInstance();
    if (mc.level == null) return;
    if (pending != null) {
      if (mc.screen != pending.screen()) pending = null;
      else
        try {
          var p = processor();
          if (p != null) {
            var world = call(p, "getMapWorld");
            if (ready(p, world)
                && sameDimension(
                    pending.beacon().marker().dimension(), call(world, "getCurrentDimensionId"))) {
              field("shouldResetCameraPos").setBoolean(mc.screen, false);
              field("cameraX").setDouble(mc.screen, pending.beacon().marker().x());
              field("cameraZ").setDouble(mc.screen, pending.beacon().marker().z());
              pending = null;
            }
          }
        } catch (ReflectiveOperationException | RuntimeException ex) {
          pending = null;
          warn(ex);
        }
    }
    if (map(mc.screen) || mc.screen instanceof RadioLocatorScreen) {
      long now = mc.level.getGameTime();
      if (now < lastRequest || now - lastRequest >= 60) {
        lastRequest = now;
        if (mc.getConnection() != null && mc.getConnection().hasChannel(RadioPayload.Request.TYPE))
          net.neoforged.neoforge.network.PacketDistributor.sendToServer(new RadioPayload.Request());
      }
    }
  }

  @SubscribeEvent
  public static void logout(
      net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) {
    catalog = List.of();
    lastRequest = -1000;
    pending = null;
  }

  @SubscribeEvent
  public static void render(net.neoforged.neoforge.client.event.ScreenEvent.Render.Post e) {
    if (!map(e.getScreen()) || catalog.isEmpty()) return;
    try {
      var p = processor();
      if (p == null
          || Boolean.TRUE.equals(call(p, "isWaitingForWorldUpdate"))
          || Boolean.TRUE.equals(call(p, "isRenderingPaused"))) return;
      var world = call(p, "getMapWorld");
      if (!ready(p, world)) return;
      Object current = call(world, "getCurrentDimensionId");
      var mc = Minecraft.getInstance();
      var screen = e.getScreen();
      double scale = field("scale").getDouble(screen) / mc.getWindow().getGuiScale(),
          cx = field("cameraX").getDouble(screen),
          cz = field("cameraZ").getDouble(screen);
      if (!(scale > 0) || !Double.isFinite(scale)) return;
      var g = e.getGuiGraphics();
      g.pose().pushPose();
      g.pose().translate(0, 0, 972.5);
      g.enableScissor(0, 0, screen.width, screen.height);
      for (var b : catalog) {
        var m = b.marker();
        if (!sameDimension(m.dimension(), current)) continue;
        double sx = screen.width / 2.0 + (m.x() - cx) * scale,
            sy = screen.height / 2.0 + (m.z() - cz) * scale;
        if (sx < 4 || sy < 4 || sx > screen.width - 4 || sy > screen.height - 4) continue;
        int x = (int) sx, y = (int) sy, c = b.online() ? 0xff70f1dd : 0xff9a9da4;
        g.fill(x - 3, y - 3, x + 4, y + 4, 0xee101c28);
        g.fill(x - 1, y - 6, x + 2, y + 5, c);
        g.fill(x - 5, y - 3, x + 6, y - 1, c);
        g.drawString(mc.font, label(b), x + 9, y - 4, c);
        if (Math.abs(e.getMouseX() - x) < 8 && Math.abs(e.getMouseY() - y) < 8)
          g.drawString(
              mc.font,
              (int) Math.floor(m.x())
                  + ", "
                  + (int) Math.floor(m.y())
                  + ", "
                  + (int) Math.floor(m.z()),
              x + 9,
              y + 7,
              c);
      }
      g.disableScissor();
      g.pose().popPose();
    } catch (ReflectiveOperationException | RuntimeException ex) {
      warn(ex);
    }
  }

  static boolean sameDimension(ResourceLocation expected, Object actual) {
    return expected.equals(
        actual instanceof net.minecraft.resources.ResourceKey<?> key ? key.location() : actual);
  }

  private static void warn(Exception e) {
    if (!warned) {
      warned = true;
      AroundPlanet.LOGGER.warn("Xaero radio overlay unavailable", e);
    }
  }

  private RadioMapClient() {}
}
