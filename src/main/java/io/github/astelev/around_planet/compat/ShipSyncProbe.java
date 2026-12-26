package io.github.astelev.around_planet.compat;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.SubLevel;
import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.network.ShipSyncProbePayload;
import java.util.*;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Raw storage reads bypass Deep Seas visual occlusion and never request missing chunks. */
public final class ShipSyncProbe {
  private static final Map<ServerPlayer, Long> LAST = new WeakHashMap<>();

  public static double distance(SubLevel ship, Vec3 at) {
    var b = ship.boundingBox();
    double x = Math.max(b.minX() - at.x, Math.max(0, at.x - b.maxX())),
        y = Math.max(b.minY() - at.y, Math.max(0, at.y - b.maxY())),
        z = Math.max(b.minZ() - at.z, Math.max(0, at.z - b.maxZ()));
    return x * x + y * y + z * z;
  }

  public static ShipSyncProbePayload.Section fingerprint(long position, LevelChunkSection section) {
    long hash = 0xcbf29ce484222325L;
    int blocks = 0;
    for (int x = 0; x < 16; x++)
      for (int y = 0; y < 16; y++)
        for (int z = 0; z < 16; z++) {
          var state = section.getBlockState(x, y, z);
          if (!state.isAir()) blocks++;
          hash = (hash ^ Block.getId(state)) * 0x100000001b3L;
        }
    return new ShipSyncProbePayload.Section(position, hash, blocks);
  }

  public static ShipSyncProbePayload.Ship capture(SubLevel ship) {
    var sections = new ArrayList<ShipSyncProbePayload.Section>();
    boolean complete = true;
    int scanned = 0;
    outer:
    for (var holder : ship.getPlot().getLoadedChunks()) {
      var chunk = holder.getChunk();
      if (chunk == null) {
        complete = false;
        continue;
      }
      for (int i = 0; i < chunk.getSections().length; i++) {
        var section = chunk.getSection(i);
        if (scanned++ == ShipSyncProbePayload.MAX_SECTIONS) {
          complete = false;
          break outer;
        }
        long position =
            SectionPos.of(chunk.getPos(), chunk.getSectionYFromSectionIndex(i)).asLong();
        var sample = fingerprint(position, section);
        if (section.hasOnlyAir() != (sample.blocks() == 0))
          AroundPlanet.LOGGER.warn(
              "[AP-SHIP-SYNC] side={} ship={} section={} state=EMPTY_METADATA_MISMATCH"
                  + " cachedEmpty={} rawBlocks={}",
              ship.getLevel().isClientSide ? "client" : "server",
              ship.getUniqueId(),
              SectionPos.of(position),
              section.hasOnlyAir(),
              sample.blocks());
        if (sample.blocks() > 0) sections.add(sample);
      }
    }
    return new ShipSyncProbePayload.Ship(ship.getUniqueId(), complete, List.copyOf(sections));
  }

  public static int send(ServerPlayer player) {
    if (!player.connection.hasChannel(ShipSyncProbePayload.TYPE)) {
      player.sendSystemMessage(
          net.minecraft.network.chat.Component.literal(
              "Ship sync probe is unavailable on this client."));
      return 0;
    }
    long now = System.nanoTime();
    var last = LAST.get(player);
    if (last != null && now - last < 1_000_000_000L) {
      player.sendSystemMessage(
          net.minecraft.network.chat.Component.literal(
              "Wait a second before repeating the probe."));
      return 0;
    }
    LAST.put(player, now);
    var container = SubLevelContainer.getContainer(player.serverLevel());
    if (container == null) return 0;
    var nearby =
        container.getAllSubLevels().stream()
            .filter(s -> !s.isRemoved() && distance(s, player.position()) <= 32 * 32)
            .sorted(Comparator.comparingDouble(s -> distance(s, player.position())))
            .toList();
    var records =
        nearby.stream().limit(ShipSyncProbePayload.MAX_SHIPS).map(ShipSyncProbe::capture).toList();
    for (var record : records)
      AroundPlanet.LOGGER.info(
          "[AP-SHIP-SYNC] side=server ship={} complete={} sections={} blocks={}",
          record.id(),
          record.complete(),
          record.sections().size(),
          record.sections().stream().mapToInt(ShipSyncProbePayload.Section::blocks).sum());
    PacketDistributor.sendToPlayer(
        player,
        new ShipSyncProbePayload(
            player.level().dimension().location(),
            player.position(),
            nearby.size() <= ShipSyncProbePayload.MAX_SHIPS,
            records));
    return records.size();
  }

  private ShipSyncProbe() {}
}
