package io.github.astelev.around_planet.network;
import io.github.astelev.around_planet.mars.*;
import io.github.astelev.around_planet.space.MarsSurface;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import java.util.*;
@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet")
public record MarsTerrainPayload(double circumference,long seed) implements CustomPacketPayload {
 public static final Type<MarsTerrainPayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("around_planet","mars_terrain"));
 public static final StreamCodec<RegistryFriendlyByteBuf,MarsTerrainPayload> CODEC=StreamCodec.of((b,p)->{b.writeDouble(p.circumference);b.writeLong(p.seed);},b->new MarsTerrainPayload(b.readDouble(),b.readLong()));
 public MarsTerrainPayload {new MarsTerrain(circumference,seed);}
 @Override public Type<MarsTerrainPayload> type(){return TYPE;}
 public static void register(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e){e.registrar("1").optional().playToClient(TYPE,CODEC,(p,c)->c.enqueueWork(()->io.github.astelev.around_planet.client.MarsAtlasTexture.accept(p)));}
 private static final Map<ServerPlayer,MarsTerrainPayload> SENT=new WeakHashMap<>();
 @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.event.tick.LevelTickEvent.Post e){if(!(e.getLevel() instanceof ServerLevel l)||!l.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)||l.getGameTime()%20!=0)return;var mars=l.getServer().getLevel(MarsSurface.dimension());if(mars==null||!(mars.getChunkSource().getGenerator() instanceof MarsChunkGenerator generator))return;var t=generator.terrain();var packet=new MarsTerrainPayload(t.circumference(),t.seed());for(var player:l.getServer().getPlayerList().getPlayers())if(player.connection.hasChannel(TYPE)&&!packet.equals(SENT.get(player))){net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,packet);SENT.put(player,packet);}}
 @net.neoforged.bus.api.SubscribeEvent public static void stop(net.neoforged.neoforge.event.server.ServerStoppedEvent e){SENT.clear();}
}
