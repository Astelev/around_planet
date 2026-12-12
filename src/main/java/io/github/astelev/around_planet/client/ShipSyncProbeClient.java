package io.github.astelev.around_planet.client;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.compat.ShipSyncProbe;
import io.github.astelev.around_planet.network.ShipSyncProbePayload;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class ShipSyncProbeClient {
  public static long reports;
  public static int lastDifferences;

  public static void accept(ShipSyncProbePayload packet) {
    var mc = Minecraft.getInstance();
    if (mc.player == null
        || mc.level == null
        || !mc.level.dimension().location().equals(packet.dimension())) return;
    var container = SubLevelContainer.getContainer(mc.level);
    if (container == null) return;
    int differences = 0;
    boolean complete = packet.complete();
    var serverIds = new HashSet<UUID>();
    for (var record : packet.ships()) {
      serverIds.add(record.id());
      var ship = container.getSubLevel(record.id());
      if (ship == null) {
        differences++;
        AroundPlanet.LOGGER.warn(
            "[AP-SHIP-SYNC] side=client ship={} state=MISSING_SHIP", record.id());
        continue;
      }
      var client = ShipSyncProbe.capture(ship);
      complete &= record.complete() && client.complete();
      var actual = new HashMap<Long, ShipSyncProbePayload.Section>();
      for (var section : client.sections()) actual.put(section.position(), section);
      int before = differences;
      for (var section : record.sections()) {
        var local = actual.remove(section.position());
        if (local == null && !client.complete()) {
          AroundPlanet.LOGGER.info(
              "[AP-SHIP-SYNC] ship={} section={} state=UNSAMPLED",
              record.id(),
              net.minecraft.core.SectionPos.of(section.position()));
          continue;
        }
        if (local == null || local.hash() != section.hash() || local.blocks() != section.blocks()) {
          differences++;
          AroundPlanet.LOGGER.warn(
              "[AP-SHIP-SYNC] ship={} section={} state=MISMATCH serverBlocks={} clientBlocks={}"
                  + " serverHash={} clientHash={}",
              record.id(),
              net.minecraft.core.SectionPos.of(section.position()),
              section.blocks(),
              local == null ? 0 : local.blocks(),
              Long.toUnsignedString(section.hash(), 16),
              local == null ? "empty" : Long.toUnsignedString(local.hash(), 16));
        }
      }
      if (record.complete())
        for (var extra : actual.values()) {
          differences++;
          AroundPlanet.LOGGER.warn(
              "[AP-SHIP-SYNC] ship={} section={} state=CLIENT_ONLY_BLOCKS count={}",
              record.id(),
              net.minecraft.core.SectionPos.of(extra.position()),
              extra.blocks());
        }
      AroundPlanet.LOGGER.info(
          "[AP-SHIP-SYNC] side=client ship={} state={} differingSections={}",
          record.id(),
          differences == before ? "MATCH" : "MISMATCH",
          differences - before);
    }
    if (packet.complete())
      for (var ship : container.getAllSubLevels())
        if (!ship.isRemoved()
            && !serverIds.contains(ship.getUniqueId())
            && ShipSyncProbe.distance(ship, packet.origin()) <= 32 * 32) {
          differences++;
          AroundPlanet.LOGGER.warn(
              "[AP-SHIP-SYNC] side=client ship={} state=CLIENT_ONLY_SHIP", ship.getUniqueId());
        }
    reports++;
    lastDifferences = differences;
    mc.player.sendSystemMessage(
        Component.literal(
            "AP-SHIP-SYNC: "
                + packet.ships().size()
                + " ships, differences="
                + differences
                + (complete ? "" : " (partial scan)")
                + ". Details: latest.log. World blocks were not updated."));
  }

  private ShipSyncProbeClient() {}
}
