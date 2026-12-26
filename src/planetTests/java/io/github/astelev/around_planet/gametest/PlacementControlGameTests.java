package io.github.astelev.around_planet.gametest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
import io.github.astelev.around_planet.propulsion.*;
import io.github.astelev.around_planet.turbopump.*;
import io.github.astelev.around_planet.compat.links.*;
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class PlacementControlGameTests {
 private static BlockPlaceContext context(GameTestHelper h,Player player,BlockPos p,Block block,Direction look,boolean shift){
  player.setYRot(switch(look){case NORTH->180;case WEST->90;case EAST->-90;default->0;});player.setYHeadRot(player.getYRot());player.setXRot(look==Direction.UP?-90:look==Direction.DOWN?90:0);player.setShiftKeyDown(shift);
  h.getLevel().setBlockAndUpdate(p.below(),Blocks.STONE.defaultBlockState());
  return new BlockPlaceContext(player,InteractionHand.MAIN_HAND,new ItemStack(block),new BlockHitResult(Vec3.atCenterOf(p.below()),Direction.UP,p.below(),false));
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="lookPlacement",timeoutTicks=120)
 public static void freeStandingBlocksFollowAllSixViewDirectionsAndSneakReverses(GameTestHelper h){var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);var p=h.absolutePos(new BlockPos(3,3,3));
  try{var blocks=java.util.List.of(PropulsionRegistry.GIMBAL.get(),PropulsionRegistry.LIQUID.get(),io.github.astelev.around_planet.sensor.OrbitalSensorRegistry.BLOCK.get(),io.github.astelev.around_planet.thermal.ThermalRegistry.PELTIER.get(),io.github.astelev.around_planet.thermal.ThermalRegistry.RADIATOR.get());
   for(var block:blocks)for(var d:Direction.values())for(boolean shift:new boolean[]{false,true}){
    var result=block.getStateForPlacement(context(h,player,p,block,d,shift));h.assertTrue(result.getValue(BlockStateProperties.FACING)==(shift?d.getOpposite():d),"View placement failed: "+block+" / "+d+" / "+shift);
   }h.succeed();
  }finally{h.getLevel().removeBlock(p.below(),false);}}
 @GameTest(template="empty",templateNamespace="around_planet",batch="pumpPlacement",timeoutTicks=120)
 public static void pumpUsesViewAndPipeSnapIsDisabledBySneak(GameTestHelper h){var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);var p=h.absolutePos(new BlockPos(3,3,3));var block=TurbopumpRegistry.BLOCK.get();
  try{for(var d:Direction.values())for(boolean shift:new boolean[]{false,true}){var state=block.getStateForPlacement(context(h,player,p,block,d,shift));h.assertTrue(state.getValue(TurbopumpBlock.FACING)==(shift?d.getOpposite():d),"Pump view placement failed");}
   var pipe=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:fluid_pipe")).defaultBlockState().setValue(BlockStateProperties.EAST,true).setValue(BlockStateProperties.WEST,true);h.getLevel().setBlockAndUpdate(p.west(),pipe);
   var aligned=block.getStateForPlacement(context(h,player,p,block,Direction.NORTH,false));h.assertTrue(aligned.getValue(TurbopumpBlock.FACING).getAxis()==Direction.Axis.X,"Pump did not align to adjacent pipe");
   var manual=block.getStateForPlacement(context(h,player,p,block,Direction.NORTH,true));h.assertTrue(manual.getValue(TurbopumpBlock.FACING)==Direction.SOUTH,"Sneak did not suppress automatic pipe alignment");h.succeed();
  }finally{h.getLevel().removeBlock(p.west(),false);h.getLevel().removeBlock(p.below(),false);}}
 @GameTest(template="empty",templateNamespace="around_planet",batch="pumpRoll",timeoutTicks=120)
 public static void allTwentyFourPumpOrientationsKeepSeparateFluidAndShaftFaces(GameTestHelper h){
  for(var f:Direction.values()){var sides=java.util.EnumSet.noneOf(Direction.class);for(int roll=0;roll<4;roll++){
   var state=TurbopumpRegistry.BLOCK.get().defaultBlockState().setValue(TurbopumpBlock.FACING,f).setValue(TurbopumpBlock.ROLL,roll);var aux=TurbopumpBlock.auxiliary(state);var shaft=TurbopumpBlock.shaft(state);sides.add(aux);
   h.assertTrue(f.getAxis()!=aux.getAxis()&&f.getAxis()!=shaft.getAxis()&&shaft.getAxis()!=aux.getAxis(),"Pump ports overlap");
   var be=new TurbopumpBlockEntity(BlockPos.ZERO,state);h.assertTrue(be.port(f)!=null&&be.port(f.getOpposite())!=null&&be.port(aux)!=null&&be.port(shaft)==null,"Rotated fluid capabilities incorrect");
  }h.assertTrue(sides.size()==4,"Not all secondary-inlet positions are available");}h.succeed();}
 @GameTest(template="empty",templateNamespace="around_planet",batch="nativeGhostLinks",timeoutTicks=120)
 public static void nativeCreateGhostSlotsSetAndClearFrequenciesWithoutConsumingItems(GameTestHelper h){var level=h.getLevel();var p=h.absolutePos(new BlockPos(2,2,2));var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);player.setPos(p.getX()+.5,p.getY()+.5,p.getZ()+.5);level.setBlockAndUpdate(p,PropulsionRegistry.GIMBAL.get().defaultBlockState());
  try{var be=(PropulsionBlockEntity)level.getBlockEntity(p);var menu=new EngineLinkMenu(1,player.getInventory(),be);h.assertTrue(menu.slots.size()==44&&menu.stillValid(player),"Native ghost menu invalid");
   player.getInventory().setItem(9,new ItemStack(Items.GOLD_INGOT,17));menu.clicked(0,0,net.minecraft.world.inventory.ClickType.PICKUP,player);menu.clicked(36,0,net.minecraft.world.inventory.ClickType.PICKUP,player);
   h.assertTrue(be.frequency(0).is(Items.GOLD_INGOT)&&be.frequency(0).getCount()==1&&menu.getCarried().getCount()==17,"Setting a frequency consumed items");
   menu.clicked(0,0,net.minecraft.world.inventory.ClickType.PICKUP,player);menu.clicked(36,0,net.minecraft.world.inventory.ClickType.PICKUP,player);h.assertTrue(be.frequency(0).isEmpty()&&player.getInventory().getItem(9).getCount()==17,"Clearing a frequency changed real inventory");
   menu.ghostInventory.setStackInSlot(7,new ItemStack(Items.DIAMOND));h.assertTrue(be.frequency(7).is(Items.DIAMOND),"JEI/native ghost handler does not update engine");menu.clearContents();h.assertTrue(be.frequency(7).isEmpty(),"Native clear did not clear frequencies");
   var buf=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),level.registryAccess());buf.writeBlockPos(p);var remote=new EngineLinkMenu(2,player.getInventory(),buf);h.assertTrue(remote.contentHolder==be,"Client constructor resolves holder too late");buf.release();h.succeed();
  }finally{level.removeBlock(p,false);}}
 @GameTest(template="empty",templateNamespace="around_planet",batch="horizontalLook",timeoutTicks=120)
 public static void horizontalMachinesUseViewAndSneak(GameTestHelper h){var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);var p=h.absolutePos(new BlockPos(3,3,3));
  var blocks=new java.util.ArrayList<Block>();blocks.add(io.github.astelev.around_planet.fuelcomputer.FuelComputerRegistry.BLOCK.get());blocks.add(io.github.astelev.around_planet.intake.AtmosphericIntakeRegistry.BLOCK.get());for(var b:io.github.astelev.around_planet.manufacturing.ManufacturingRegistry.MACHINES.values())blocks.add(b.get());
  try{for(var block:blocks)for(var d:Direction.Plane.HORIZONTAL)for(boolean shift:new boolean[]{false,true}){var result=block.getStateForPlacement(context(h,player,p,block,d,shift));h.assertTrue(result.getValue(BlockStateProperties.HORIZONTAL_FACING)==(shift?d.getOpposite():d),"Horizontal view placement failed: "+block);}h.succeed();}
  finally{h.getLevel().removeBlock(p.below(),false);}}
 @GameTest(template="empty",templateNamespace="around_planet",batch="pumpAutomaticRoll",timeoutTicks=120)
 public static void shaftAlignmentAndWrenchRotationPreservePumpContents(GameTestHelper h){var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);var l=h.getLevel();var p=h.absolutePos(new BlockPos(3,3,3));var block=TurbopumpRegistry.BLOCK.get();
  var shaft=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:shaft")).defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.Y);l.setBlockAndUpdate(p.above(),shaft);
  try{var state=block.getStateForPlacement(context(h,player,p,block,Direction.NORTH,false));h.assertTrue(TurbopumpBlock.shaft(state).getAxis()==Direction.Axis.Y,"Drive did not align to adjacent shaft");l.setBlockAndUpdate(p,state);var be=(TurbopumpBlockEntity)l.getBlockEntity(p);be.main.fill(new net.neoforged.neoforge.fluids.FluidStack(io.github.astelev.around_planet.fuel.CryogenicFluids.HYDROGEN.get(),200),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
   var hit=new BlockHitResult(Vec3.atCenterOf(p),state.getValue(TurbopumpBlock.FACING),p,false);block.onWrenched(state,new UseOnContext(player,InteractionHand.MAIN_HAND,hit));
   h.assertTrue(l.getBlockState(p).getValue(TurbopumpBlock.ROLL)==(state.getValue(TurbopumpBlock.ROLL)+1)%4,"Wrench did not roll pump");h.assertTrue(((TurbopumpBlockEntity)l.getBlockEntity(p)).main.getFluidAmount()==200,"Wrench discarded fuel");h.succeed();
  }finally{l.removeBlock(p,false);l.removeBlock(p.above(),false);l.removeBlock(p.below(),false);}}
 @GameTest(template="empty",templateNamespace="around_planet",batch="pumpStructureTransforms",timeoutTicks=120)
 public static void rotatingAndMirroringBlueprintsPreservesAllPumpPortDirections(GameTestHelper h){var block=TurbopumpRegistry.BLOCK.get();
  for(var f:Direction.values())for(int roll=0;roll<4;roll++){
   var state=block.defaultBlockState().setValue(TurbopumpBlock.FACING,f).setValue(TurbopumpBlock.ROLL,roll);var aux=TurbopumpBlock.auxiliary(state);
   for(var r:Rotation.values()){var changed=block.rotate(state,r);h.assertTrue(changed.getValue(TurbopumpBlock.FACING)==r.rotate(f)&&TurbopumpBlock.auxiliary(changed)==r.rotate(aux),"Rotated blueprint changed relative pump ports");}
   for(var m:Mirror.values()){var changed=block.mirror(state,m);h.assertTrue(changed.getValue(TurbopumpBlock.FACING)==m.mirror(f)&&TurbopumpBlock.auxiliary(changed)==m.mirror(aux),"Mirrored blueprint changed relative pump ports");}
  }h.succeed();}
 @GameTest(template="empty",templateNamespace="around_planet",batch="relayPlacement",timeoutTicks=120)
 public static void relayFacesAgainstViewAndSneakReverses(GameTestHelper h) {
  var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
  var p=h.absolutePos(new BlockPos(3,3,3));var block=io.github.astelev.around_planet.radio.RadioRegistry.BLOCK.get();
  try {for(var d:Direction.values())for(boolean shift:new boolean[]{false,true})
   h.assertTrue(block.getStateForPlacement(context(h,player,p,block,d,shift)).getValue(BlockStateProperties.FACING)==(shift?d:d.getOpposite()),"Relay placement direction incorrect");h.succeed();
  }finally{h.getLevel().removeBlock(p.below(),false);}
 }

}
