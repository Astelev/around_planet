package io.github.astelev.around_planet.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.astelev.around_planet.compat.OrbitalSeatExit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public abstract class OrbitalSeatInputMixin {
    @WrapOperation(method="rideTick",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;stopRiding()V"))
    private void around_planet$roomToLeave(Player player,Operation<Void> original){
        if(!(player instanceof ServerPlayer serverPlayer) || !ModList.get().isLoaded("sable") || OrbitalSeatExit.canLeave(serverPlayer,player.getVehicle()))original.call(player);
    }
}
