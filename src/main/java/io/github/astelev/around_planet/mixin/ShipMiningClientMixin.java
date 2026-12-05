package io.github.astelev.around_planet.mixin;
import io.github.astelev.around_planet.client.ShipMiningWatchClient;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=MultiPlayerGameMode.class,priority=1100)
public abstract class ShipMiningClientMixin {
    @Inject(method="startDestroyBlock",at=@At("HEAD"))
    private void around_planet$observeStart(BlockPos pos,Direction face,CallbackInfoReturnable<Boolean> ci){ShipMiningWatchClient.begin(pos);}
    @Inject(method="destroyBlock",at=@At("HEAD"))
    private void around_planet$observeCompletion(BlockPos pos,CallbackInfoReturnable<Boolean> ci){ShipMiningWatchClient.begin(pos);}
    @Inject(method="useItemOn",at=@At("HEAD"))
    private void around_planet$observeUse(net.minecraft.client.player.LocalPlayer player,net.minecraft.world.InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit,CallbackInfoReturnable<net.minecraft.world.InteractionResult> ci){ShipMiningWatchClient.begin(hit.getBlockPos(),"USE");}
}
