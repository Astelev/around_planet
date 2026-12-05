package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.suit.HelmetData;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.api.distmarker.Dist;

@EventBusSubscriber(modid="around_planet",value=Dist.CLIENT)
public final class SpacesuitClient {
    public static final KeyMapping SETTINGS=new KeyMapping("key.around_planet.helmet_settings",org.lwjgl.glfw.GLFW.GLFW_KEY_H,"key.categories.around_planet");
    @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){var mc=Minecraft.getInstance();while(SETTINGS.consumeClick())if(mc.screen==null&&mc.player!=null&&HelmetData.helmet(mc.player.getItemBySlot(EquipmentSlot.HEAD)))SpacesuitScreen.open(2);}
    @EventBusSubscriber(modid="around_planet",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent public static void keys(net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent e){e.register(SETTINGS);}
    }
    private SpacesuitClient(){}
}
