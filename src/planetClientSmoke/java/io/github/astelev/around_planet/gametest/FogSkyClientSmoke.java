package io.github.astelev.around_planet.gametest;
import net.minecraft.client.Minecraft;
import io.github.astelev.around_planet.client.*;
@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class FogSkyClientSmoke {
  private static int ticks,phase,start;private static volatile Throwable failure;
  @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){
    if(!Boolean.getBoolean("around_planet.fogSkySmoke"))return;
    if(Boolean.getBoolean("around_planet.standingLaunchSmoke")&&!StandingLaunchClientSmoke.complete)return;
    var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;ticks++;
    if(failure!=null)throw new AssertionError(failure);if(ticks>2500)throw new AssertionError("Fog sky timeout");
    if(mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen)for(var w:mc.screen.children())if(w instanceof net.minecraft.client.gui.components.Button b&&b.getMessage().getString().contains("I know")){b.onPress();return;}
    if(mc.level==null||mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
    if(phase==0){phase=1;start=ticks;
      try {
        var fog=Class.forName("net.aste.aeroworks.client.CloudFogConfig");String[] keys={"DENSITY_OFFSET","EDGE_DENSITY_MARGIN","TRANSITION_TICKS"};double[] values={1,1,0};
        for(int i=0;i<keys.length;i++)((net.neoforged.neoforge.common.ModConfigSpec.DoubleValue)fog.getField(keys[i]).get(null)).set(values[i]);
        var config=Class.forName("dev.nonamecrackers2.simpleclouds.common.config.SimpleCloudsConfig");var single=Class.forName("dev.nonamecrackers2.simpleclouds.api.common.cloud.CloudMode").getField("SINGLE").get(null);
        for(String side:new String[]{"CLIENT","SERVER"}){var cfg=config.getField(side).get(null);for(String name:new String[]{"cloudMode","singleModeCloudType"})((net.neoforged.neoforge.common.ModConfigSpec.ConfigValue)cfg.getClass().getField(name).get(cfg)).set(name.equals("cloudMode")?single:"simpleclouds:nimbostratus");}
      }catch(Exception x){throw new AssertionError(x);}
      mc.options.hideGui=true;mc.getSingleplayerServer().execute(()->{try{SolarClientSmoke.setup(mc);var l=mc.getSingleplayerServer().overworld();l.setDayTime(18000);var p=l.players().getFirst();p.teleportTo(l,2.5,638.38,5,java.util.Set.of(),180,-60);}catch(Throwable x){failure=x;}});return;
    }
    if(phase==1&&ticks-start>140){
      if(AeroFogBridge.legacySkyStrength()<.99)return;
      if(!AeroFogBridge.hasWorldFog())throw new AssertionError("World post-fog API not present in fixture");
      if(SurfaceRenderState.skyFrames<20)throw new AssertionError("Custom sky was not rendered");
      try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){
        for(int dx:new int[]{-100,0,100}){int c=image.getPixelRGBA(image.getWidth()/2+dx,image.getHeight()/4);int r=c&255,g=c>>8&255,b=c>>16&255;if(Math.abs(r-g)>4||Math.abs(g-b)>4)throw new AssertionError("Custom sky visible through full immersion: "+r+","+g+","+b);}
      }
      io.github.astelev.around_planet.AroundPlanet.LOGGER.info("FOG_SKY_CLIENT_PASS custom sky, sun/moon/stars obscured in dense AeroWorks fog with world API present");phase=2;mc.stop();
    }
  }
}
