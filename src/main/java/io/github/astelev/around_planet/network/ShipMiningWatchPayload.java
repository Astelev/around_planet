package io.github.astelev.around_planet.network;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Independent optional channel: old manual probe clients keep their original wire format. */
public final class ShipMiningWatchPayload {
    public static final UUID NONE = new UUID(0, 0);
    public record Sample(UUID owner, boolean loaded, int raw, int view, long hash, int blocks, boolean empty) {
        public Sample { if(owner==null||raw<0||view<0||blocks<0||blocks>4096)throw new IllegalArgumentException("Ship mining watch sample"); }
        public static Sample missing(UUID owner) { return new Sample(owner, false, 0, 0, 0, 0, true); }
    }
    public record Request(long trace, UUID ship, BlockPos pos, int before, int attempt) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(ResourceLocation.parse("around_planet:ship_mining_watch_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.of(
                (b,p)->{b.writeLong(p.trace);b.writeUUID(p.ship);b.writeBlockPos(p.pos);b.writeVarInt(p.before);b.writeByte(p.attempt);},
                b->new Request(b.readLong(),b.readUUID(),b.readBlockPos(),b.readVarInt(),b.readUnsignedByte()));
        public Request { if(trace<1||before<0||attempt<0||attempt>1)throw new IllegalArgumentException("Ship mining watch request"); }
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Reply(long trace, UUID ship, BlockPos pos, int before, int attempt, Sample sample,
                        String action, int sequence, String result, int actionAge) implements CustomPacketPayload {
        public static final Type<Reply> TYPE = new Type<>(ResourceLocation.parse("around_planet:ship_mining_watch_reply"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Reply> CODEC = StreamCodec.of(
                (b,p)->{b.writeLong(p.trace);b.writeUUID(p.ship);b.writeBlockPos(p.pos);b.writeVarInt(p.before);b.writeByte(p.attempt);
                    var s=p.sample;b.writeUUID(s.owner);b.writeBoolean(s.loaded);b.writeVarInt(s.raw);b.writeVarInt(s.view);b.writeLong(s.hash);b.writeVarInt(s.blocks);b.writeBoolean(s.empty);
                    b.writeUtf(p.action,32);b.writeInt(p.sequence);b.writeUtf(p.result,16);b.writeInt(p.actionAge);},
                b->new Reply(b.readLong(),b.readUUID(),b.readBlockPos(),b.readVarInt(),b.readUnsignedByte(),
                        new Sample(b.readUUID(),b.readBoolean(),b.readVarInt(),b.readVarInt(),b.readLong(),b.readVarInt(),b.readBoolean()),
                        b.readUtf(32),b.readInt(),b.readUtf(16),b.readInt()));
        public Reply { if(trace<1||ship==null||pos==null||before<0||attempt<0||attempt>1||sample==null||action.length()>32||result.length()>16||actionAge< -1)throw new IllegalArgumentException("Ship mining watch reply"); }
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static void register(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) {
        var r=event.registrar("1").optional();
        r.playToServer(Request.TYPE,Request.CODEC,(p,c)->{
            if(net.neoforged.fml.ModList.get().isLoaded("sable"))c.enqueueWork(()->{
                if(c.player() instanceof net.minecraft.server.level.ServerPlayer player)
                    io.github.astelev.around_planet.compat.ShipMiningWatch.reply(player,p);
            });
        });
        r.playToClient(Reply.TYPE,Reply.CODEC,(p,c)->{
            if(net.neoforged.fml.ModList.get().isLoaded("sable"))c.enqueueWork(()->io.github.astelev.around_planet.client.ShipMiningWatchClient.accept(p));
        });
    }
    private ShipMiningWatchPayload(){}
}
