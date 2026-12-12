package io.github.astelev.around_planet.gas;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class PressureTankBlock extends KineticBlock implements IBE<PressureTankBlockEntity>{
 public static final net.minecraft.world.level.block.state.properties.BooleanProperty TOP=net.minecraft.world.level.block.state.properties.BooleanProperty.create("top"),BOTTOM=net.minecraft.world.level.block.state.properties.BooleanProperty.create("bottom");
 public PressureTankBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(TOP,true).setValue(BOTTOM,true));}
 protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(TOP,BOTTOM);}
 public Direction.Axis getRotationAxis(BlockState s){return Direction.Axis.Y;}
 @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.INVISIBLE;}
 public boolean hasShaftTowards(LevelReader l,BlockPos p,BlockState s,Direction face){return face==Direction.UP&&s.getValue(TOP);}
 public Class<PressureTankBlockEntity> getBlockEntityClass(){return PressureTankBlockEntity.class;}
 public BlockEntityType<? extends PressureTankBlockEntity> getBlockEntityType(){return PressureTankRegistry.TYPE.get();}
 @Override public void onPlace(BlockState s,Level l,BlockPos p,BlockState old,boolean moving){super.onPlace(s,l,p,old,moving);if(!s.is(old.getBlock()))dirty(l,p);}
 @Override public void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving){
   // As with Create tanks, detach the old BE before splitting. Otherwise connectivity
   // callbacks can write its cached block state back while the source cell is removed.
   var removed=!s.is(next.getBlock())&&l.getBlockEntity(p) instanceof PressureTankBlockEntity be?be:null;
   super.onRemove(s,l,p,next,moving);
   if(removed!=null&&!l.isClientSide&&!removed.isRupturing())ConnectivityHandler.splitMulti(removed);
   if(!s.is(next.getBlock()))dirty(l,p);
 }
 private static void dirty(Level l,BlockPos p){if(l.isClientSide)return;for(var d:Direction.values())if(l.hasChunkAt(p.relative(d))&&l.getBlockEntity(p.relative(d)) instanceof PressureTankBlockEntity be)be.connectivityDirty=true;if(l.getBlockEntity(p) instanceof PressureTankBlockEntity be)be.connectivityDirty=true;}
 @Override protected void neighborChanged(BlockState s,Level l,BlockPos p,Block block,BlockPos from,boolean moving){super.neighborChanged(s,l,p,block,from,moving);if(!l.isClientSide&&l.getBlockEntity(p) instanceof PressureTankBlockEntity be){var c=be.getControllerBE();if(c!=null)c.environmentChanged();}}
 protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack,BlockState s,Level l,BlockPos p,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit){
   if(l.getBlockEntity(p) instanceof PressureTankBlockEntity be&&!player.isSpectator()&&player.mayBuild()&&net.neoforged.neoforge.fluids.FluidUtil.getFluidHandler(stack).isPresent()){
     if(!l.isClientSide)net.neoforged.neoforge.fluids.FluidUtil.interactWithFluidHandler(player,hand,be.fluids);return net.minecraft.world.ItemInteractionResult.sidedSuccess(l.isClientSide);
   }return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
 }
 protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){if(!l.isClientSide&&l.getBlockEntity(p) instanceof PressureTankBlockEntity be)player.openMenu(be,p);return net.minecraft.world.InteractionResult.sidedSuccess(l.isClientSide);}
 @Override public boolean hasAnalogOutputSignal(BlockState s){return true;}
 @Override public int getAnalogOutputSignal(BlockState s,Level l,BlockPos p){if(l.getBlockEntity(p) instanceof PressureTankBlockEntity be){var c=be.getControllerBE();if(c!=null)return (int)Math.clamp(Math.floor(c.pressure()/io.github.astelev.around_planet.PlanetConfig.GAS_MAX_PRESSURE.get()*15),0,15);}return 0;}
}
