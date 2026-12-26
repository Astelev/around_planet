package io.github.astelev.around_planet.thermal;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
public final class RadiatorBlock extends BaseEntityBlock {
 public RadiatorBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING,Direction.NORTH));}
 @Override protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec(){return simpleCodec(RadiatorBlock::new);}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.FACING);}
 @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c){return defaultBlockState().setValue(BlockStateProperties.FACING,io.github.astelev.around_planet.placement.LookPlacement.facing(c));}
 @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(BlockStateProperties.FACING,r.rotate(s.getValue(BlockStateProperties.FACING)));}
 @Override protected BlockState mirror(BlockState s,Mirror m){return s.rotate(m.getRotation(s.getValue(BlockStateProperties.FACING)));}
 @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
 @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new RadiatorBlockEntity(p,s);}
 @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide?null:createTickerHelper(t,ThermalRegistry.RADIATOR_TYPE.get(),RadiatorBlockEntity::tick);}
 @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,net.minecraft.world.phys.shapes.CollisionContext c){return switch(s.getValue(BlockStateProperties.FACING).getAxis()){case X->box(6,0,0,10,16,16);case Y->box(0,6,0,16,10,16);case Z->box(0,0,6,16,16,10);};}
 @Override protected void neighborChanged(BlockState s,Level l,BlockPos p,Block b,BlockPos q,boolean moving){ThermalNetworks.invalidate(l);super.neighborChanged(s,l,p,b,q,moving);}
 @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){if(!l.isClientSide&&l.getBlockEntity(p) instanceof RadiatorBlockEntity be)player.displayClientMessage(net.minecraft.network.chat.Component.translatable("around_planet.thermal.radiator_status",String.format(java.util.Locale.ROOT,"%.1f",be.heat.value()),String.format(java.util.Locale.ROOT,"%.2f",be.removed)),true);return net.minecraft.world.InteractionResult.sidedSuccess(l.isClientSide);}
}
