package io.github.astelev.around_planet.mixin;

import io.github.astelev.around_planet.precision.ThresholdPrecision;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;

/** Covers both normal mining and Create's direct getDrops wrench pickup. */
@Mixin(BlockBehaviour.class)
public abstract class ThresholdPrecisionDropsMixin {
    @Inject(method="getDrops",at=@At("RETURN"))
    private void around_planet$keepUpgrade(BlockState state,LootParams.Builder params,CallbackInfoReturnable<List<ItemStack>> cir){
        var be=params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if(be instanceof ThresholdPrecision precise&&precise.around_planet$precise())
            io.github.astelev.around_planet.precision.ThresholdPrecisionDrops.attach(be,state,cir.getReturnValue());
    }
}
