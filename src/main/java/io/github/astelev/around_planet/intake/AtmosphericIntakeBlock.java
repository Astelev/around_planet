package io.github.astelev.around_planet.intake;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
public final class AtmosphericIntakeBlock extends KineticBlock implements IBE<AtmosphericIntakeBlockEntity>{
 public AtmosphericIntakeBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.HORIZONTAL_FACING);}
 @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c){return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite());}
 @Override public Direction.Axis getRotationAxis(BlockState s){return Direction.Axis.Y;}
 @Override public boolean hasShaftTowards(LevelReader l,BlockPos p,BlockState s,Direction face){return face==Direction.UP;}
 @Override public Class<AtmosphericIntakeBlockEntity> getBlockEntityClass(){return AtmosphericIntakeBlockEntity.class;}
 @Override public BlockEntityType<? extends AtmosphericIntakeBlockEntity> getBlockEntityType(){return AtmosphericIntakeRegistry.TYPE.get();}
}
