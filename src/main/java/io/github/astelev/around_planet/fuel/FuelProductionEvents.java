package io.github.astelev.around_planet.fuel;

/** Inspect the added gas reservoir without replacing Deep Seas' native menu. */
@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet")
public final class FuelProductionEvents {
 @net.neoforged.bus.api.SubscribeEvent
 public static void inspect(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e){
   var p=e.getEntity();if(!p.isShiftKeyDown()||!p.getMainHandItem().isEmpty()||!p.getOffhandItem().isEmpty())return;
   if(e.getLevel().getBlockEntity(e.getPos()) instanceof HydrogenOutput source){
     if(!e.getLevel().isClientSide)p.displayClientMessage(net.minecraft.network.chat.Component.translatable("around_planet.hydrogen.status",source.around_planet$hydrogen().getFluidAmount(),source.around_planet$hydrogen().getCapacity()),true);
     e.setCanceled(true);e.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(e.getLevel().isClientSide));
   }
 }
 private FuelProductionEvents(){}
}
