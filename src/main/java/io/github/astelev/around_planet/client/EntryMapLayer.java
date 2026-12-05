package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.network.SpaceStatusPayload;
import io.github.astelev.around_planet.space.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class EntryMapLayer {
  private final OrbitMapScreen map;
  private ManeuverPreview previous;
  private SpaceStatusPayload sample;
  private List<EntryForecast.Contact> contacts = List.of();

  EntryMapLayer(OrbitMapScreen map) {
    this.map = map;
  }

  void update(ManeuverPreview preview, SpaceStatusPayload packet) {
    if (previous == preview && sample == packet) return;
    previous = preview;
    sample = packet;
    if (preview == null || packet == null) {
      contacts = List.of();
      return;
    }
    var s = packet.forecast();
    double age = SpaceHud.age(0);
    var settings =
        new EntryForecast.Settings(
            s.spinAngle() + s.spinOmega() * age,
            s.spinOmega(),
            s.top(),
            s.bottom(),
            s.drag(),
            s.handoffSpeed(),
            s.moonAltitude());
    double radius = packet.system() == null ? packet.radius() : packet.system().earthRadius();
    contacts =
        EntryForecast.predict(
            preview,
            ManeuverClient.now(),
            new PlanetGeometry(Math.PI * radius, Math.PI * radius),
            packet.system(),
            settings);
  }

  private SpaceVector display(EntryForecast.Contact contact) {
    return contact
        .position()
        .add(
            OrbitChart.offset(
                sample.system(), contact.primary(), map.viewPrimary(), Math.round(contact.tick())));
  }

  private PlanetGeometry geometry(String primary) {
    double radius =
        sample == null
            ? map.viewRadius()
            : sample.system() == null ? sample.radius() : sample.system().earthRadius();
    if(CelestialSystem.MARS.equals(primary)&&sample!=null&&sample.system()!=null)return MarsSurface.geometry(sample.system());
    return CelestialSystem.MOON.equals(primary) && sample != null && sample.system() != null
        ? MoonSurface.geometry(sample.system())
        : new PlanetGeometry(Math.PI * radius, Math.PI * radius);
  }

  SpaceVector surfacePosition(EntryForecast.Contact contact) {
    return SurfaceMapGeometry.surface(
            geometry(contact.primary()),
            contact.surface(),
            PlanetDaylight.spin(map.getMinecraft().level),
            (CelestialSystem.MOON.equals(contact.primary())||CelestialSystem.MARS.equals(contact.primary())))
        .add(
            OrbitChart.offset(
                sample.system(), contact.primary(), map.viewPrimary(), ManeuverClient.now()));
  }

  SurfaceMapTarget target(String primary, SpaceVector focus) {
    var contact =
        contacts.stream().filter(c -> c.primary().equals(primary)).findFirst().orElse(null);
    return new SurfaceMapTarget(
        primary, geometry(primary), contact == null ? focus : contact.surface(), contact);
  }

  private static Component body(EntryForecast.Contact c) {
    return Component.translatable(
        "around_planet.celestial." + (CelestialSystem.MARS.equals(c.primary())?"mars":CelestialSystem.MOON.equals(c.primary()) ? "moon" : "earth"));
  }

  private Component coordinates(EntryForecast.Contact c) {
    return Component.translatable(
        "around_planet.map.entry_coordinates",
        (long) Math.floor(c.surface().x()),
        Math.round(c.surface().y()),
        (long) Math.floor(c.surface().z()));
  }

  private Component time(EntryForecast.Contact c) {
    return Component.translatable(
        "around_planet.map.point_time",
        String.format(Locale.ROOT, "%.1f", Math.max(0, (c.tick() - ManeuverClient.now()) / 20.0)));
  }

  void markers(GuiGraphics g) {
    for (var c : contacts)
      if (OrbitChart.visible(c.primary(), map.viewPrimary())) {
        map.marker(
            g,
            surfacePosition(c),
            0xff70f1dd,
            Component.translatable("around_planet.map.surface_entry").getString());
        if (map.visible(surfacePosition(c))) {
          var p = map.project(surfacePosition(c));
          PlanetSurfaceMapScreen.drawPin(g, (int) p.x(), (int) p.y());
        }
        map.marker(
            g,
            display(c),
            0xffffae68,
            (c.planned() ? "Δv " : "")
                + Component.translatable("around_planet.map.entry").getString());
      }
  }

  void panel(GuiGraphics g, int left, int top, int right, int bottom) {
    if (previous == null) return;
    var font = map.getMinecraft().font;
    int x = left + 5, y = Math.min(bottom - 27, top + (RendezvousClient.active() ? 90 : 22));
    var lines = new ArrayList<Component>();
    if (contacts.isEmpty()) lines.add(Component.translatable("around_planet.map.entry_none"));
    else {
      var c = contacts.getFirst();
      lines.add(
          Component.translatable(
              "around_planet.map.entry_body",
              body(c),
              String.format(
                  Locale.ROOT, "%.1f", Math.max(0, (c.tick() - ManeuverClient.now()) / 20.0))));
      lines.add(coordinates(c));
    }
    int width =
        Math.min(right - left - 12, lines.stream().mapToInt(font::width).max().orElse(100) + 8);
    g.fill(x - 3, y - 3, x + width, y + lines.size() * 11, 0xd9071422);
    for (var line : lines) {
      g.drawString(
          font,
          font.plainSubstrByWidth(line.getString(), Math.max(1, width - 4)),
          x,
          y,
          contacts.isEmpty() ? 0xffa2afc2 : 0xffffae68,
          false);
      y += 11;
    }
  }

  boolean tooltip(GuiGraphics g, int mx, int my) {
    for (var c : contacts)
      if (OrbitChart.visible(c.primary(), map.viewPrimary()) && map.visible(surfacePosition(c))) {
        var p = map.project(surfacePosition(c));
        if (Math.hypot(p.x() - mx, p.y() - my) <= 10) {
          g.renderComponentTooltip(
              map.getMinecraft().font,
              List.of(
                  Component.translatable("around_planet.map.surface_entry"),
                  coordinates(c),
                  time(c),
                  Component.translatable("around_planet.map.surface_open")),
              mx,
              my);
          return true;
        }
      }
    for (var c : contacts)
      if (OrbitChart.visible(c.primary(), map.viewPrimary()) && map.visible(display(c))) {
        var p = map.project(display(c));
        if (Math.hypot(p.x() - mx, p.y() - my) <= 10) {
          g.fill((int) p.x() - 3, (int) p.y() - 3, (int) p.x() + 4, (int) p.y() + 4, 0xffffff99);
          g.renderComponentTooltip(
              map.getMinecraft().font,
              List.of(
                  Component.translatable("around_planet.map.entry_body_name", body(c)),
                  coordinates(c),
                  time(c),
                  Component.translatable("around_planet.map.entry_hint")),
              mx,
              my);
          return true;
        }
      }
    return false;
  }
}
