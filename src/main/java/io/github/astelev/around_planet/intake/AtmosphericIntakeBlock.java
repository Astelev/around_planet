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
 private static final java.util.Map<Direction,net.minecraft.world.phys.shapes.VoxelShape> SHAPES=shapes();
 private static java.util.Map<Direction,net.minecraft.world.phys.shapes.VoxelShape> shapes(){var result=new java.util.EnumMap<Direction,net.minecraft.world.phys.shapes.VoxelShape>(Direction.class);double[][] boxes={{1,0,2,15,14,16},{0,1,0,16,3,3},{0,12,0,16,14,3},{0,3,0,2,12,3},{14,3,0,16,12,3},{2,3,2,14,12,3},{5,14,5,11,16,11},{3,3,0,4,12,2},{6,3,0,7,12,2},{9,3,0,10,12,2},{12,3,0,13,12,2}};for(var face:new Direction[]{Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST}){var shape=net.minecraft.world.phys.shapes.Shapes.empty();for(var b:boxes){double x0=b[0],z0=b[2],x1=b[3],z1=b[5];int turns=face==Direction.NORTH?0:face==Direction.EAST?1:face==Direction.SOUTH?2:3;for(int i=0;i<turns;i++){double a=16-z1,c=16-z0;z0=x0;z1=x1;x0=a;x1=c;}shape=net.minecraft.world.phys.shapes.Shapes.or(shape,Block.box(x0,b[1],z0,x1,b[4],z1));}result.put(face,shape.optimize());}return result;}
 @Override public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,net.minecraft.world.phys.shapes.CollisionContext context){return SHAPES.get(state.getValue(BlockStateProperties.HORIZONTAL_FACING));}
 public AtmosphericIntakeBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.HORIZONTAL_FACING);}
 @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c){return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,io.github.astelev.around_planet.placement.LookPlacement.horizontal(c));}
 @Override public Direction.Axis getRotationAxis(BlockState s){return Direction.Axis.Y;}
 @Override public boolean hasShaftTowards(LevelReader l,BlockPos p,BlockState s,Direction face){return face==Direction.UP;}
 @Override public Class<AtmosphericIntakeBlockEntity> getBlockEntityClass(){return AtmosphericIntakeBlockEntity.class;}
 @Override public BlockEntityType<? extends AtmosphericIntakeBlockEntity> getBlockEntityType(){return AtmosphericIntakeRegistry.TYPE.get();}
}
