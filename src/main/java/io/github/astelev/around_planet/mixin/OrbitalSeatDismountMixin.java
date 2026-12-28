package io.github.astelev.around_planet.mixin;

import io.github.astelev.around_planet.compat.OrbitalSeatExit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class OrbitalSeatDismountMixin {
    @Inject(method="dismountVehicle",at=@At("HEAD"),cancellable=true)
    private void around_planet$localSeatExit(Entity vehicle,CallbackInfo ci){
        if((Object)this instanceof ServerPlayer player && ModList.get().isLoaded("sable")
                && OrbitalSeatExit.place(player,vehicle))ci.cancel();
    }
}
