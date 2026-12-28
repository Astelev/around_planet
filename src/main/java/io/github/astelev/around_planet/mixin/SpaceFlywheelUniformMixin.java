package io.github.astelev.around_planet.mixin;

import io.github.astelev.around_planet.client.SpaceLighting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="dev.engine_room.flywheel.backend.gl.shader.GlProgram",remap=false)
public abstract class SpaceFlywheelUniformMixin {
    @Shadow public abstract int getUniformLocation(String name);

    @Inject(method="bind",at=@At("TAIL"),require=0)
    private void around_planet$light(CallbackInfo ci) {
        SpaceLighting.uploadFlywheel(getUniformLocation("apSunView"));
    }
}
