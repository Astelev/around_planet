package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.*;
import io.github.astelev.around_planet.client.*;
import io.github.astelev.around_planet.network.ManeuverPayload;
import io.github.astelev.around_planet.space.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = "around_planet", value = net.neoforged.api.distmarker.Dist.CLIENT)
public final class EntryMapClientSmoke {
  private static final UUID ID = UUID.fromString("00000000-0000-0000-1111-000000000068");
  private static int ticks, phase, start;
  private static volatile Throwable failure;
  private static double firstX;

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
    var mc = Minecraft.getInstance();
    mc.options.pauseOnLostFocus = false;
    ticks++;
    if (failure != null) throw new AssertionError("Entry map fixture", failure);
    if (ticks > 2200) throw new AssertionError("Entry map timeout phase=" + phase);
    if (mc.screen != null
        && (mc.screen.getClass().getSimpleName().contains("Import")
            || mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen)) {
      for (var w : mc.screen.children())
        if (w instanceof net.minecraft.client.gui.components.Button b
            && (b.getMessage().getString().equals("Skip")
                || b.getMessage().getString().contains("I know"))) {
          b.onPress();
          return;
        }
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
            var p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            p.teleportTo(l, 40000, 6144, 0, 0, 0);
            SolarClientSmoke.setup(mc);
            path(mc, false);
          });
      return;
    }
    var status = SpaceHud.current();
    if (status == null || !status.active() || ManeuverClient.current() == null) return;
    if (!(mc.screen instanceof OrbitMapScreen)) {
      mc.setScreen(new OrbitMapScreen());
      start = ticks;
      return;
    }
    if (ticks - start < 35) return;
    var map = (OrbitMapScreen) mc.screen;
    var contacts = contacts(map);
    if (contacts.isEmpty()) return;
    var contact = contacts.getFirst();
    if (phase <= 2 && !contact.primary().equals(CelestialSystem.EARTH)
        || phase == 3 && !contact.primary().equals(CelestialSystem.MOON)) return;
    if (phase == 2 && !contact.planned()) return;
    double expected = phase == 3 ? status.forecast().moonAltitude() : status.forecast().bottom();
    if (Math.abs(contact.surface().y() - expected) > .01)
      throw new AssertionError("Wrong network handoff height " + contact.surface());
    if (!Double.isFinite(contact.surface().x()) || !Double.isFinite(contact.surface().z()))
      throw new AssertionError("Invalid coordinates");
    net.minecraft.client.Screenshot.grab(
        mc.gameDirectory, "entry83-" + phase + ".png", mc.getMainRenderTarget(), m -> {});
    if (phase == 1) {
      firstX = contact.surface().x();
      phase = 2;
      start = ticks;
      server(
          mc,
          () -> {
            var l = mc.getSingleplayerServer().overworld();
            var d = SpaceOrbitData.get(l.getServer());
            d.maneuver(ID, new ManeuverNode(UUID.randomUUID(), l.getGameTime() + 100, 80, 0, 0));
            ManeuverPayload.refresh(l.players().getFirst(), ID);
          });
      return;
    }
    if (phase == 2) {
      if (Math.abs(contact.surface().x() - firstX) < 10)
        throw new AssertionError("Maneuver did not update entry coordinates");
      phase = 3;
      start = ticks;
      server(mc, () -> path(mc, true));
      return;
    }
    AroundPlanet.LOGGER.info(
        "ENTRY_MAP_CLIENT_PASS Earth coordinates; maneuver updates; Moon coordinates; server"
            + " settings protocol; rendered panel and markers");
    mc.stop();
    phase = 4;
  }

  private static void path(Minecraft mc, boolean moon) {
    var l = mc.getSingleplayerServer().overworld();
    var d = SpaceOrbitData.get(l.getServer());
    for (var n : d.maneuvers(ID)) d.removeManeuver(ID, n.id());
    var sys = d.system();
    String primary = moon ? CelestialSystem.MOON : CelestialSystem.EARTH;
    d.put(
        ID,
        new SpaceTrajectory(
            primary,
            l.getGameTime(),
            new SpaceState(
                new SpaceVector(0, sys.radius(primary) + 10000, 0),
                new SpaceVector(moon ? 30 : 100, moon ? -100 : -160, 0)),
            sys.mu(primary)));
    ManeuverPayload.refresh(l.players().getFirst(), ID);
  }

  @SuppressWarnings("unchecked")
  private static List<EntryForecast.Contact> contacts(OrbitMapScreen map) {
    try {
      var layer = OrbitMapScreen.class.getDeclaredField("entryForecast");
      layer.setAccessible(true);
      var entry = layer.get(map);
      var field = entry.getClass().getDeclaredField("contacts");
      field.setAccessible(true);
      return (List<EntryForecast.Contact>) field.get(entry);
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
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
}
