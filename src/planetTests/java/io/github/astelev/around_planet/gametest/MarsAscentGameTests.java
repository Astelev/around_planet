package io.github.astelev.around_planet.gametest;
import io.github.astelev.around_planet.space.*;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import org.joml.*;
import java.util.*;
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class MarsAscentGameTests {
 @GameTest(template="empty",templateNamespace="around_planet",batch="marsAscent",timeoutTicks=2000)
 public static void ascentRestoresMarsRelativeOrbitAndNativeInventory(GameTestHelper h){
  var level=h.getLevel().getServer().getLevel(MarsSurface.dimension());var space=level.getServer().overworld();var c=SubLevelContainer.getContainer(level);var target=SubLevelContainer.getContainer(space);var p=new BlockPos(200,280,200);level.getChunk(p);level.setBlockAndUpdate(p,Blocks.CHEST.defaultBlockState());
  var ship=SubLevelAssemblyHelper.assembleBlocks(level,p,java.util.List.of(p),new BoundingBox3i(p.getX(),p.getY(),p.getZ(),p.getX(),p.getY(),p.getZ()));var id=ship.getUniqueId();c.addForceLoadTicket(ship,dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,net.minecraft.util.Unit.INSTANCE);
  var chest=ship.getPlot().getLoadedChunks().stream().flatMap(ch->ch.getChunk().getBlockEntities().values().stream()).filter(be->be instanceof net.minecraft.world.level.block.entity.ChestBlockEntity).map(be->(net.minecraft.world.level.block.entity.ChestBlockEntity)be).findFirst().orElseThrow();chest.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT,9));
  h.onEachTick(()->{if(!ship.isRemoved()&&c.getSubLevel(id)!=null&&c.physicsSystem().getPhysicsHandle(ship).isValid()){var pipe=c.physicsSystem().getPipeline();pipe.teleport(ship,new Vector3d(200,1100,200),new Quaterniond());pipe.resetVelocity(ship);pipe.addLinearAndAngularVelocity(ship,new Vector3d(0,120,0),new Vector3d());ship.updateBoundingBox();}});
  h.succeedWhen(()->{var moved=target.getSubLevel(id);h.assertTrue(moved!=null,"Waiting for Mars ascent and orbital-space destination chunks");var cell=SpaceCells.get(space).forShip(id);h.assertTrue(cell!=null,"Mars ascent lost its orbital frame");var trajectory=SpaceOrbitData.get(space.getServer()).get(cell.id()).orElseThrow();h.assertTrue(trajectory.primary().equals(CelestialSystem.MARS),"Mars ascent used Earth/Moon as its primary");h.assertTrue(((net.minecraft.world.level.block.entity.ChestBlockEntity)space.getBlockEntity(chest.getBlockPos())).getItem(0).getCount()==9,"Inventory lost during Mars ascent");target.removeSubLevel((dev.ryanhcode.sable.sublevel.ServerSubLevel)moved,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);SpaceCells.get(space).remove(space,cell);SpaceOrbitData.get(space.getServer()).remove(cell.id());});
 }
}
