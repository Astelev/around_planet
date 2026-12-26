package io.github.astelev.around_planet.fuelcomputer;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;

public final class FuelComputerBlock extends BaseEntityBlock {
  public static final MapCodec<FuelComputerBlock> CODEC = simpleCodec(FuelComputerBlock::new);

  public FuelComputerBlock(Properties p) {
    super(p);
    registerDefaultState(
        stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
  }

  @Override
  protected MapCodec<? extends BaseEntityBlock> codec() {
    return CODEC;
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
    b.add(HorizontalDirectionalBlock.FACING);
  }

  @Override
  public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c) {
    return defaultBlockState()
        .setValue(HorizontalDirectionalBlock.FACING, io.github.astelev.around_planet.placement.LookPlacement.horizontal(c));
  }

  @Override
  protected BlockState rotate(BlockState s, Rotation r) {
    return s.setValue(
        HorizontalDirectionalBlock.FACING, r.rotate(s.getValue(HorizontalDirectionalBlock.FACING)));
  }

  @Override
  protected BlockState mirror(BlockState s, Mirror m) {
    return s.rotate(m.getRotation(s.getValue(HorizontalDirectionalBlock.FACING)));
  }

  @Override
  protected net.minecraft.world.phys.shapes.VoxelShape getShape(
      BlockState s, BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
    return net.minecraft.world.phys.shapes.Shapes.or(
        Block.box(0, 0, 0, 16, 2, 16), Block.box(1, 2, 1, 15, 14, 15));
  }

  @Override
  protected RenderShape getRenderShape(BlockState s) {
    return RenderShape.MODEL;
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
    return new FuelComputerBlockEntity(p, s);
  }

  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
      Level l, BlockState s, BlockEntityType<T> t) {
    return l.isClientSide
        ? null
        : createTickerHelper(t, FuelComputerRegistry.TYPE.get(), FuelComputerBlockEntity::tick);
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState s, Level l, BlockPos p, Player player, BlockHitResult hit) {
    if (l.getBlockEntity(p) instanceof FuelComputerBlockEntity be) {
      if (!l.isClientSide) be.calculate();
      else io.github.astelev.around_planet.client.FuelComputerScreen.open(be);
      return InteractionResult.sidedSuccess(l.isClientSide);
    }
    return InteractionResult.PASS;
  }
}
