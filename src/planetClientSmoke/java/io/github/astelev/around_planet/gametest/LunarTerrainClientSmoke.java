package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.*;
import io.github.astelev.around_planet.moon.*;
import io.github.astelev.around_planet.space.MoonSurface;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Real newly generated lunar chunks, client transfer and GPU captures; never packaged. */
@EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class LunarTerrainClientSmoke {
  private static int ticks,phase,start;
  private static volatile Throwable failure;
  private static volatile boolean ready;
  private static long movedAt;
  @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event){
    var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
    if(mc.screen!=null && (mc.screen.getClass().getName().contains("pondus")||mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen))
      for(var w:mc.screen.children())if(w instanceof net.minecraft.client.gui.components.Button b&&(b.getMessage().getString().equals("Skip")||b.getMessage().getString().contains("I know"))){b.onPress();return;}
    if(failure!=null)throw new AssertionError("Lunar terrain fixture",failure);
    if(++ticks>2400)throw new AssertionError("Lunar terrain timeout phase="+phase);
    if(mc.level==null||mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
    if(phase==0){
      phase=1;start=ticks;mc.options.renderDistance().set(10);mc.options.gamma().set(1.0);mc.options.hideGui=true;
      move(mc,false);return;
    }
    if(phase==1&&ready&&mc.level.dimension().equals(MoonSurface.dimension())&&settled(mc)){
      net.minecraft.client.Screenshot.grab(mc.gameDirectory,"moon89-rough.png",mc.getMainRenderTarget(),m->{});
      phase=2;start=ticks;ready=false;move(mc,true);return;
    }
    if(phase==2&&ready&&settled(mc)){
      net.minecraft.client.Screenshot.grab(mc.gameDirectory,"moon89-flooded.png",mc.getMainRenderTarget(),m->{});
      AroundPlanet.LOGGER.info("LUNAR_TERRAIN_CLIENT_PASS newly generated rough and lava-filled crater captures");phase=3;start=ticks;
    }
    if(phase==3&&ticks-start>30)mc.stop();
  }
  private static void move(Minecraft mc,boolean flooded){mc.getSingleplayerServer().execute(()->{try{
    var server=mc.getSingleplayerServer();var moon=server.getLevel(MoonSurface.dimension());var terrain=((MoonChunkGenerator)moon.getChunkSource().getGenerator()).terrain();
    MoonTerrain.Crater chosen=null;
    outer:for(int z=-6000;z<=6000;z+=600)for(int x=-12000;x<=12000;x+=600)for(var c:terrain.cratersNear(x,z))
      if(c.flooded()==flooded&&c.radius()>180&&c.radius()<420&&Math.abs(c.z())<6000){chosen=c;break outer;}
    if(chosen==null)throw new AssertionError("No crater fixture");
    var p=server.getPlayerList().getPlayers().getFirst();p.setGameMode(GameType.SPECTATOR);p.setNoGravity(true);
    double x=chosen.x(),z=chosen.z()+chosen.radius()*.78;int y=terrain.sample(x,z).height();moon.getChunk((int)x>>4,(int)z>>4);
    moon.setDayTime(6000);moon.setWeatherParameters(6000,0,false,false);
    p.teleportTo(moon,x,y+65,z,java.util.Set.of(),180,30);
    AroundPlanet.LOGGER.info("LUNAR_TERRAIN_CAPTURE flooded={} crater={} eye=({}, {}, {})",flooded,chosen,x,y+65,z);movedAt=System.nanoTime();ready=true;
  }catch(Throwable t){failure=t;}});}
  private static boolean settled(Minecraft mc){return ticks-start>300&&System.nanoTime()-movedAt>30_000_000_000L&&mc.level.getChunkSource().getLoadedChunksCount()>100;}
}
