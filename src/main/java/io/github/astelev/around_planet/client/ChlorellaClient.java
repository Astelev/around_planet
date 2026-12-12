package io.github.astelev.around_planet.client;

@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT,bus=net.neoforged.fml.common.EventBusSubscriber.Bus.MOD)
public final class ChlorellaClient {
    @net.neoforged.bus.api.SubscribeEvent public static void setup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e){e.enqueueWork(()->net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(io.github.astelev.around_planet.chlorella.ChlorellaRegistry.BLOCK.get(),net.minecraft.client.renderer.RenderType.cutout()));}
}
