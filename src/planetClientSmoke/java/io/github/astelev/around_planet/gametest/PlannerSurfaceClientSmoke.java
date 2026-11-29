package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.client.*;
import io.github.astelev.around_planet.network.*;
import io.github.astelev.around_planet.space.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import java.util.*;

@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class PlannerSurfaceClientSmoke {
  private static int ticks,phase,start;
  private static UUID session;
  private static OrbitMapScreen parent;
  private static volatile Throwable failure;
  private static final UUID ID=UUID.fromString("00000000-0000-0000-1111-000000000068");
  @net.neoforged.bus.api.SubscribeEvent
  public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
    if(!Boolean.getBoolean("around_planet.plannerSurfaceSmoke"))return;
    var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;ticks++;
    if(failure!=null)throw new AssertionError("Planner surface fixture",failure);
    if(ticks%100==0)AroundPlanet.LOGGER.info("PLANNER_SURFACE_PHASE {}",phase);
    if(ticks>3000)throw new AssertionError("Planner surface timeout phase="+phase);
    if(mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen)
      for(var w:mc.screen.children())if(w instanceof net.minecraft.client.gui.components.Button b&&b.getMessage().getString().contains("I know")){b.onPress();return;}
    if(mc.level==null||mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
    if(phase==0){phase=1;start=ticks;server(mc,()->{
      SolarClientSmoke.setup(mc);
      var l=mc.getSingleplayerServer().overworld();var p=l.players().getFirst();
      var source=new BlockPos(40,280,40);
      l.setBlockAndUpdate(source,io.github.astelev.around_planet.maneuver.ManeuverRegistry.PLANNER.get().defaultBlockState());
      var ship=dev.ryanhcode.sable.api.SubLevelAssemblyHelper.assembleBlocks(l,source,List.of(source),new dev.ryanhcode.sable.companion.math.BoundingBox3i(40,280,40,40,280,40));
      var container=dev.ryanhcode.sable.api.sublevel.SubLevelContainer.getContainer(l);
      container.addForceLoadTicket(ship,dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,net.minecraft.util.Unit.INSTANCE);
      container.physicsSystem().getPipeline().teleport(ship,new org.joml.Vector3d(40001,6144,0),ship.logicalPose().orientation());ship.updateBoundingBox();ship.updateLastPose();
      var cells=SpaceCells.get(l);var old=cells.all().stream().filter(c->c.id().equals(ID)).findFirst().orElseThrow();
      cells.add(l,new SpaceCells.Cell(old.id(),old.slot(),old.x(),old.y(),old.z(),old.originX(),old.originY(),old.originZ(),List.of(ship.getUniqueId())));
      var box=ship.getPlot().getBoundingBox();var block=new BlockPos(box.minX(),box.minY(),box.minZ());
      require(l.getBlockEntity(block)!=null,"Planner was not assembled");
      ManeuverPayload.open(p,block);
    });return;}
    if(phase==1){if(!(mc.screen instanceof OrbitMapScreen map)||ticks-start<35)return;
      session=ManeuverClient.current().session();require(!session.equals(ManeuverPayload.NONE),"No real server editor grant");parent=map;
      var camera=(OrbitCamera)field(map,"camera");double r=ManeuverClient.current().system().earthRadius();
      camera.fit(new SpaceState(new SpaceVector(1,0,0),SpaceVector.ZERO),r*2);camera.pitch=0;phase=2;start=ticks;return;}
    if(phase==2){if(ticks-start<10)return;clickOrbit(true);require(mc.screen==parent,"Planet stole overlapping orbit click");phase=3;start=ticks;return;}
    if(phase==3){if(ManeuverClient.current().nodes().size()!=1)return;
      var c=project(SpaceVector.ZERO);double r=ManeuverClient.current().system().earthRadius();
      double y=c.y()+r*((OrbitCamera)field(parent,"camera")).scale(size())*.45;
      parent.mouseClicked(c.x(),y,0);parent.mouseReleased(c.x(),y,0);
      require(mc.screen!=parent,"Planet background click did not open surface map");phase=4;start=ticks;return;}
    if(phase==4){
      if(mc.screen!=null&&mc.screen.getClass().getName().equals("xaero.map.gui.GuiMap"))
        for(var w:mc.screen.children())if(w instanceof net.minecraft.client.gui.components.Button b&&b.visible&&b.active&&b.getMessage().getString().equals("Confirm")){b.onPress();return;}
      if(ticks-start<300)return;
      require(ManeuverClient.current().session().equals(session),"Editor grant expired in child map");
      require(ManeuverClient.now()>ManeuverClient.current().trajectory().epochTick()+200,"Child did not outlive lease duration");
      mc.setScreen(parent);phase=5;start=ticks;return;
    }
    if(phase==5){if(ticks-start<30)return;
      require(ManeuverClient.current().session().equals(session),"Returning revoked editor grant");
      var camera=(OrbitCamera)field(parent,"camera");camera.pitch=.6;camera.zoom=1.2;phase=6;start=ticks;return;}
    if(phase==6){if(ticks-start<10)return;clickOrbit(false);phase=7;start=ticks;return;}
    if(phase==7){if(ManeuverClient.current().nodes().size()!=2)return;
      parent.onClose();phase=8;start=ticks;return;}
    if(phase==8){if(ticks-start<25)return;
      server(mc,()->ManeuverPayload.refresh(mc.getSingleplayerServer().overworld().players().getFirst(),ID));phase=9;start=ticks;return;}
    if(phase==9){if(ticks-start<20)return;
      require(ManeuverClient.current().session().equals(ManeuverPayload.NONE),"Final close retained editor rights");
      AroundPlanet.LOGGER.info("PLANNER_SURFACE_CLIENT_PASS xaero={} orbit over globe priority; child >200 ticks; same grant; create after return; final revoke",net.neoforged.fml.ModList.get().isLoaded("xaeroworldmap"));phase=10;mc.stop();}
  }
  private static void clickOrbit(boolean overGlobe){
    var packet=ManeuverClient.current();var path=packet.trajectory();long now=ManeuverClient.now();
    double period=2*Math.PI*Math.sqrt(Math.pow(path.initial().position().length(),3)/path.mu());
    for(int i=5;i<350;i++){
      var position=path.at(now+Math.round(period*20*i/360)).position();var xy=project(position);
      if(!(Boolean)call(parent,"visible",new Class[]{SpaceVector.class},position))continue;
      Object hit=call(parent,"planetAt",new Class[]{double.class,double.class},xy.x(),xy.y());
      if((hit!=null)!=overGlobe)continue;
      var layer=field(parent,"maneuvers");
      var preview=(ManeuverPreview)field(layer,"preview");
      boolean nearNode=preview.nodes().stream().anyMatch(n->{var q=project(n.position());return Math.hypot(q.x()-xy.x(),q.y()-xy.y())<16;});
      if(nearNode)continue;
      var rendezvous=field(parent,"rendezvous");
      if(call(rendezvous,"pointAt",new Class[]{double.class,double.class},xy.x(),xy.y())!=null)continue;
      boolean nearBody=SpaceMapCatalog.current().bodies().stream().anyMatch(b->{
        var v=new SpaceVector(b.x(),b.y(),b.z()).add(OrbitChart.offset(packet.system(),b.primary(),CelestialSystem.EARTH,SpaceMapCatalog.current().now()));
        var q=project(v);return Math.hypot(q.x()-xy.x(),q.y()-xy.y())<16;});
      if(nearBody)continue;
      if(call(layer,"pick",new Class[]{double.class,double.class,boolean.class},xy.x(),xy.y(),true)==null)continue;
      parent.mouseClicked(xy.x(),xy.y(),0);parent.mouseReleased(xy.x(),xy.y(),0);return;
    }
    throw new AssertionError("No orbit point for overlap="+overGlobe);
  }
  private static double size(){return (double)call(parent,"size",new Class[]{});}
  private static OrbitCamera.Point project(SpaceVector p){return (OrbitCamera.Point)call(parent,"project",new Class[]{SpaceVector.class},p);}
  private static Object call(Object o,String name,Class<?>[] types,Object...args){try{var m=o.getClass().getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(o,args);}catch(Exception x){throw new AssertionError(x);}}
  private static Object field(Object o,String name){try{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}catch(Exception x){throw new AssertionError(x);}}
  private static void server(Minecraft mc,Runnable work){mc.getSingleplayerServer().execute(()->{try{work.run();}catch(Throwable x){failure=x;}});}
  private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
