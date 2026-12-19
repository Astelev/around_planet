package io.github.astelev.around_planet.mixin;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import io.github.astelev.around_planet.compat.CrownsIntegration;
import io.github.astelev.around_planet.thermal.ThermalRuntime;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Only active with Crowns. Tracks loaded endpoints; does not scan or load chunks. */
@Mixin(SmartBlockEntity.class)
public abstract class CrownsThermalLifecycleMixin {
 @Inject(method="tick",at=@At("TAIL"),remap=false)
 private void aroundPlanet$track(CallbackInfo ci){var be=(BlockEntity)(Object)this;if(be.getLevel()!=null&&!be.getLevel().isClientSide&&CrownsIntegration.contact(be)!=null)ThermalRuntime.add(be);}
 @Inject(method={"setRemoved","onChunkUnloaded"},at=@At("HEAD"),remap=false)
 private void aroundPlanet$untrack(CallbackInfo ci){ThermalRuntime.remove((BlockEntity)(Object)this);}
}
