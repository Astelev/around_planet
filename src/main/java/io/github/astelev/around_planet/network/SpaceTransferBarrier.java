package io.github.astelev.around_planet.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;

/** Prepare/acknowledge a standing player's frame change before publishing new native poses. */
public final class SpaceTransferBarrier {
  public record Prepare(UUID ship,UUID nonce,boolean cancel) implements CustomPacketPayload {
    public static final Type<Prepare> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("around_planet","transfer_prepare"));
    public static final StreamCodec<RegistryFriendlyByteBuf,Prepare> CODEC=StreamCodec.of((b,p)->{b.writeUUID(p.ship);b.writeUUID(p.nonce);b.writeBoolean(p.cancel);},b->new Prepare(b.readUUID(),b.readUUID(),b.readBoolean()));
    public Type<Prepare> type(){return TYPE;}
  }
  public record Ack(UUID ship,UUID nonce) implements CustomPacketPayload {
    public static final Type<Ack> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("around_planet","transfer_ack"));
    public static final StreamCodec<RegistryFriendlyByteBuf,Ack> CODEC=StreamCodec.of((b,p)->{b.writeUUID(p.ship);b.writeUUID(p.nonce);},b->new Ack(b.readUUID(),b.readUUID()));
    public Type<Ack> type(){return TYPE;}
  }
  private static final class Pending {
    final UUID nonce=UUID.randomUUID();final long wall=System.nanoTime()+3_000_000_000L;final long expires;final Set<UUID> players;final Set<UUID> acknowledged=new HashSet<>();
    Pending(long expires,Set<UUID> players){this.expires=expires;this.players=Set.copyOf(players);}
  }
  private static final Map<ServerLevel,Map<UUID,Pending>> pending=new WeakHashMap<>();
  public static void register(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e){
    var r=e.registrar("1").optional();
    r.playToClient(Prepare.TYPE,Prepare.CODEC,(p,c)->c.enqueueWork(()->io.github.astelev.around_planet.client.SpaceTransferHold.prepare(p)));
    r.playToServer(Ack.TYPE,Ack.CODEC,(p,c)->c.enqueueWork(()->ack((ServerPlayer)c.player(),p)));
  }
  private static void ack(ServerPlayer player,Ack packet){var map=pending.get(player.serverLevel());var p=map==null?null:map.get(packet.ship);if(p!=null&&p.expires>=player.level().getGameTime()&&p.nonce.equals(packet.nonce)&&p.players.contains(player.getUUID()))p.acknowledged.add(player.getUUID());}
  public static boolean ready(ServerLevel level,UUID key,Set<Entity> roots){
    var players=new HashSet<UUID>();
    for(var root:roots)if(root instanceof ServerPlayer p&&!p.isPassenger()&&!(p instanceof net.neoforged.neoforge.common.util.FakePlayer)){
      if(!p.connection.hasChannel(Prepare.TYPE))return false;
      players.add(p.getUUID());
    }
    if(players.isEmpty())return true;
    var map=pending.computeIfAbsent(level,l->new HashMap<>());var p=map.get(key);
    if(p==null||!p.players.equals(players)||(p.expires<level.getGameTime()||System.nanoTime()>p.wall)){
      if(p!=null)cancel(level,key,p);
      p=new Pending(level.getGameTime()+80,players);map.put(key,p);
      for(var id:players){var player=level.getServer().getPlayerList().getPlayer(id);if(player!=null)PacketDistributor.sendToPlayer(player,new Prepare(key,p.nonce,false));}
      return false;
    }
    return p.acknowledged.containsAll(players);
  }
  public static void committed(ServerLevel level,UUID key){var map=pending.get(level);if(map!=null)map.remove(key);}
  public static void tick(ServerLevel level){var map=pending.get(level);if(map!=null)map.entrySet().removeIf(e->{if(e.getValue().expires>=level.getGameTime()&&System.nanoTime()<=e.getValue().wall)return false;cancel(level,e.getKey(),e.getValue());return true;});}
  private static void cancel(ServerLevel l,UUID key,Pending p){for(var id:p.players){var player=l.getServer().getPlayerList().getPlayer(id);if(player!=null&&player.connection.hasChannel(Prepare.TYPE))PacketDistributor.sendToPlayer(player,new Prepare(key,p.nonce,true));}}
  public static void clear(ServerLevel l){var map=pending.remove(l);if(map!=null)map.forEach((k,p)->cancel(l,k,p));}
  private SpaceTransferBarrier(){}
}
