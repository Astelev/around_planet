package io.github.astelev.around_planet.client;

@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT,bus=net.neoforged.fml.common.EventBusSubscriber.Bus.MOD)
public final class PressureTankClient {
 @net.neoforged.bus.api.SubscribeEvent public static void renderer(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e){if(net.neoforged.fml.ModList.get().isLoaded("create")){e.registerBlockEntityRenderer(io.github.astelev.around_planet.turbopump.TurbopumpRegistry.TYPE.get(),TurbopumpRenderer::new);e.registerBlockEntityRenderer(io.github.astelev.around_planet.gas.PressureTankRegistry.TYPE.get(),PressureTankRenderer::new);e.registerBlockEntityRenderer(io.github.astelev.around_planet.gas.PressureTankRegistry.GAUGE_TYPE.get(),TankGaugeRenderer::new);}}
 @net.neoforged.bus.api.SubscribeEvent public static void menu(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e){if(net.neoforged.fml.ModList.get().isLoaded("create")){e.register(io.github.astelev.around_planet.compat.links.EngineLinkRegistry.MENU.get(),EngineLinkScreen::new);e.register(io.github.astelev.around_planet.gas.PressureTankRegistry.MENU.get(),PressureTankScreen::new);e.register(io.github.astelev.around_planet.gas.PressureTankRegistry.GAUGE_MENU.get(),TankGaugeScreen::new);}}
}
