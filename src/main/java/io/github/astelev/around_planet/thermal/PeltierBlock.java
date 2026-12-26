package io.github.astelev.around_planet.thermal;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
public final class PeltierBlock extends BaseEntityBlock {
 public PeltierBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING,Direction.NORTH));}
 @Override protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec(){return simpleCodec(PeltierBlock::new);}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.FACING);}
 @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c){return defaultBlockState().setValue(BlockStateProperties.FACING,io.github.astelev.around_planet.placement.LookPlacement.facing(c));}
 @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(BlockStateProperties.FACING,r.rotate(s.getValue(BlockStateProperties.FACING)));}
 @Override protected BlockState mirror(BlockState s,Mirror m){return s.rotate(m.getRotation(s.getValue(BlockStateProperties.FACING)));}
 @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
 @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new PeltierBlockEntity(p,s);}
 @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide?null:createTickerHelper(t,ThermalRegistry.PELTIER_TYPE.get(),PeltierBlockEntity::tick);}
 @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){if(!l.isClientSide&&l.getBlockEntity(p) instanceof PeltierBlockEntity be)player.displayClientMessage(net.minecraft.network.chat.Component.translatable("around_planet.thermal.peltier_status",String.format(java.util.Locale.ROOT,"%.1f",be.a),String.format(java.util.Locale.ROOT,"%.1f",be.b),String.format(java.util.Locale.ROOT,"%.1f",be.output),be.energy.getEnergyStored()),true);return net.minecraft.world.InteractionResult.sidedSuccess(l.isClientSide);}
 @Override protected void randomTick(BlockState s,net.minecraft.server.level.ServerLevel level,BlockPos p,net.minecraft.util.RandomSource random){var d=s.getValue(BlockStateProperties.FACING);double a=level.getBlockEntity(p) instanceof PeltierBlockEntity be?be.hot.value():23,b=level.getBlockEntity(p) instanceof PeltierBlockEntity be?be.cold.value():23;if(Math.abs(a-b)>30){ThermalNetworks.consumeIce(level,p.relative(d),b,random);ThermalNetworks.consumeIce(level,p.relative(d.getOpposite()),a,random);}}
}
