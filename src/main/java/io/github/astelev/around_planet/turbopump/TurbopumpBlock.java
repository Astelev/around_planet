package io.github.astelev.around_planet.turbopump;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntityType;
public final class TurbopumpBlock extends DirectionalKineticBlock implements IBE<TurbopumpBlockEntity> {
 public static final net.minecraft.world.level.block.state.properties.IntegerProperty ROLL=net.minecraft.world.level.block.state.properties.IntegerProperty.create("roll",0,3);
 public TurbopumpBlock(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(ROLL,0));}
 @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block,BlockState> b){super.createBlockStateDefinition(b);b.add(ROLL);}
 @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c){
  var look=io.github.astelev.around_planet.placement.LookPlacement.facing(c);var front=look;
  if(!io.github.astelev.around_planet.placement.LookPlacement.reversed(c)){
   Direction best=null;double score=-1;var view=net.minecraft.world.phys.Vec3.atLowerCornerOf(look.getNormal());
   for(var side:Direction.values()){
    var at=c.getClickedPos().relative(side);var state=c.getLevel().getBlockState(at);
    if(!com.simibubi.create.content.fluids.pipes.FluidPipeBlock.canConnectTo(c.getLevel(),at,state,side))continue;
    if(side.getAxis()==look.getAxis()){best=null;front=look;break;}
    double projection=view.x*side.getStepX()+view.y*side.getStepY()+view.z*side.getStepZ();
    if(Math.abs(projection)>score){score=Math.abs(projection);best=projection>0?side:side.getOpposite();}
   }
   if(best!=null)front=best;
  }
  var result=defaultBlockState().setValue(FACING,front).setValue(ROLL,0);
  if(!io.github.astelev.around_planet.placement.LookPlacement.reversed(c)){
   int bestRoll=0,bestScore=-1;
   for(int roll=0;roll<4;roll++){var candidate=result.setValue(ROLL,roll);int score=0;var aux=auxiliary(candidate);var at=c.getClickedPos().relative(aux);
    if(com.simibubi.create.content.fluids.pipes.FluidPipeBlock.canConnectTo(c.getLevel(),at,c.getLevel().getBlockState(at),aux))score+=4;
    var axis=shaft(candidate);for(var side:new Direction[]{axis,axis.getOpposite()}){at=c.getClickedPos().relative(side);var near=c.getLevel().getBlockState(at);
     if(near.getBlock() instanceof com.simibubi.create.content.kinetics.base.IRotate k&&k.hasShaftTowards(c.getLevel(),at,near,side.getOpposite()))score+=2;}
    if(score>bestScore){bestRoll=roll;bestScore=score;}
   }
   result=result.setValue(ROLL,bestRoll);
  }
  return result;
 }
 private static BlockState oriented(BlockState s,Direction front,Direction aux){
  var state=s.setValue(FACING,front);for(int roll=0;roll<4;roll++){var candidate=state.setValue(ROLL,roll);if(auxiliary(candidate)==aux)return candidate;}throw new IllegalArgumentException("Parallel pump ports");
 }
 @Override public BlockState rotate(BlockState s,net.minecraft.world.level.block.Rotation r){return oriented(s,r.rotate(s.getValue(FACING)),r.rotate(auxiliary(s)));}
 @Override public BlockState mirror(BlockState s,net.minecraft.world.level.block.Mirror m){return oriented(s,m.mirror(s.getValue(FACING)),m.mirror(auxiliary(s)));}
 @Override public net.minecraft.world.InteractionResult onWrenched(BlockState s,net.minecraft.world.item.context.UseOnContext c){
  if(c.getClickedFace().getAxis()==s.getValue(FACING).getAxis()){
   if(!c.getLevel().isClientSide){com.simibubi.create.content.kinetics.base.KineticBlockEntity.switchToBlockState(c.getLevel(),c.getClickedPos(),s.cycle(ROLL));c.getLevel().invalidateCapabilities(c.getClickedPos());}
   return net.minecraft.world.InteractionResult.sidedSuccess(c.getLevel().isClientSide);
  }
  return super.onWrenched(s,c);
 }
 public static Direction auxiliary(BlockState s){var f=s.getValue(FACING);var up=f.getAxis()==Direction.Axis.Y?(f==Direction.UP?Direction.SOUTH:Direction.NORTH):Direction.UP;
  var right=cross(f,up);return switch(s.getValue(ROLL)){case 1->right;case 2->up.getOpposite();case 3->right.getOpposite();default->up;};
 }
 private static Direction cross(Direction f,Direction a){return Direction.getNearest(f.getStepY()*a.getStepZ()-f.getStepZ()*a.getStepY(),f.getStepZ()*a.getStepX()-f.getStepX()*a.getStepZ(),f.getStepX()*a.getStepY()-f.getStepY()*a.getStepX());}
 public static Direction shaft(BlockState s){return cross(s.getValue(FACING),auxiliary(s));}
 @Override public Direction.Axis getRotationAxis(BlockState s){return shaft(s).getAxis();}
 @Override public boolean hasShaftTowards(LevelReader l,BlockPos p,BlockState s,Direction face){return face.getAxis()==getRotationAxis(s);}
 @Override public Class<TurbopumpBlockEntity> getBlockEntityClass(){return TurbopumpBlockEntity.class;}
 @Override public BlockEntityType<? extends TurbopumpBlockEntity> getBlockEntityType(){return TurbopumpRegistry.TYPE.get();}
}
