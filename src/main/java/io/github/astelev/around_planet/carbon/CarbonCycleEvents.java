package io.github.astelev.around_planet.carbon;

@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet")
public final class CarbonCycleEvents {
    @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.event.tick.LevelTickEvent.Post e){if(net.neoforged.fml.ModList.get().isLoaded("create_submarine")&&e.getLevel() instanceof net.minecraft.server.level.ServerLevel level){io.github.astelev.around_planet.compat.DiffuserPhotosynthesis.tick(level);io.github.astelev.around_planet.compat.RoomMachineOxygen.tick(level);}}
    @net.neoforged.bus.api.SubscribeEvent public static void unload(net.neoforged.neoforge.event.level.LevelEvent.Unload e){if(net.neoforged.fml.ModList.get().isLoaded("create_submarine")&&e.getLevel() instanceof net.minecraft.server.level.ServerLevel level){io.github.astelev.around_planet.compat.DiffuserPhotosynthesis.clear(level);io.github.astelev.around_planet.compat.RoomMachineOxygen.clear(level);}}
    private CarbonCycleEvents(){}
}
