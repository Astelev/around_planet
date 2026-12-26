package io.github.astelev.around_planet.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** A setting applies only to the sender's open and reachable gauge menu. */
public record TankGaugeConfigurePayload(int menuId,double threshold,boolean below) implements CustomPacketPayload {
    public static final Type<TankGaugeConfigurePayload> TYPE=new Type<>(ResourceLocation.parse("around_planet:tank_gauge_configure"));
    public static final StreamCodec<RegistryFriendlyByteBuf,TankGaugeConfigurePayload> CODEC=StreamCodec.of(
        (buffer,value)->{buffer.writeVarInt(value.menuId);buffer.writeDouble(value.threshold);buffer.writeBoolean(value.below);},
        buffer->new TankGaugeConfigurePayload(buffer.readVarInt(),buffer.readDouble(),buffer.readBoolean()));
    public Type<? extends CustomPacketPayload> type(){return TYPE;}
    public boolean apply(net.minecraft.world.entity.player.Player player){
        return player.containerMenu instanceof io.github.astelev.around_planet.gas.TankGaugeMenu menu&&menu.containerId==menuId&&menu.configure(player,threshold,below);
    }
    public static void register(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event){
        DosimeterRangePayload.register(event);
        event.registrar("1").optional().playToServer(TYPE,CODEC,(value,context)->{
            if(net.neoforged.fml.ModList.get().isLoaded("create"))context.enqueueWork(()->{
                value.apply(context.player());
            });
        });
    }
}
