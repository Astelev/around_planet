package io.github.astelev.around_planet.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Pseudo @Mixin(targets="com.simibubi.create.content.processing.basin.BasinOperatingBlockEntity",remap=false)
public abstract class NuclearMixerSpeedMixin {
 @Shadow protected net.minecraft.world.item.crafting.Recipe<?> currentRecipe;
 @Inject(method="matchBasinRecipe",at=@At("HEAD"),cancellable=true)
 private void speed(net.minecraft.world.item.crafting.Recipe<?> recipe,CallbackInfoReturnable<Boolean> ci){if((Object)this instanceof com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity mixer&&io.github.astelev.around_planet.compat.NuclearMixing.enriches(recipe,mixer.getLevel())&&!io.github.astelev.around_planet.compat.NuclearMixing.allowed(mixer))ci.setReturnValue(false);}
 @Inject(method="applyBasinRecipe",at=@At("HEAD"),cancellable=true)
 private void recheck(CallbackInfo ci){if((Object)this instanceof com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity mixer&&io.github.astelev.around_planet.compat.NuclearMixing.enriches(currentRecipe,mixer.getLevel())&&!io.github.astelev.around_planet.compat.NuclearMixing.allowed(mixer))ci.cancel();}
}
