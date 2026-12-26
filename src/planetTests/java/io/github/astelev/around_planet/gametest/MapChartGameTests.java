package io.github.astelev.around_planet.gametest;
import io.github.astelev.around_planet.space.*;
import io.github.astelev.around_planet.compat.SpaceMapSnapshot;
import io.github.astelev.around_planet.network.SpaceMapPayload;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.*;
@PrefixGameTestTemplate(false)
public final class MapChartGameTests {
 @GameTest(template="empty",templateNamespace="around_planet",batch="mapCharts",timeoutTicks=100)
 public static void lunarObserverReceivesUnloadedEarthObjectsAndTheirPrimaryThroughNetworkCodec(GameTestHelper h){var level=h.getLevel();var data=SpaceOrbitData.get(level.getServer());var cells=SpaceCells.get(level);var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);var old=player.position();var focus=UUID.randomUUID();var other=UUID.randomUUID();var cell=new SpaceCells.Cell(focus,79,24000,9000,0,0,2200,0,List.of(UUID.randomUUID()));try{var planet=new PlanetScale(131072).geometry();long now=level.getGameTime();data.put(focus,new SpaceTrajectory(CelestialSystem.MOON,now,new SpaceState(new SpaceVector(12000,0,0),new SpaceVector(0,50,0)),5e7));data.put(other,new SpaceTrajectory(CelestialSystem.EARTH,now,new SpaceState(new SpaceVector(90000,0,0),new SpaceVector(0,200,0)),4e9));data.navigate(focus,new SpaceNavigation(planet,SpaceFrame.IDENTITY));data.navigate(other,new SpaceNavigation(planet,SpaceFrame.IDENTITY));SpaceDormantData.get(level.getServer()).put(new SpaceDormantData.Binding(other,"saved object",SpaceVector.ZERO,2200,List.of(new SpaceDormantData.Member(UUID.randomUUID(),SpaceVector.ZERO,SpaceVector.ZERO,SpaceVector.ZERO))));cells.add(level,cell);player.setPos(24000,9000,0);var snapshot=SpaceMapSnapshot.sample(player);h.assertTrue(snapshot!=null,"Lunar observer has no map catalog");var earth=snapshot.bodies().stream().filter(b->b.id().equals(other)).findFirst().orElseThrow(()->new AssertionError("Earth object hidden from lunar observer"));h.assertTrue(earth.primary().equals(CelestialSystem.EARTH)&&earth.x()==90000&&!earth.loaded(),"Earth object lost its native chart or was force loaded");var buf=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),level.registryAccess());try{SpaceMapPayload.CODEC.encode(buf,snapshot);var copy=SpaceMapPayload.CODEC.decode(buf);h.assertTrue(copy.equals(snapshot),"Catalog primary lost during network encoding");}finally{buf.release();}h.succeed();}finally{player.setPos(old);cells.remove(level,cell);data.remove(focus);data.remove(other);SpaceDormantData.get(level.getServer()).remove(other);}}

 @GameTest(template="empty",templateNamespace="around_planet",batch="catalogOwnership",timeoutTicks=160)
 public static void nativeSaveCapturesAddressAndActualRemovalRetiresOrbit(GameTestHelper h){
   var level=h.getLevel();var c=dev.ryanhcode.sable.api.sublevel.SubLevelContainer.getContainer(level);var p=h.absolutePos(new net.minecraft.core.BlockPos(1,3,1));
   level.setBlockAndUpdate(p,net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState());
   var ship=dev.ryanhcode.sable.api.SubLevelAssemblyHelper.assembleBlocks(level,p,List.of(p),new dev.ryanhcode.sable.companion.math.BoundingBox3i(p.getX(),p.getY(),p.getZ(),p.getX(),p.getY(),p.getZ()));
   var id=UUID.randomUUID();var ghost=UUID.randomUUID();var cells=SpaceCells.get(level);var data=SpaceOrbitData.get(level.getServer());
   var cell=new SpaceCells.Cell(id,78,24000,9000,8000,0,2200,0,List.of(ship.getUniqueId()));cells.add(level,cell);
   var path=new SpaceTrajectory(CelestialSystem.EARTH,level.getGameTime(),new SpaceState(new SpaceVector(40000,0,0),new SpaceVector(0,200,0)),4e9);data.put(id,path);data.navigate(id,new SpaceNavigation(new PlanetScale(131072).geometry(),SpaceFrame.IDENTITY));data.put(ghost,path);
   h.assertTrue(!io.github.astelev.around_planet.compat.SpaceObjectCatalog.backed(level,ghost),"Bare trajectory became a selectable ship");
   c.getHoldingChunkMap().saveAll();
   var record=SpaceCargoData.get(level.getServer()).all().stream().filter(r->r.ship().equals(ship.getUniqueId())).findFirst().orElseThrow(()->new AssertionError("Native save did not capture active ship address"));
   h.assertTrue(record.cell().equals(id)&&record.chunk()==ship.getLastSerializationPointer().chunkPos().toLong(),"Native saved address differs from cargo manifest");
   var copy=SpaceCargoData.load(SpaceCargoData.get(level.getServer()).save(new net.minecraft.nbt.CompoundTag(),level.registryAccess()),level.registryAccess());h.assertTrue(copy.all().contains(record),"Manifest lost record on restart roundtrip");
   c.removeSubLevel(ship,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);io.github.astelev.around_planet.compat.SpaceObjectCatalog.tick(level);
   h.assertTrue(data.get(id).isEmpty()&&!io.github.astelev.around_planet.compat.SpaceObjectCatalog.backed(level,id),"Destroyed last owner left ghost orbit");
   data.remove(ghost);SpaceCargoData.get(level.getServer()).remove(ship.getUniqueId());h.succeed();
 }
}
