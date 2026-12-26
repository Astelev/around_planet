package io.github.astelev.around_planet.precision;

import io.github.astelev.around_planet.manufacturing.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid="around_planet")
public final class PrecisionUpgradeEvents {
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void upgrade(PlayerInteractEvent.RightClickBlock e){
        var stack=e.getItemStack();var player=e.getEntity();
        if(!(stack.getItem() instanceof PartItem part)||part.kind!=PartKind.PRECISION_GEAR||player.isSpectator()||!player.getAbilities().mayBuild||!e.getLevel().mayInteract(player,e.getPos()))return;
        if(!(e.getLevel().getBlockEntity(e.getPos()) instanceof ThresholdPrecision upgrade))return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        if(e.getLevel().isClientSide)return;
        String message;
        if(upgrade.around_planet$precise())message="installed";
        else if(stack.get(ManufacturingRegistry.PART_DATA.get())==null)message="unfinished";
        else{
            upgrade.around_planet$precise(true);
            var be=e.getLevel().getBlockEntity(e.getPos());be.setChanged();
            // SmartBlockEntity sends the flag using its ordinary update packet.
            ((com.simibubi.create.foundation.blockEntity.SmartBlockEntity)be).sendData();
            if(!player.isCreative())stack.shrink(1);
            message="upgraded";
        }
        player.displayClientMessage(Component.translatable("around_planet.threshold."+message),true);
    }
    private PrecisionUpgradeEvents(){}
}
