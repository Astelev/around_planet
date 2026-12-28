package io.github.astelev.around_planet.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.NativeImage;
import io.github.astelev.around_planet.client.SpaceRenderView;
import io.github.astelev.around_planet.space.SpaceIllumination;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep torch and emissive light in space without inheriting the Overworld sky lightmap. */
@Mixin(LightTexture.class)
public abstract class SpaceLightmapMixin {
    @Shadow private boolean updateLightTexture;
    @Unique private boolean planet$space;

    @Inject(method="updateLightTexture",at=@At("HEAD"))
    private void planet$transition(float partial,CallbackInfo ci){
        boolean next=SpaceRenderView.active();
        if(next!=planet$space)updateLightTexture=true;
        planet$space=next;
    }

    @WrapOperation(method="updateLightTexture",at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/platform/NativeImage;setPixelRGBA(III)V"))
    private void planet$blockLight(NativeImage image,int block,int sky,int color,Operation<Void> original){
        original.call(image,block,sky,planet$space?SpaceIllumination.blockLight(block):color);
    }
}
