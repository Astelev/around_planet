package io.github.astelev.around_planet.network;

import java.util.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Manual, bounded section fingerprints, not block updates or a recovery packet. */
public record ShipSyncProbePayload(
    ResourceLocation dimension, Vec3 origin, boolean complete, List<Ship> ships)
    implements CustomPacketPayload {
  public record Section(long position, long hash, int blocks) {}

  public record Ship(UUID id, boolean complete, List<Section> sections) {}

  public static final int MAX_SHIPS = 4, MAX_SECTIONS = 64;
  public static final Type<ShipSyncProbePayload> TYPE =
      new Type<>(ResourceLocation.fromNamespaceAndPath("around_planet", "ship_sync_probe"));
  public static final StreamCodec<RegistryFriendlyByteBuf, ShipSyncProbePayload> CODEC =
      StreamCodec.of(
          (b, p) -> {
            b.writeResourceLocation(p.dimension);
            b.writeDouble(p.origin.x);
            b.writeDouble(p.origin.y);
            b.writeDouble(p.origin.z);
            b.writeBoolean(p.complete);
            b.writeVarInt(p.ships.size());
            for (var ship : p.ships) {
              b.writeUUID(ship.id);
              b.writeBoolean(ship.complete);
              b.writeVarInt(ship.sections.size());
              for (var s : ship.sections) {
                b.writeLong(s.position);
                b.writeLong(s.hash);
                b.writeVarInt(s.blocks);
              }
            }
          },
          b -> {
            var dim = b.readResourceLocation();
            var origin = new Vec3(b.readDouble(), b.readDouble(), b.readDouble());
            boolean complete = b.readBoolean();
            int n = b.readVarInt();
            if (n < 0 || n > MAX_SHIPS) throw new IllegalArgumentException("Ship probe size");
            var ships = new ArrayList<Ship>();
            for (int i = 0; i < n; i++) {
              var id = b.readUUID();
              boolean full = b.readBoolean();
              int count = b.readVarInt();
              if (count < 0 || count > MAX_SECTIONS)
                throw new IllegalArgumentException("Ship probe sections");
              var sections = new ArrayList<Section>();
              for (int j = 0; j < count; j++) {
                long pos = b.readLong(), hash = b.readLong();
                int blocks = b.readVarInt();
                if (blocks < 0 || blocks > 4096)
                  throw new IllegalArgumentException("Ship probe block count");
                sections.add(new Section(pos, hash, blocks));
              }
              ships.add(new Ship(id, full, List.copyOf(sections)));
            }
            return new ShipSyncProbePayload(dim, origin, complete, List.copyOf(ships));
          });

  @Override
  public Type<ShipSyncProbePayload> type() {
    return TYPE;
  }

  public static void register(
      net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) {
    event
        .registrar("1")
        .optional()
        .playToClient(
            TYPE,
            CODEC,
            (p, c) -> {
              if (net.neoforged.fml.ModList.get().isLoaded("sable"))
                c.enqueueWork(
                    () -> io.github.astelev.around_planet.client.ShipSyncProbeClient.accept(p));
            });
  }
}
