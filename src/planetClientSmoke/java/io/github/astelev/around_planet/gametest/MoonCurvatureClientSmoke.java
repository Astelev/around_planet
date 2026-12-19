package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.*;
import io.github.astelev.around_planet.client.SurfaceRenderState;
import io.github.astelev.around_planet.space.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(modid = "around_planet", value = net.neoforged.api.distmarker.Dist.CLIENT)
public final class MoonCurvatureClientSmoke {
  private static int ticks, phase, start;
  private static long draws, dh;
  private static volatile Throwable failure;

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
    var mc = Minecraft.getInstance();
    mc.options.pauseOnLostFocus = false;
    if (mc.screen != null
        && mc.screen.getClass().getName().contains("pondus")
        && mc.screen.getClass().getSimpleName().contains("Import"))
      for (var w : mc.screen.children())
        if (w instanceof net.minecraft.client.gui.components.Button b
            && b.getMessage().getString().equals("Skip")) {
          b.onPress();
          return;
        }
    if (mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen)
      for (var w : mc.screen.children())
        if (w instanceof net.minecraft.client.gui.components.Button b
            && b.getMessage().getString().contains("I know")) {
          b.onPress();
          return;
        }
    if (++ticks > 2400) throw new AssertionError("Moon curvature timeout phase=" + phase);
    if (failure != null) throw new AssertionError("Moon curvature fixture", failure);
    if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null || ticks < 100)
      return;
    if (phase == 0) {
      phase = 1;
      start = ticks;
      mc.options.renderDistance().set(5);
      server(
          mc,
          () -> {
            PlanetConfig.ENABLED.set(true);
            PlanetConfig.SURFACE_CURVE.set(true);
            var p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            p.setNoGravity(true);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(mc.getSingleplayerServer().overworld(), 32, 200, 32, 0, 10);
          });
      return;
    }
    if (phase == 1 && mc.level.dimension().equals(Level.OVERWORLD) && ticks - start > 80) {
      check(new PlanetScale(PlanetConfig.PLANET_SIZE.get()).radius(), true);
      phase = 2;
      start = ticks;
      draws = SurfaceRenderState.curvedDraws;
      dh = SurfaceRenderState.dhDraws;
      server(
          mc,
          () -> {
            var moon = mc.getSingleplayerServer().getLevel(MoonSurface.dimension());
            moon.getChunk(0, 0);
            mc.getSingleplayerServer()
                .getPlayerList()
                .getPlayers()
                .getFirst()
                .teleportTo(moon, 0, 200, 0, 0, 10);
          });
      return;
    }
    if (phase == 2 && mc.level.dimension().equals(MoonSurface.dimension()) && ticks - start > 160) {
      check(MoonScale.fromEarthCircumference(PlanetConfig.PLANET_SIZE.get()).radius(), false);
      if (SurfaceRenderState.curvedDraws <= draws)
        throw new AssertionError("No curved lunar world draws");
      if (SurfaceRenderState.dhDraws <= dh)
        throw new AssertionError("DH did not use lunar curvature");
      net.minecraft.client.Screenshot.grab(
          mc.gameDirectory, "moon79-curvature.png", mc.getMainRenderTarget(), m -> {});
      AroundPlanet.LOGGER.info(
          "MOON_CURVATURE_CLIENT_PASS EarthAndMoonRadii=true skyUncurved=true"
              + " earthAtmosphereExcluded=true worldDraws={} dhDraws={}",
          SurfaceRenderState.curvedDraws - draws,
          SurfaceRenderState.dhDraws - dh);
      mc.stop();
      phase = 3;
    }
  }

  private static void check(double expected, boolean earth) {
    SurfaceRenderState.enter(new Matrix4f(), new Matrix4f());
    try {
      if (Math.abs(SurfaceRenderState.radius() - expected) > 1e-6
          || Math.abs(SurfaceRenderState.terrainRadius() - expected) > 1e-6)
        throw new AssertionError(
            "Wrong dimension curvature radius: "
                + SurfaceRenderState.radius()
                + " expected "
                + expected);
      if (SurfaceRenderState.earthSkyEnabled() != earth)
        throw new AssertionError("Earth atmosphere enabled on Moon");
      SurfaceRenderState.sky(true);
      if (SurfaceRenderState.radius() != 0 || SurfaceRenderState.terrainRadius() != 0)
        throw new AssertionError("Sky inherited world curvature");
    } finally {
      SurfaceRenderState.exit();
    }
  }

  private static void server(Minecraft mc, Runnable action) {
    mc.getSingleplayerServer()
        .execute(
            () -> {
              try {
                action.run();
              } catch (Throwable ex) {
                failure = ex;
              }
            });
  }
}
