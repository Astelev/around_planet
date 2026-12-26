package io.github.astelev.around_planet.mixin;
import com.simibubi.create.content.redstone.link.*;
import io.github.astelev.around_planet.radio.*;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Hook the updater, not withinRange: Sable replaces the latter calls for moving ships. */
@Mixin(value=RedstoneLinkNetworkHandler.class,remap=false)
public abstract class RadioLinkNetworkMixin {
 @Inject(method="updateNetworkOf",at=@At("HEAD"),cancellable=true)
 private void aroundPlanet$relay(LevelAccessor level,IRedstoneLinkable actor,CallbackInfo ci){if(level instanceof net.minecraft.server.level.ServerLevel server&&RadioRuntime.interested(server,actor.getNetworkKey())){RadioNetwork.update(server,actor);ci.cancel();}}
}
