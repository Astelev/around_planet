package io.github.astelev.around_planet.mixin;
import com.seibel.distanthorizons.core.dataObjects.render.bufferBuilding.LodBufferContainer;
import com.seibel.distanthorizons.core.util.objects.SortedArraySet;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Accessor;
/** Diagnostics must never invoke DH 3.4's rebuilding getColumnRenderBuffers outside a render pass. */
@Pseudo
@Mixin(targets="com.seibel.distanthorizons.core.render.RenderBufferHandler",remap=false)
public interface SeamDhRenderBuffersAccessor {
 @Accessor("loadedNearToFarBuffers") SortedArraySet<LodBufferContainer> around_planet$loadedBuffers();
}
