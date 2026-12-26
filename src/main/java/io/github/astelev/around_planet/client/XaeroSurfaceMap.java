package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.AroundPlanet;
import java.lang.reflect.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * Optional, reflection-isolated map adapter. No dependency on Xaero Minimap or persistent
 * waypoints.
 */
@EventBusSubscriber(modid = "around_planet", value = Dist.CLIENT)
public final class XaeroSurfaceMap {
  private record View(
      Screen screen,
      Screen parent,
      SurfaceMapTarget target,
      Object processor,
      Object world,
      Object oldDimension,
      boolean attached,
      Object level) {}

  private static View active;
  private static Class<?> gui;
  private static boolean warned;
  private static boolean centered;

  private static Field field(String name) throws ReflectiveOperationException {
    var f = gui.getDeclaredField(name);
    f.setAccessible(true);
    return f;
  }

  private static boolean attached() throws ReflectiveOperationException {
    try {
      return field("attachedCamera").getBoolean(null);
    } catch (NoSuchFieldException oldVersion) {
      return false;
    }
  }

  private static void attached(boolean value) throws ReflectiveOperationException {
    try {
      field("attachedCamera").setBoolean(null, value);
    } catch (NoSuchFieldException oldVersion) {
      /* 1.40 has no follow-camera option. */
    }
  }

  private static Object call(Object receiver, String name, Object... args)
      throws ReflectiveOperationException {
    for (var method : receiver.getClass().getMethods())
      if (method.getName().equals(name) && method.getParameterCount() == args.length) {
        boolean matches = true;
        for (int i = 0; i < args.length; i++)
          if (args[i] != null && !method.getParameterTypes()[i].isInstance(args[i])) {
            matches = false;
            break;
          }
        if (matches) return method.invoke(receiver, args);
      }
    throw new NoSuchMethodException(receiver.getClass().getName() + "." + name);
  }

