package io.github.astelev.around_planet.mixin;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiTerrainRenderPass;
import com.seibel.distanthorizons.api.objects.util.IDhApiReadOnlyList;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.objects.IDhApiTerrainBufferContainer;
import com.seibel.distanthorizons.core.render.RenderParam;
import io.github.astelev.around_planet.compat.DhSeamRenderer;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo
@Mixin(targets="com.seibel.distanthorizons.common.render.openGl.GlDhTerrainRenderer_neoforge",remap=false)
public abstract class SeamDhTerrainMixin {
 @Inject(method="render",at=@At("HEAD"))
 private void around_planet$farTransparent(DhApiRenderParam params,EDhApiTerrainRenderPass pass,IDhApiReadOnlyList<? extends IDhApiTerrainBufferContainer> buffers,CallbackInfo ci){if(pass==EDhApiTerrainRenderPass.TRANSPARENT&&params instanceof RenderParam p)DhSeamRenderer.append(p,pass);}
 @Inject(method="render",at=@At("TAIL"))
 private void around_planet$farOpaque(DhApiRenderParam params,EDhApiTerrainRenderPass pass,IDhApiReadOnlyList<? extends IDhApiTerrainBufferContainer> buffers,CallbackInfo ci){if(pass!=EDhApiTerrainRenderPass.TRANSPARENT&&params instanceof RenderParam p)DhSeamRenderer.append(p,pass);}
}
