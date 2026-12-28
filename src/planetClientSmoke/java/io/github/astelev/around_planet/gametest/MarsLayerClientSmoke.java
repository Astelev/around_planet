package io.github.astelev.around_planet.gametest;
import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.space.*;
import io.github.astelev.around_planet.mars.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.*;
import net.minecraft.world.level.block.Blocks;
import java.util.*;
@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class MarsLayerClientSmoke {
 private static volatile Throwable failure;private static volatile boolean ready;private static volatile BlockPos sandEdge,iceEdge,column;private static volatile MarsTerrain.Sample cap;private static int ticks,phase,start;
 @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  if(mc.screen!=null&&(mc.screen.getClass().getName().contains("pondus")||mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen))for(var w:mc.screen.children())if(w instanceof Button b&&(b.getMessage().getString().equals("Skip")||b.getMessage().getString().contains("I know"))){b.onPress();return;}
  if(failure!=null)throw new AssertionError("Mars layer fixture",failure);if(++ticks>3000)throw new AssertionError("Mars layer timeout phase="+phase);if(mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
  if(phase==0){phase=1;start=ticks;mc.options.renderDistance().set(8);mc.options.hideGui=true;server(mc,()->setup(mc));return;}if(!ready||!mc.level.dimension().equals(MarsSurface.dimension()))return;if(mc.screen!=null){start=ticks;return;}
  if(phase==1&&ticks-start>180){shot(mc,"mars113-sand-edge.png");AroundPlanet.LOGGER.info("MARS_LAYER_CLIENT_SAND_PASS edge={}",sandEdge);phase=2;start=ticks;server(mc,()->{var level=mc.getSingleplayerServer().getLevel(MarsSurface.dimension());var terrain=((MarsChunkGenerator)level.getChunkSource().getGenerator()).terrain();int x=100;double z=terrain.circumference()*.195;int edge=(int)Math.ceil(z-terrain.iceDistance(x,z));var p=terrain.sample(x,edge);iceEdge=new BlockPos(x,p.height(),edge);noon(level,x);look(level,x+25,p.height()+45,edge-35,x,p.height()+22,edge+24);});}
  else if(phase==2&&ticks-start>160){shot(mc,"mars113-ice-front.png");AroundPlanet.LOGGER.info("MARS_LAYER_CLIENT_ICE_FRONT_PASS edge={}",iceEdge);phase=3;start=ticks;server(mc,()->{var level=mc.getSingleplayerServer().getLevel(MarsSurface.dimension());var terrain=((MarsChunkGenerator)level.getChunkSource().getGenerator()).terrain();int x=100,z=iceEdge.getZ()+400;cap=terrain.sample(x,z);column=new BlockPos(x,cap.height(),z);look(level,x+.5,cap.height()+4,z-5,x,cap.height(),z+4);});}
  else if(phase==3&&ticks-start>160){if(!mc.level.hasChunkAt(column))return;int dry=0,water=0;for(int y=cap.rockHeight()+cap.sandDepth()+5;y<=cap.groundHeight()-6;y++){var state=mc.level.getBlockState(new BlockPos(column.getX(),y,column.getZ()));if(state.is(MarsRegistry.DRY_ICE.get()))dry++;if(state.is(Blocks.PACKED_ICE))water++;}if(dry<3||water<dry)throw new AssertionError("Actual client chunk lacks deep dry ice bands: "+dry+"/"+water);shot(mc,"mars113-full-cap.png");AroundPlanet.LOGGER.info("MARS_LAYER_CLIENT_DEEP_ICE_PASS dry={} water={} depth={}",dry,water,cap.iceDepth());phase=4;start=ticks;}
  else if(phase==4&&ticks-start>20){mc.stop();phase=5;}
 }
 private static void setup(Minecraft mc){var level=mc.getSingleplayerServer().getLevel(MarsSurface.dimension());var terrain=((MarsChunkGenerator)level.getChunkSource().getGenerator()).terrain();BlockPos found=null;
  search:for(int z=0;z<3000;z+=4)for(int x=0;x<6000;x+=4){var a=terrain.sample(x,z);if(a.sandDepth()!=0||a.boulderHeight()!=0||a.iceDepth()!=0)continue;var b=terrain.sample(x+1,z);if(b.sandDepth()!=1)continue;var c=terrain.sample(x+24,z);if(c.sandDepth()<5||Math.abs(c.rockHeight()-a.rockHeight())>4)continue;found=new BlockPos(x,a.height(),z);break search;}
  if(found==null)throw new AssertionError("No gradual sand edge found");sandEdge=found;var p=level.getServer().getPlayerList().getPlayers().getFirst();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);noon(level,found.getX());look(level,found.getX()-8,found.getY()+6,found.getZ()-8,found.getX()+12,found.getY()+3,found.getZ()+4);ready=true;
 }
 private static void noon(net.minecraft.server.level.ServerLevel level,int x){var data=SpaceOrbitData.get(level.getServer());var sys=data.system();if(sys==null)throw new AssertionError("No system");var sun=sys.sunlight(CelestialSystem.MARS,SpaceVector.ZERO,level.getGameTime());double wanted=PlanetGeometry.longitude(sun.x(),sun.y())-x/MarsSurface.geometry(sys).radius(),delta=Math.IEEEremainder(wanted-BodyRotation.at(sys,CelestialSystem.MARS,level.getGameTime()).angle(),2*Math.PI);data.system(sys.warp(Math.round(delta/PlanetSpin.OMEGA*20)));}
 private static void look(net.minecraft.server.level.ServerLevel level,double x,double y,double z,double tx,double ty,double tz){level.getChunk(BlockPos.containing(x,y,z));var p=level.getServer().getPlayerList().getPlayers().getFirst();double dx=tx-x,dy=ty-y,dz=tz-z;p.teleportTo(level,x,y,z,Set.of(),(float)Math.toDegrees(Math.atan2(-dx,dz)),(float)-Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz))));}
 private static void server(Minecraft mc,Runnable task){mc.getSingleplayerServer().execute(()->{try{task.run();}catch(Throwable t){failure=t;}});}
 private static void shot(Minecraft mc,String name){net.minecraft.client.Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),m->{});}
}
