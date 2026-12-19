package io.github.astelev.around_planet.fuelcomputer;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record FuelComputerPayload(BlockPos pos, double temperature) implements CustomPacketPayload {
  public static final Type<FuelComputerPayload> TYPE =
      new Type<>(ResourceLocation.fromNamespaceAndPath("around_planet", "fuel_computer"));
  public static final StreamCodec<RegistryFriendlyByteBuf, FuelComputerPayload> CODEC =
      StreamCodec.of(
          (b, p) -> {
            b.writeBlockPos(p.pos);
            b.writeDouble(p.temperature);
          },
          b -> new FuelComputerPayload(b.readBlockPos(), b.readDouble()));

  @Override
  public Type<FuelComputerPayload> type() {
    return TYPE;
  }

  public static void register(RegisterPayloadHandlersEvent e) {
    e.registrar("1")
        .optional()
        .playToServer(
            TYPE,
            CODEC,
            (p, c) ->
                c.enqueueWork(
                    () -> {
                      var player = (net.minecraft.server.level.ServerPlayer) c.player();
                      var level = player.serverLevel();
                      if (player.isSpectator()
                          || !player.mayBuild()
                          || !Double.isFinite(p.temperature)
                          || p.temperature < 23
                          || p.temperature > 100000
                          || !level.hasChunkAt(p.pos)
                          || !(level.getBlockEntity(p.pos) instanceof FuelComputerBlockEntity be))
                        return;
                      org.joml.Vector3d target, viewer;
                      if (net.neoforged.fml.ModList.get().isLoaded("sable")) {
                        target =
                            io.github.astelev.around_planet.compat.SpaceSensorNavigation.worldPoint(
                                level, p.pos);
                        viewer =
                            io.github.astelev.around_planet.compat.SpaceSensorNavigation.worldPoint(
                                level, player.blockPosition());
                      } else {
                        target =
                            new org.joml.Vector3d(
                                p.pos.getX() + .5, p.pos.getY() + .5, p.pos.getZ() + .5);
                        viewer = new org.joml.Vector3d(player.getX(), player.getY(), player.getZ());
                      }
                      if (!target.isFinite()
                          || !viewer.isFinite()
                          || target.distanceSquared(viewer) > 64
                          || !level.mayInteract(
                              player, BlockPos.containing(target.x, target.y, target.z))) return;
                      be.configure(p.temperature);
                    }));
  }
}
