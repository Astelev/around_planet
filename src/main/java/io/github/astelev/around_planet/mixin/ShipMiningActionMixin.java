package io.github.astelev.around_planet.mixin;
import io.github.astelev.around_planet.compat.ShipMiningWatch;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=ServerGamePacketListenerImpl.class,priority=1100)
public abstract class ShipMiningActionMixin {
    @Shadow public ServerPlayer player;
    @Inject(method="handlePlayerAction",at=@At("HEAD"))
    private void around_planet$observeAction(ServerboundPlayerActionPacket packet,CallbackInfo ci){ShipMiningWatch.action(player,packet);}
    @Inject(method="handleUseItemOn",at=@At("HEAD"))
    private void around_planet$observeUse(net.minecraft.network.protocol.game.ServerboundUseItemOnPacket packet,CallbackInfo ci){ShipMiningWatch.use(player,packet);}
}
