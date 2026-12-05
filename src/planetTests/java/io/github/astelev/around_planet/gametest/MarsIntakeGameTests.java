package io.github.astelev.around_planet.gametest;
import io.github.astelev.around_planet.intake.*;
import io.github.astelev.around_planet.space.*;
import io.github.astelev.around_planet.compat.*;
import io.github.astelev.around_planet.fuel.CryogenicFluids;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class MarsIntakeGameTests {
 @GameTest(template="empty",templateNamespace="around_planet",batch="marsIntake",timeoutTicks=240)
 public static void outsideCollectorsUseNativePressureAndConfiguredAtmosphericGases(GameTestHelper h){
  var earth=h.getLevel();var mars=earth.getServer().getLevel(MarsSurface.dimension());var p=new BlockPos(12008,280,12008);var e=p.east(3);var ec=new net.minecraft.world.level.ChunkPos(e);var mc=new net.minecraft.world.level.ChunkPos(p);earth.getChunk(e);mars.getChunk(p);earth.setChunkForced(ec.x,ec.z,true);mars.setChunkForced(mc.x,mc.z,true);
  earth.setBlockAndUpdate(e,AtmosphericIntakeRegistry.BLOCK.get().defaultBlockState());mars.setBlockAndUpdate(p,AtmosphericIntakeRegistry.BLOCK.get().defaultBlockState());
  h.onEachTick(()->{for(var l:java.util.List.of(earth,mars)){var pos=l==earth?e:p;if(l.getBlockEntity(pos) instanceof AtmosphericIntakeBlockEntity be){be.setSpeed(64);be.tick();}}});
  h.runAfterDelay(80,()->{try{var a=(AtmosphericIntakeBlockEntity)earth.getBlockEntity(e);var b=(AtmosphericIntakeBlockEntity)mars.getBlockEntity(p);h.assertTrue(a.tank.getFluidAmount()>0&&b.tank.getFluidAmount()>0,"Collector did not produce atmosphere gas: earth="+a.tank.getFluidAmount()+" mars="+b.tank.getFluidAmount());h.assertTrue(a.tank.getFluid().is(net.minecraft.core.registries.BuiltInRegistries.FLUID.get(net.minecraft.resources.ResourceLocation.parse("create_submarine:oxygen")))&&b.tank.getFluid().is(CryogenicFluids.CARBON_DIOXIDE.get()),"Atmospheric gases do not match dimension configuration");h.assertTrue(b.pressure>0&&b.production<a.production&&b.production>0,"Mars gas output did not follow thin aerodynamic pressure");h.assertTrue(b.output.fill(b.tank.getFluid().copy(),FluidAction.EXECUTE)==0,"Output capability accepted externally injected gas");var old=b.tank.getFluidAmount();b.output.drain(10,FluidAction.EXECUTE);h.assertTrue(b.tank.getFluidAmount()==old-10,"Collector gas cannot be extracted");h.succeed();}finally{earth.removeBlock(e,false);mars.removeBlock(p,false);earth.setChunkForced(ec.x,ec.z,false);mars.setChunkForced(mc.x,mc.z,false);}});
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="marsIntakeRoom",timeoutTicks=400)
 public static void pressurizedRoomCannotBeHarvestedAndBreachRestoresOutsideAccess(GameTestHelper h){
  var mars=h.getLevel().getServer().getLevel(MarsSurface.dimension());var f=StationaryAirGameTests.room(h,14336,true,mars);var p=f.base().offset(3,1,3);f.level().setBlockAndUpdate(p,AtmosphericIntakeRegistry.BLOCK.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
  StationaryAirGameTests.readyAir(h,f,60,()->{try{h.assertTrue(!AtmosphericIntakeEnvironment.exposed(mars,p,Direction.NORTH),"Collector harvested artificial room air");var be=(AtmosphericIntakeBlockEntity)mars.getBlockEntity(p);be.setSpeed(64);be.tick();h.assertTrue(be.tank.isEmpty(),"Collector generated gas in a pressurized room");mars.removeBlock(f.base().offset(0,2,3),false);h.assertTrue(AtmosphericIntakeEnvironment.exposed(mars,p,Direction.NORTH),"Exposed collector stayed blocked after depressurization");h.succeed();}finally{f.clean();}});
 }
}
