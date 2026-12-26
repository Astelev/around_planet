package io.github.astelev.around_planet.radio;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
public final class RadioRelayBlock extends BaseEntityBlock {
 public RadioRelayBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING,Direction.UP));}
 @Override protected MapCodec<? extends BaseEntityBlock> codec(){return simpleCodec(RadioRelayBlock::new);}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.FACING);}
 @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c){return defaultBlockState().setValue(BlockStateProperties.FACING,io.github.astelev.around_planet.placement.LookPlacement.facing(c).getOpposite());}
 @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(BlockStateProperties.FACING,r.rotate(s.getValue(BlockStateProperties.FACING)));}
 @Override protected BlockState mirror(BlockState s,Mirror m){return s.setValue(BlockStateProperties.FACING,m.mirror(s.getValue(BlockStateProperties.FACING)));}
 @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
 @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new RadioRelayBlockEntity(p,s);}
 @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){if(!player.getMainHandItem().isEmpty()||!player.getOffhandItem().isEmpty())return net.minecraft.world.InteractionResult.PASS;if(player instanceof net.minecraft.server.level.ServerPlayer server&&level.getBlockEntity(pos) instanceof RadioRelayBlockEntity be)RadioRegistry.open(server,be);return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);}
 @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){if(state.getBlock()!=next.getBlock()&&level.getBlockEntity(pos) instanceof RadioRelayBlockEntity be)RadioRuntime.remove(be,true);super.onRemove(state,level,pos,next,moving);}
}
