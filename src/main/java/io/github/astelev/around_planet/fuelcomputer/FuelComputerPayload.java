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
            Plan.TYPE,
            Plan.CODEC,
            (p, c) ->
                c.enqueueWork(
                    () ->
                        apply(
                            (net.minecraft.server.level.ServerPlayer) c.player(),
                            p.pos,
                            p.temperature,
                            p.requested)));
    e.registrar("1")
        .optional()
        .playToServer(
            TYPE,
            CODEC,
            (p, c) ->
                c.enqueueWork(
                    () -> {
                      apply(
                          (net.minecraft.server.level.ServerPlayer) c.player(),
                          p.pos,
                          p.temperature,
                          null);
                    }));
  }

  public record Plan(BlockPos pos, double temperature, double requested)
      implements CustomPacketPayload {
    public static final Type<Plan> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("around_planet", "fuel_computer_plan"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Plan> CODEC =
        StreamCodec.of(
            (b, p) -> {
              b.writeBlockPos(p.pos);
              b.writeDouble(p.temperature);
              b.writeDouble(p.requested);
            },
            b -> new Plan(b.readBlockPos(), b.readDouble(), b.readDouble()));

    @Override
    public Type<Plan> type() {
      return TYPE;
    }
  }

  private static void apply(
      net.minecraft.server.level.ServerPlayer player,
      BlockPos pos,
      double temperature,
      Double requested) {
    var level = player.serverLevel();
    if ((requested != null
            && (!Double.isFinite(requested) || requested < 0 || requested > 10000000))
        || player.isSpectator()
        || !player.mayBuild()
        || !Double.isFinite(temperature)
        || temperature < 23
        || temperature > 100000
        || !level.hasChunkAt(pos)
        || !(level.getBlockEntity(pos) instanceof FuelComputerBlockEntity be)) return;
    org.joml.Vector3d target, viewer;
    if (net.neoforged.fml.ModList.get().isLoaded("sable")) {
      target = io.github.astelev.around_planet.compat.SpaceSensorNavigation.worldPoint(level, pos);
      viewer =
          io.github.astelev.around_planet.compat.SpaceSensorNavigation.worldPoint(
              level, player.blockPosition());
    } else {
      target = new org.joml.Vector3d(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
      viewer = new org.joml.Vector3d(player.getX(), player.getY(), player.getZ());
    }
    if (!target.isFinite()
        || !viewer.isFinite()
        || target.distanceSquared(viewer) > 64
        || !level.mayInteract(player, BlockPos.containing(target.x, target.y, target.z))) return;
    be.configure(temperature, requested == null ? be.requestedDeltaV() : requested);
  }
}
