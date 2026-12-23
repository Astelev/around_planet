package io.github.astelev.around_planet.gametest;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import org.joml.Vector3d;
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class ConnectedVesselMassGameTests {
 @GameTest(template="empty",templateNamespace="around_planet",batch="vesselX",timeoutTicks=300)
 public static void filledXAssemblyDrainAndRefillKeepMassAndCenter(GameTestHelper h){fixture(h,Direction.Axis.X,1);}
 @GameTest(template="empty",templateNamespace="around_planet",batch="vesselZ",timeoutTicks=300)
 public static void filledZAssemblyDrainAndRefillKeepMassAndCenter(GameTestHelper h){fixture(h,Direction.Axis.Z,1);}
 @GameTest(template="empty",templateNamespace="around_planet",batch="vesselWide",timeoutTicks=300)
 public static void wideVesselUsesAllCells(GameTestHelper h){fixture(h,Direction.Axis.X,2);}
 private static void fixture(GameTestHelper h,Direction.Axis axis,int width) {
  var level=h.getLevel();var p=h.absolutePos(new BlockPos(1,3,1));var positions=new ArrayList<BlockPos>();
  var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create_connected:fluid_vessel"));
  h.assertTrue(block!=net.minecraft.world.level.block.Blocks.AIR,"Create Connected fixture missing");
  int sx=axis==Direction.Axis.X?3:width,sz=axis==Direction.Axis.Z?3:width;
  for(int x=0;x<sx;x++)for(int y=0;y<width;y++)for(int z=0;z<sz;z++) {
   var pos=p.offset(x,y,z);positions.add(pos);
   level.setBlockAndUpdate(pos,block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS,axis));
  }
  h.runAfterDelay(25,()->{
   var roots=positions.stream().map(level::getBlockEntity).map(FluidTankBlockEntity.class::cast).filter(FluidTankBlockEntity::isController).toList();
   h.assertTrue(roots.size()==1,"Vessel did not form one multiblock");var root=roots.getFirst();
   int count=3*width*width;h.assertTrue(root.getTotalTankSize()==count,"Wrong horizontal vessel shape");
   var fluid=io.github.astelev.around_planet.fuel.CryogenicFluids.OXYGEN.get();
   int amount=8000;
   h.assertTrue(root.getTankInventory().fill(new FluidStack(fluid,amount),FluidAction.EXECUTE)==amount,"Vessel fill failed");
   var c=SubLevelContainer.getContainer(level);
   var ship=SubLevelAssemblyHelper.assembleBlocks(level,p,positions,new BoundingBox3i(p.getX(),p.getY(),p.getZ(),p.getX()+sx-1,p.getY()+width-1,p.getZ()+sz-1));
   c.addForceLoadTicket(ship,dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,net.minecraft.util.Unit.INSTANCE);
   h.runAfterDelay(30,()->{try {
    var cells=ship.getPlot().getLoadedChunks().stream().flatMap(v->v.getChunk().getBlockEntities().values().stream()).filter(be->be.getType()==root.getType()).map(FluidTankBlockEntity.class::cast).toList();
    var controller=cells.stream().filter(FluidTankBlockEntity::isController).findFirst().orElseThrow();
    for(var cell:cells)if(cell!=controller)cell.setController(controller.getBlockPos());
    h.assertTrue(cells.size()==count,"Vessel cells lost during assembly");
    var b=ship.getPlot().getBoundingBox();var expected=new Vector3d((b.minX()+b.maxX()+1)/2d,(b.minY()+b.maxY()+1)/2d,(b.minZ()+b.maxZ()+1)/2d);
    double contents=amount*io.github.astelev.around_planet.fuel.FuelMassBridge.storedKgPerMb(controller,fluid);
    ship.buildMassTracker();double full=ship.getSelfMassTracker().getMass();
    h.assertTrue(ship.getSelfMassTracker().getCenterOfMass().distance(expected)<1e-6,"Full vessel center moved toward its controller");
    for(int i=0;i<3;i++) {
     controller.getTankInventory().drain(amount,FluidAction.EXECUTE);
     double dry=ship.getSelfMassTracker().getMass();
     h.assertTrue(Math.abs(full-dry-contents)<1e-6,"First drain after filled assembly lost or duplicated fluid: full="+full+" dry="+dry+" contents="+contents);
     h.assertTrue(ship.getSelfMassTracker().getCenterOfMass().distance(expected)<1e-6,"Drain moved center of symmetric vessel: actual="+ship.getSelfMassTracker().getCenterOfMass()+" expected="+expected);
     ship.buildMassTracker();h.assertTrue(Math.abs(ship.getSelfMassTracker().getMass()-dry)<1e-6,"Empty rebuild changed mass");
     controller.getTankInventory().fill(new FluidStack(fluid,amount),FluidAction.EXECUTE);
     h.assertTrue(Math.abs(ship.getSelfMassTracker().getMass()-full)<1e-6,"Refill changed full mass");
     ship.buildMassTracker();
    }
    h.succeed();
   } finally {if(!ship.isRemoved())c.removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);}});
  });
 }
}
