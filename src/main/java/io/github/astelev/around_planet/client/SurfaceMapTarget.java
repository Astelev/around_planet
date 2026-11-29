package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.space.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** A temporary forecast snapshot; no saved Xaero waypoints or world chunks are changed. */
public record SurfaceMapTarget(
    String primary, PlanetGeometry planet, SpaceVector focus, EntryForecast.Contact entry) {
  public ResourceKey<Level> dimension() {
    return CelestialSystem.MOON.equals(primary) ? MoonSurface.dimension() : Level.OVERWORLD;
  }

  public Component name() {
    return Component.translatable(
        "around_planet.celestial." + (CelestialSystem.MOON.equals(primary) ? "moon" : "earth"));
  }

  public Component coordinates() {
    var p = entry == null ? focus : entry.surface();
    return Component.translatable(
        "around_planet.map.entry_coordinates",
        (long) Math.floor(p.x()),
        Math.round(p.y()),
        (long) Math.floor(p.z()));
  }

  public static void open(net.minecraft.client.gui.screens.Screen parent, SurfaceMapTarget target) {
    if (!XaeroSurfaceMap.open(parent, target))
      net.minecraft.client.Minecraft.getInstance()
          .setScreen(new PlanetSurfaceMapScreen(parent, target));
  }
}
