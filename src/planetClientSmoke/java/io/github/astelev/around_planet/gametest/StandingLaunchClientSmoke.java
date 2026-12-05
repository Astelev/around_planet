package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.*;
import io.github.astelev.around_planet.client.*;
import io.github.astelev.around_planet.compat.*;
import io.github.astelev.around_planet.network.*;
import io.github.astelev.around_planet.space.*;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import java.util.*;
import org.joml.Vector3d;

@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class StandingLaunchClientSmoke {
  public static boolean complete;private static int cycles;
  private static int ticks,phase,start;private static volatile Throwable failure;private static volatile UUID id;private static volatile SpaceCells.Cell cell;
  private static final boolean SEATED=Boolean.getBoolean("around_planet.seatedLaunchSmoke");
  private static long started;private static Vector3d relative;
  @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event){
    if(!Boolean.getBoolean("around_planet.standingLaunchSmoke"))return;
    var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;ticks++;
    if(failure!=null)throw new AssertionError("Standing launch fixture",failure);
    if(ticks>3000)throw new AssertionError("Standing launch timeout phase="+phase);
    if(mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen)
      for(var w:mc.screen.children())if(w instanceof net.minecraft.client.gui.components.Button b&&b.getMessage().getString().contains("I know")){b.onPress();return;}
    if(mc.level==null||mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
    if(phase==0){phase=1;start=ticks;server(mc,()->{
      SolarClientSmoke.setup(mc);var l=mc.getSingleplayerServer().overworld();var p=l.players().getFirst();
      for(var c:SpaceCells.get(l).all())SpaceCells.get(l).remove(l,c);
      var data=SpaceOrbitData.get(l.getServer());for(var key:data.ids())data.remove(key);
      var positions=new ArrayList<BlockPos>();for(int x=19000;x<19005;x++)for(int z=500;z<505;z++){
        var b=new BlockPos(x,280,z);l.setBlockAndUpdate(b,net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState());positions.add(b);}
      var ship=dev.ryanhcode.sable.api.SubLevelAssemblyHelper.assembleBlocks(l,positions.getFirst(),positions,new dev.ryanhcode.sable.companion.math.BoundingBox3i(19000,280,500,19004,280,504));id=ship.getUniqueId();
      var c=SubLevelContainer.getContainer(l);c.addForceLoadTicket(ship,dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,net.minecraft.util.Unit.INSTANCE);
      c.physicsSystem().setPaused(true);p.stopRiding();p.teleportTo(19002.5,281.1,502.5);p.setNoGravity(false);p.getAbilities().flying=false;p.onUpdateAbilities();
      if(SEATED){
        var b=ship.getPlot().getBoundingBox();var seatPos=new BlockPos(b.minX()+2,b.minY()+1,b.minZ()+2);
        l.setBlockAndUpdate(seatPos,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:white_seat")).defaultBlockState());
        var seat=new com.simibubi.create.content.contraptions.actors.seat.SeatEntity(l);
        seat.setPos(seatPos.getX()+.5,seatPos.getY(),seatPos.getZ()+.5);l.addFreshEntity(seat);p.startRiding(seat,true);seat.positionRider(p);
      }
    });return;}
    var c=SubLevelContainer.getContainer(mc.level);var ship=c==null||id==null?null:c.getSubLevel(id);
    if(phase==1){if(ticks-start<60||!(ship instanceof ClientSubLevel client)||SablePassengers.ship(mc.player)!=ship)return;
      require(mc.player.isPassenger()==SEATED,"Fixture attachment mismatch");
      relative=new Vector3d(mc.player.getX(),mc.player.getY(),mc.player.getZ()).sub(client.logicalPose().position());
      phase=2;start=ticks;started=System.nanoTime();server(mc,()->{
        var p=mc.getSingleplayerServer().overworld().players().getFirst();
        p.getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4),"around_planet_space launch");
      });return;
    }
    if(phase==2){if(!SpaceCells.contains(mc.player)||!(ship instanceof ClientSubLevel))return;
      require((System.nanoTime()-started)/1e9<15,"Launch stalled before arrival");phase=3;start=ticks;
      server(mc,()->{var l=mc.getSingleplayerServer().overworld();SubLevelContainer.getContainer(l).physicsSystem().setPaused(false);cell=SpaceCells.get(l).forShip(id);require(cell!=null,"No orbital cell");var p=l.players().getFirst();require(SpaceCells.contains(p),"Server player not in space");});return;
    }
    if(phase==3){if(ticks-start<120||cell==null)return;
      require(SpaceCells.contains(mc.player),"Standing player left space after transfer");require(mc.player.isPassenger()==SEATED,"Launch changed seat attachment");
      require(ship!=null,"Launched ship unloaded beside player");
      var offset=new Vector3d(mc.player.getX(),mc.player.getY(),mc.player.getZ()).sub(ship.logicalPose().position());
      require(offset.distance(relative)<2,"Player received a second transfer displacement: "+offset+" expected "+relative);
      var client=(ClientSubLevel)ship;
      // Deterministically exercise UDP arriving before the reliable transfer packet.
      var old=new Vector3d(client.logicalPose().position());var delta=new Vector3d(1000,6000,500);var target=new Vector3d(old).add(delta);
      client.logicalPose().position().set(target);
      var packet=new SpaceTransferPayload(mc.level.dimension().location(),List.of(cell),List.of(new SpaceTransferPayload.Move(id,old.x,old.y,old.z,delta.x,delta.y,delta.z)));
      SpaceShipTransferClient.accept(packet);
      require(client.lastPose().position().distance(target)<.1,"New logical pose retained old collision history");
      SpaceShipTransferClient.accept(packet);
      require(client.logicalPose().position().distance(target)<.1&&client.lastPose().position().distance(target)<.1,"Duplicate transfer moved history twice");
      SpaceShipTransferClient.accept(new SpaceTransferPayload(mc.level.dimension().location(),List.of(cell),List.of(new SpaceTransferPayload.Move(id,target.x,target.y,target.z,-delta.x,-delta.y,-delta.z))));
      // Restore the fixture's normal interpolation mode before testing a real launch;
      // the synthetic inverse jump must not normalize unrelated future UDP packets.
      ((ShipInterpolation)client.getInterpolator()).around_planet$spaceRebase(old,new Vector3d(),new org.joml.Quaterniond());
      server(mc,()->{var l=mc.getSingleplayerServer().overworld();var p=l.players().getFirst();require(SpaceCells.contains(p),"Server player lost cell after launch");var data=SpaceOrbitData.get(l.getServer());var path=data.get(cell.id()).orElseThrow();var state=data.sample(cell.id(),l.getGameTime());var r=state.position();var v=state.velocity();double eccentric=v.cross(r.cross(v)).scale(1/path.mu()).subtract(r.scale(1/r.length())).length();require(eccentric<1e-4,"Debug launch gained a false impulse: e="+eccentric);});
      phase=4;start=ticks;return;
    }
    if(phase==4&&ticks-start>10){
      require(!SpaceTransferHold.active(),"Transfer barrier did not release after absolute arrival");
      AroundPlanet.LOGGER.info("STANDING_LAUNCH_CLIENT_PASS seated={} real command, UDP-before-TCP history, duplicate packet, 120 ticks stable; elapsed={}s",SEATED,(System.nanoTime()-started)/1e9);
      cycles++;server(mc,()->{var l=mc.getSingleplayerServer().overworld();var p=l.players().getFirst();p.stopRiding();var container=SubLevelContainer.getContainer(l);var body=container.getSubLevel(id);if(body instanceof ServerSubLevel s){container.removeForceLoadTicket(s,dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,net.minecraft.util.Unit.INSTANCE);container.removeSubLevel(s,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);}});
      if(cycles<3){phase=0;return;}phase=5;complete=true;if(!Boolean.getBoolean("around_planet.fogSkySmoke"))mc.stop();
    }
  }
  private static void server(Minecraft mc,Runnable r){mc.getSingleplayerServer().execute(()->{try{r.run();}catch(Throwable x){failure=x;}});}
  private static void require(boolean v,String message){if(!v)throw new AssertionError(message);}
}
