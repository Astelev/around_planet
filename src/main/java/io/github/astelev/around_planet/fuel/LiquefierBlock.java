package io.github.astelev.around_planet.fuel;

import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Pipe-driven machine; right click reports live gas, condensate and FE levels. */
public final class LiquefierBlock extends BaseEntityBlock {
 public LiquefierBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.LIT,false));}
 protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec(){return simpleCodec(LiquefierBlock::new);}
 protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.LIT);}
 protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
 public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new LiquefierBlockEntity(p,s);}
 public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide?null:createTickerHelper(t,LiquefactionRegistry.TYPE.get(),LiquefierBlockEntity::tick);}
 protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack,BlockState s,Level l,BlockPos p,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit){
   if(l.getBlockEntity(p) instanceof LiquefierBlockEntity be&&!player.isSpectator()&&player.mayBuild()&&net.neoforged.neoforge.fluids.FluidUtil.getFluidHandler(stack).isPresent()){
     if(!l.isClientSide)net.neoforged.neoforge.fluids.FluidUtil.interactWithFluidHandler(player,hand,player.isShiftKeyDown()?be.inputDrain:be.fluids);
     return net.minecraft.world.ItemInteractionResult.sidedSuccess(l.isClientSide);
   }
   return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
 }
 protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){if(!l.isClientSide&&l.getBlockEntity(p) instanceof LiquefierBlockEntity be)player.openMenu(be,p);return net.minecraft.world.InteractionResult.sidedSuccess(l.isClientSide);}
}
