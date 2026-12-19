package io.github.astelev.around_planet.chlorella;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.stats.Stats;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.*;

/** Only inoculates existing source water; placing cannot create free water or a dry plant. */
public final class ChlorellaBucketItem extends Item implements DispensibleContainerItem {
    public ChlorellaBucketItem(Properties properties){super(properties);}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);var hit=getPlayerPOVHitResult(level,player,ClipContext.Fluid.SOURCE_ONLY);
        if(hit.getType()!=HitResult.Type.BLOCK)return InteractionResultHolder.pass(stack);
        var pos=hit.getBlockPos();if(!ChlorellaBlock.water(level,pos))pos=pos.relative(hit.getDirection());
        if(!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,hit.getDirection(),stack)||!emptyContents(player,level,pos,hit))return InteractionResultHolder.fail(stack);
        if(player instanceof ServerPlayer server)CriteriaTriggers.PLACED_BLOCK.trigger(server,pos,stack);
        player.awardStat(Stats.ITEM_USED.get(this));return InteractionResultHolder.sidedSuccess(BucketItem.getEmptySuccessItem(stack,player),level.isClientSide);
    }
    @Override public boolean emptyContents(Player player,Level level,BlockPos pos,BlockHitResult hit){
        if(!level.isInWorldBounds(pos)||!ChlorellaBlock.water(level,pos))return false;
        if(!level.isClientSide&&!level.setBlockAndUpdate(pos,ChlorellaRegistry.BLOCK.get().defaultBlockState()))return false;
        level.playSound(player,pos,SoundEvents.BUCKET_EMPTY,SoundSource.BLOCKS,1,1);level.gameEvent(player,GameEvent.FLUID_PLACE,pos);return true;
    }
}
