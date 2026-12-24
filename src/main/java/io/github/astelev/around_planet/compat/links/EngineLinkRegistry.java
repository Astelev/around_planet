package io.github.astelev.around_planet.compat.links;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import io.github.astelev.around_planet.propulsion.PropulsionBlockEntity;
public final class EngineLinkRegistry {
 private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,"around_planet");
 public static final java.util.function.Supplier<MenuType<EngineLinkMenu>> MENU=MENUS.register("engine_links",()->net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(EngineLinkMenu::new));
 public static void register(net.neoforged.bus.api.IEventBus bus){MENUS.register(bus);}
 public static void open(net.minecraft.server.level.ServerPlayer player,PropulsionBlockEntity be){
  player.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,p)->new EngineLinkMenu(id,inv,be),net.minecraft.network.chat.Component.translatable("around_planet.engine_links.title")),b->b.writeBlockPos(be.getBlockPos()));
 }
}