  public static boolean open(Screen parent, SurfaceMapTarget target) {
    if (!net.neoforged.fml.ModList.get().isLoaded("xaeroworldmap")) return false;
    if (active != null) restore();
    var mc = Minecraft.getInstance();
    Object world = null, old = null;
    boolean changed = false, attached = false;
    try {
      gui = Class.forName("xaero.map.gui.GuiMap");
      // Validate projection fields before changing any native view settings.
      for (var name : new String[] {"cameraX", "cameraZ", "scale", "shouldResetCameraPos"})
        field(name);
      var session =
          Class.forName("xaero.map.WorldMapSession").getMethod("getCurrentSession").invoke(null);
      if (session == null) return false;
      var processor = call(session, "getMapProcessor");
      world = call(processor, "getMapWorld");
      if (world == null) return false;
      old = call(world, "getCustomDimensionId");
      attached = attached();
      var screen =
          (Screen)
              gui.getConstructor(
                      Screen.class,
                      Screen.class,
                      Class.forName("xaero.map.MapProcessor"),
                      net.minecraft.world.entity.Entity.class)
                  .newInstance(parent, parent, processor, mc.player);
      processor.getClass().getMethod("checkForWorldUpdate");
      call(world, "setCustomDimensionId", target.dimension());
      changed = true;
      // Same public route as Xaero's own dimension dropdown; no lock nesting or worker edits.
      call(processor, "checkForWorldUpdate");
      active = new View(screen, parent, target, processor, world, old, attached, mc.level);
      centered = false;
      mc.setScreen(screen);
      attached(false);
      field("shouldResetCameraPos").setBoolean(screen, false);
      field("cameraX").setDouble(screen, target.focus().x());
      field("cameraZ").setDouble(screen, target.focus().z());
      return true;
    } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
      if (changed && world != null)
        try {
          call(world, "setCustomDimensionId", old);
          call(call(world, "getMapProcessor"), "checkForWorldUpdate");
          attached(attached);
        } catch (ReflectiveOperationException ignored) {
        }
      active = null;
      if (!warned) {
        warned = true;
        AroundPlanet.LOGGER.warn("Xaero surface map unavailable; using planet atlas", failure);
      }
      return false;
    }
  }

  private static void restore() {
    var view = active;
    if (view == null) return;
    active = null;
    try {
      call(view.world(), "setCustomDimensionId", view.oldDimension());
      if (Minecraft.getInstance().level == view.level())
        call(view.processor(), "checkForWorldUpdate");
      attached(view.attached());
    } catch (ReflectiveOperationException | RuntimeException e) {
      AroundPlanet.LOGGER.warn("Could not restore Xaero view", e);
    }
  }

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
    var mc = Minecraft.getInstance();
    if (active != null
        && (mc.level != active.level() || mc.screen == null || mc.screen == active.parent()))
      restore();
  }

  @SubscribeEvent
  public static void logout(
      net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
    restore();
  }

  @SubscribeEvent
  public static void render(net.neoforged.neoforge.client.event.ScreenEvent.Render.Post event) {
    var view = active;
    if (view == null || event.getScreen() != view.screen()) return;
    try {
      if (!view.target().dimension().equals(call(view.world(), "getCurrentDimensionId"))) return;
      boolean confirmed =
          call(view.processor(), "getCurrentWorldId") != null
              && !Boolean.TRUE.equals(call(view.processor(), "isWaitingForWorldUpdate"))
              && !Boolean.TRUE.equals(call(view.processor(), "isRenderingPaused"))
              && !Boolean.TRUE.equals(call(view.processor(), "isCurrentMapLocked"))
              && Boolean.TRUE.equals(
                  call(call(view.processor(), "getMapSaveLoad"), "isRegionDetectionComplete"));
      if (confirmed && !centered) {
        field("shouldResetCameraPos").setBoolean(view.screen(), false);
        attached(false);
        field("cameraX").setDouble(view.screen(), view.target().focus().x());
        field("cameraZ").setDouble(view.screen(), view.target().focus().z());
        centered = true;
        return; // The next frame renders the native map at this exact camera position.
      }
      if (view.target().entry() == null) return;
      var mc = Minecraft.getInstance();
      double s = field("scale").getDouble(view.screen()) / mc.getWindow().getGuiScale();
      int x =
          (int)
              (mc.getWindow().getWidth() / mc.getWindow().getGuiScale() / 2
                  + (view.target().entry().surface().x()
                          - field("cameraX").getDouble(view.screen()))
                      * s);
      int y =
          (int)
              (mc.getWindow().getHeight() / mc.getWindow().getGuiScale() / 2
                  + (view.target().entry().surface().z()
                          - field("cameraZ").getDouble(view.screen()))
                      * s);
      var g = event.getGuiGraphics();
      g.pose().pushPose();
      // Xaero draws its map at Z=971 and controls at Z=973.
      g.pose().translate(0, 0, 972.5);
      if (confirmed && x >= 0 && y >= 0 && x < view.screen().width && y < view.screen().height) {
        PlanetSurfaceMapScreen.drawPin(g, x, y);
        g.drawString(
            mc.font,
            Component.translatable("around_planet.map.surface_entry"),
            x + 8,
            y - 4,
            0xff70f1dd);
      }
      g.fill(
          8,
          view.screen().height - 31,
          Math.min(view.screen().width - 8, mc.font.width(view.target().coordinates()) + 16),
          view.screen().height - 17,
          0xd9071422);
      g.drawString(mc.font, view.target().coordinates(), 12, view.screen().height - 28, 0xff70f1dd);
      g.pose().popPose();
    } catch (ReflectiveOperationException | RuntimeException e) {
      if (!warned) {
        warned = true;
        AroundPlanet.LOGGER.warn("Xaero entry marker unavailable", e);
      }
    }
  }

  private XaeroSurfaceMap() {}
}
