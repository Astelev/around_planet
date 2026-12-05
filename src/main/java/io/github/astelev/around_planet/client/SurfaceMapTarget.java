package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.space.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** A temporary forecast snapshot; no saved Xaero waypoints or world chunks are changed. */
@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet", value=net.neoforged.api.distmarker.Dist.CLIENT)
public record SurfaceMapTarget(
    String primary, PlanetGeometry planet, SpaceVector focus, EntryForecast.Contact entry) {
  public ResourceKey<Level> dimension() {
    return CelestialSystem.MARS.equals(primary)?MarsSurface.dimension():CelestialSystem.MOON.equals(primary) ? MoonSurface.dimension() : Level.OVERWORLD;
  }

  public Component name() {
    return Component.translatable(
        "around_planet.celestial." + (CelestialSystem.MARS.equals(primary)?"mars":CelestialSystem.MOON.equals(primary) ? "moon" : "earth"));
  }

  public Component coordinates() {
    var p = entry == null ? focus : entry.surface();
    return Component.translatable(
        "around_planet.map.entry_coordinates",
        (long) Math.floor(p.x()),
        Math.round(p.y()),
        (long) Math.floor(p.z()));
  }

  private static net.minecraft.client.gui.screens.Screen suspendedParent;
  private static net.minecraft.client.multiplayer.ClientLevel suspendedLevel;
  private static int keepAlive;

  @net.neoforged.bus.api.SubscribeEvent
  public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
    if (suspendedParent == null) return;
    var mc = net.minecraft.client.Minecraft.getInstance();
    if (mc.level != suspendedLevel || mc.screen == null || mc.player == null) {
      suspendedParent = null;
      suspendedLevel = null;
      SpaceMapCatalog.subscribe(false);
    } else if (mc.screen == suspendedParent) {
      suspendedParent = null;
      suspendedLevel = null;
    } else if (++keepAlive >= 40) {
      keepAlive = 0;
      SpaceMapCatalog.subscribe(true);
    }
  }

  public static void open(net.minecraft.client.gui.screens.Screen parent, SurfaceMapTarget target) {
    // The surface viewer is a child of the orbital screen, not the end of its
    // server-granted planner/telescope session. Keep the normal lease alive.
    suspendedParent = parent;
    suspendedLevel = net.minecraft.client.Minecraft.getInstance().level;
    keepAlive = 0;
    if (!XaeroSurfaceMap.open(parent, target))
      net.minecraft.client.Minecraft.getInstance()
          .setScreen(new PlanetSurfaceMapScreen(parent, target));
  }
}
