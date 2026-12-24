package io.github.astelev.around_planet.turbopump;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntityType;
public final class TurbopumpBlock extends DirectionalKineticBlock implements IBE<TurbopumpBlockEntity> {
 public TurbopumpBlock(Properties p){super(p);}
 public static Direction auxiliary(BlockState s){return s.getValue(FACING).getAxis()==Direction.Axis.Y?(s.getValue(FACING)==Direction.UP?Direction.SOUTH:Direction.NORTH):Direction.UP;}
 public static Direction shaft(BlockState s){var f=s.getValue(FACING);var a=auxiliary(s);return Direction.getNearest(f.getStepY()*a.getStepZ()-f.getStepZ()*a.getStepY(),f.getStepZ()*a.getStepX()-f.getStepX()*a.getStepZ(),f.getStepX()*a.getStepY()-f.getStepY()*a.getStepX());}
 @Override public Direction.Axis getRotationAxis(BlockState s){return shaft(s).getAxis();}
 @Override public boolean hasShaftTowards(LevelReader l,BlockPos p,BlockState s,Direction face){return face.getAxis()==getRotationAxis(s);}
 @Override public Class<TurbopumpBlockEntity> getBlockEntityClass(){return TurbopumpBlockEntity.class;}
 @Override public BlockEntityType<? extends TurbopumpBlockEntity> getBlockEntityType(){return TurbopumpRegistry.TYPE.get();}
}
