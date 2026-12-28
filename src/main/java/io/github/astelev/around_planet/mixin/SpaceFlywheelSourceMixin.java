package io.github.astelev.around_planet.mixin;

import io.github.astelev.around_planet.client.SolarShaderSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets="dev.engine_room.flywheel.backend.glsl.SourceFile",remap=false)
public abstract class SpaceFlywheelSourceMixin {
    @ModifyVariable(method="parse",at=@At("HEAD"),argsOnly=true,require=0)
    private static String around_planet$light(String source) {
        return SolarShaderSource.patchFlywheel(source);
    }
}
