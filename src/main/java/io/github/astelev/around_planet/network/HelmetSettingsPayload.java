package io.github.astelev.around_planet.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import io.github.astelev.around_planet.suit.HelmetData;

/** The client may only change bounded display settings on its own held/equipped helmet. */
public record HelmetSettingsPayload(int slot,boolean enabled,float scale,int x,int y,boolean clear) implements CustomPacketPayload {
    public static final Type<HelmetSettingsPayload> TYPE=new Type<>(ResourceLocation.parse("around_planet:helmet_settings"));
    public static final StreamCodec<RegistryFriendlyByteBuf,HelmetSettingsPayload> CODEC=StreamCodec.of((b,p)->{b.writeVarInt(p.slot);b.writeBoolean(p.enabled);b.writeFloat(p.scale);b.writeInt(p.x);b.writeInt(p.y);b.writeBoolean(p.clear);},b->new HelmetSettingsPayload(b.readVarInt(),b.readBoolean(),b.readFloat(),b.readInt(),b.readInt(),b.readBoolean()));
    public Type<? extends CustomPacketPayload> type(){return TYPE;}
    public static ItemStack stack(Player p,int slot){return switch(slot){case 0->p.getMainHandItem();case 1->p.getOffhandItem();case 2->p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);default->ItemStack.EMPTY;};}
    public boolean apply(Player p){return !p.isSpectator()&&HelmetData.configure(stack(p,slot),enabled,scale,x,y,clear);}
    public static void register(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e){e.registrar("1").optional().playToServer(TYPE,CODEC,(p,c)->c.enqueueWork(()->p.apply(c.player())));}
}
