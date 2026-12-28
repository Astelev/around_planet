package io.github.astelev.around_planet.gametest;
import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.space.*;
import io.github.astelev.around_planet.mars.*;
import io.github.astelev.around_planet.intake.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import java.util.*;
@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class MarsTerrainClientSmoke {
 private static volatile Throwable failure;private static volatile boolean ready;private static volatile BlockPos canyon,source;private static int ticks,phase,start;
 @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  if(mc.screen!=null&&(mc.screen.getClass().getName().contains("pondus")||mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen))for(var w:mc.screen.children())if(w instanceof Button b&&(b.getMessage().getString().equals("Skip")||b.getMessage().getString().contains("I know"))){b.onPress();return;}
  if(failure!=null)throw new AssertionError("Mars terrain fixture",failure);if(++ticks>3000)throw new AssertionError("Mars terrain timeout phase="+phase);if(mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
  if(phase==0){phase=1;start=ticks;mc.options.renderDistance().set(8);server(mc,()->setup(mc));return;}if(!ready||!mc.level.dimension().equals(MarsSurface.dimension()))return;
  if(phase==1&&ticks-start>180){var state=mc.level.getBlockState(source);if(state.canOcclude()||Block.isShapeFullBlock(state.getShape(mc.level,source)))throw new AssertionError("Intake culling flags wrong on client");shot(mc,"mars112-intake-neighbors.png");AroundPlanet.LOGGER.info("MARS_TERRAIN_CLIENT_INTAKE_PASS nonOccluding=true fittedShape=true");phase=2;start=ticks;mc.options.hideGui=true;server(mc,()->{var level=mc.getSingleplayerServer().getLevel(MarsSurface.dimension());look(level,canyon.getX()+30,canyon.getY()+50,canyon.getZ()-45,canyon.getX(),canyon.getY()+5,canyon.getZ()+15);});}
  else if(phase==2&&ticks-start>140){shot(mc,"mars112-canyon.png");AroundPlanet.LOGGER.info("MARS_TERRAIN_CLIENT_CANYON_PASS center={}",canyon);phase=3;start=ticks;server(mc,()->{var level=mc.getSingleplayerServer().getLevel(MarsSurface.dimension());var terrain=((MarsChunkGenerator)level.getChunkSource().getGenerator()).terrain();int z=(int)(terrain.circumference()*.23),y=terrain.sample(0,z).height();noon(level,0);look(level,0,y+65,z-60,0,y,z);});}
  else if(phase==3&&ticks-start>160){shot(mc,"mars112-polar-cap.png");AroundPlanet.LOGGER.info("MARS_TERRAIN_CLIENT_POLAR_PASS");phase=4;start=ticks;}
  else if(phase==4&&ticks-start>20){mc.stop();phase=5;}
 }
 private static void setup(Minecraft mc){var level=mc.getSingleplayerServer().getLevel(MarsSurface.dimension());var terrain=((MarsChunkGenerator)level.getChunkSource().getGenerator()).terrain();BlockPos found=null;
  search:for(int z=0;z<6000;z+=16)for(int x=0;x<6000;x+=16){var p=terrain.sample(x,z);if(!p.canyonFloor()||p.rockHeight()<58||p.rockHeight()>90)continue;int wall=Math.max(Math.max(terrain.sample(x+80,z).groundHeight(),terrain.sample(x-80,z).groundHeight()),Math.max(terrain.sample(x,z+80).groundHeight(),terrain.sample(x,z-80).groundHeight()));if(wall-p.groundHeight()>18&&wall-p.groundHeight()<42){found=new BlockPos(x,p.height(),z);break search;}}
  if(found==null)throw new AssertionError("No moderate dry river found");canyon=found;source=canyon.above(3);noon(level,canyon.getX());
  for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++)level.setBlockAndUpdate(source.offset(dx,-1,dz),MarsRegistry.STONE.get().defaultBlockState());level.setBlockAndUpdate(source.east(),MarsRegistry.STONE.get().defaultBlockState());level.setBlockAndUpdate(source.south(),Blocks.IRON_BLOCK.defaultBlockState());level.setBlockAndUpdate(source,AtmosphericIntakeRegistry.BLOCK.get().defaultBlockState());
  var player=level.getServer().getPlayerList().getPlayers().getFirst();player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.setNoGravity(true);player.getAbilities().flying=true;player.onUpdateAbilities();player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);look(level,source.getX()+3.5,source.getY()+2,source.getZ()-3.5,source.getX()+.5,source.getY()+.5,source.getZ()+.5);ready=true;
 }
 private static void noon(net.minecraft.server.level.ServerLevel level,int x){var data=SpaceOrbitData.get(level.getServer());var sys=data.system();if(sys==null)throw new AssertionError("No celestial system");var sun=sys.sunlight(CelestialSystem.MARS,SpaceVector.ZERO,level.getGameTime());double wanted=PlanetGeometry.longitude(sun.x(),sun.y())-x/MarsSurface.geometry(sys).radius(),delta=Math.IEEEremainder(wanted-BodyRotation.at(sys,CelestialSystem.MARS,level.getGameTime()).angle(),2*Math.PI);data.system(sys.warp(Math.round(delta/PlanetSpin.OMEGA*20)));}
 private static void look(net.minecraft.server.level.ServerLevel level,double x,double y,double z,double tx,double ty,double tz){level.getChunk(BlockPos.containing(x,y,z));var p=level.getServer().getPlayerList().getPlayers().getFirst();double dx=tx-x,dy=ty-y,dz=tz-z;p.teleportTo(level,x,y,z,Set.of(),(float)Math.toDegrees(Math.atan2(-dx,dz)),(float)-Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz))));}
 private static void server(Minecraft mc,Runnable task){mc.getSingleplayerServer().execute(()->{try{task.run();}catch(Throwable t){failure=t;}});}
 private static void shot(Minecraft mc,String name){net.minecraft.client.Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),m->{});}
}
