package io.github.astelev.around_planet.network;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
public record DosimeterRangePayload(int menuId,double zero,double full) implements CustomPacketPayload {
 public static final Type<DosimeterRangePayload> TYPE=new Type<>(ResourceLocation.parse("around_planet:dosimeter_range"));
 public static final StreamCodec<RegistryFriendlyByteBuf,DosimeterRangePayload> CODEC=StreamCodec.of((b,v)->{b.writeVarInt(v.menuId);b.writeDouble(v.zero);b.writeDouble(v.full);},b->new DosimeterRangePayload(b.readVarInt(),b.readDouble(),b.readDouble()));
 public Type<? extends CustomPacketPayload> type(){return TYPE;}
 public boolean apply(net.minecraft.world.entity.player.Player player){return player.containerMenu instanceof io.github.astelev.around_planet.gas.TankGaugeMenu menu&&menu.containerId==menuId&&menu.stillValid(player)&&menu.machine.configureRange(zero,full);}
 public static void register(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event){event.registrar("1").optional().playToServer(TYPE,CODEC,(value,context)->{if(net.neoforged.fml.ModList.get().isLoaded("create"))context.enqueueWork(()->value.apply(context.player()));});}
}
