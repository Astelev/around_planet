package io.github.astelev.around_planet.radio;
import java.util.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
public final class RadioPayload {
 public record Configure(net.minecraft.core.BlockPos pos,String name,int range,boolean hidden) implements CustomPacketPayload {
  public static final Type<Configure> TYPE=new Type<>(ResourceLocation.parse("around_planet:radio_configure"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Configure> CODEC=StreamCodec.of((b,p)->{b.writeBlockPos(p.pos);b.writeUtf(p.name,64);b.writeVarInt(p.range);b.writeBoolean(p.hidden);},b->new Configure(b.readBlockPos(),b.readUtf(64),b.readVarInt(),b.readBoolean()));
  @Override public Type<Configure> type(){return TYPE;}
 }
 public record Request() implements CustomPacketPayload {
  public static final Type<Request> TYPE=new Type<>(ResourceLocation.parse("around_planet:radio_map_request"));public static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC=StreamCodec.unit(new Request());@Override public Type<Request> type(){return TYPE;}
 }
 public record Beacon(RadioCatalog.Marker marker,boolean online){}
 public record Catalog(List<Beacon> beacons) implements CustomPacketPayload {
  public static final int LIMIT=4096;
  public static final Type<Catalog> TYPE=new Type<>(ResourceLocation.parse("around_planet:radio_catalog"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Catalog> CODEC=StreamCodec.of((b,p)->{b.writeVarInt(p.beacons.size());for(var item:p.beacons){var m=item.marker();b.writeUUID(m.id());b.writeResourceLocation(m.dimension());b.writeUtf(m.name(),64);b.writeDouble(m.x());b.writeDouble(m.y());b.writeDouble(m.z());b.writeBoolean(item.online());}},b->{int size=b.readVarInt();if(size<0||size>LIMIT)throw new IllegalArgumentException("Radio catalog size");var all=new ArrayList<Beacon>(size);for(int i=0;i<size;i++){var id=b.readUUID();var dim=b.readResourceLocation();String name=b.readUtf(64);double x=b.readDouble(),y=b.readDouble(),z=b.readDouble();boolean online=b.readBoolean();if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))throw new IllegalArgumentException("Radio coordinates");all.add(new Beacon(new RadioCatalog.Marker(id,dim,name,x,y,z),online));}return new Catalog(List.copyOf(all));});
  @Override public Type<Catalog> type(){return TYPE;}
 }
 private record Sent(long expires,Catalog catalog){}
 private static final Map<ServerPlayer,Sent> SUBSCRIBERS=new WeakHashMap<>();
 public static void register(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e){var r=e.registrar("1").optional();r.playToClient(Catalog.TYPE,Catalog.CODEC,(p,c)->c.enqueueWork(()->io.github.astelev.around_planet.client.RadioMapClient.accept(p)));r.playToServer(Configure.TYPE,Configure.CODEC,(p,c)->c.enqueueWork(()->{var player=(ServerPlayer)c.player();if(p.range<0||p.range>RadioConfig.MAX_RANGE.get()||!player.level().hasChunkAt(p.pos)||!(player.level().getBlockEntity(p.pos) instanceof RadioRelayBlockEntity be)||!RadioMenu.valid(player,be))return;be.configure(p.name,p.range,p.hidden);}));r.playToServer(Request.TYPE,Request.CODEC,(p,c)->c.enqueueWork(()->{var player=(ServerPlayer)c.player();long now=player.getServer().getTickCount();var old=SUBSCRIBERS.get(player);if(old!=null&&old.expires()-now>90)return;SUBSCRIBERS.put(player,new Sent(now+140,old==null?null:old.catalog()));send(player,snapshot(player.getServer()),now);}));}
 public static Catalog snapshot(net.minecraft.server.MinecraftServer s){return new Catalog(RadioCatalog.get(s).all().stream().limit(Catalog.LIMIT).map(m->new Beacon(m,net.neoforged.fml.ModList.get().isLoaded("create")&&RadioRuntime.online(m.id()))).toList());}
 private static void send(ServerPlayer p,Catalog catalog,long now){var old=SUBSCRIBERS.get(p);if(old==null||!p.connection.hasChannel(Catalog.TYPE))return;if(!catalog.equals(old.catalog()))PacketDistributor.sendToPlayer(p,catalog);SUBSCRIBERS.put(p,new Sent(Math.max(old.expires(),now+20),catalog));}
 public static void sync(net.minecraft.server.MinecraftServer s){if(SUBSCRIBERS.isEmpty())return;long now=s.getTickCount();SUBSCRIBERS.entrySet().removeIf(e->e.getKey().hasDisconnected()||e.getValue().expires()<now);if(SUBSCRIBERS.isEmpty())return;var catalog=snapshot(s);for(var p:List.copyOf(SUBSCRIBERS.keySet()))send(p,catalog,now);}
 public static void clear(){SUBSCRIBERS.clear();}
 private RadioPayload(){}
}
