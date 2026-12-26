package io.github.astelev.around_planet.gametest;

import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.*;
import dev.nonamecrackers2.simpleclouds.client.dh.SimpleCloudsDhCompatHandler;
import dev.nonamecrackers2.simpleclouds.client.dh.event.*;
import dev.nonamecrackers2.simpleclouds.client.renderer.SimpleCloudsRenderer;
import dev.nonamecrackers2.simpleclouds.client.renderer.pipeline.CloudsRenderPipeline;
import io.github.astelev.around_planet.*;
import io.github.astelev.around_planet.compat.CloudDhRenderGuard;
import io.github.astelev.around_planet.space.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = "around_planet", value = net.neoforged.api.distmarker.Dist.CLIENT)
public final class CloudDhClientSmoke {
  private static int ticks, phase, start;
  private static volatile Throwable failure;

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
    var mc = Minecraft.getInstance();
    mc.options.pauseOnLostFocus = false;
    if (mc.screen != null
        && mc.screen.getClass().getName().contains("pondus")
        && mc.screen.getClass().getSimpleName().contains("Import")) {
      for (var w : mc.screen.children())
        if (w instanceof net.minecraft.client.gui.components.Button b
            && b.getMessage().getString().equals("Skip")) {
          b.onPress();
          return;
        }
    }
    if (mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen) {
      for (var w : mc.screen.children())
        if (w instanceof net.minecraft.client.gui.components.Button b
            && b.getMessage().getString().contains("I know")) {
          b.onPress();
          return;
        }
    }
    if (++ticks > 3000) throw new AssertionError("Cloud DH timeout phase=" + phase);
    if (failure != null) throw new AssertionError("Cloud DH fixture", failure);
    if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null || ticks < 100)
      return;
    try {
      if (phase == 0) {
        phase = 1;
        start = ticks;
        mc.options.renderDistance().set(3);
        mc.getSingleplayerServer()
            .execute(
                () -> {
                  try {
                    var p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                    p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    p.getAbilities().flying = true;
                    p.setNoGravity(true);
                    p.onUpdateAbilities();
                    p.teleportTo(mc.getSingleplayerServer().overworld(), 32, 220, 32, 0, 0);
                  } catch (Throwable t) {
                    failure = t;
                  }
                });
        return;
      }
      if (phase == 1
          && ticks - start > 80
          && SimpleCloudsRenderer.getOptionalInstance().isPresent()) {
        checkEarth(mc);
        phase = 2;
        start = ticks;
        mc.getSingleplayerServer()
            .execute(
                () -> {
                  try {
                    var moon = mc.getSingleplayerServer().getLevel(MoonSurface.dimension());
                    mc.getSingleplayerServer()
                        .getPlayerList()
                        .getPlayers()
                        .getFirst()
                        .teleportTo(moon, 0, 450, 0, 0, 0);
                  } catch (Throwable t) {
                    failure = t;
                  }
                });
        return;
      }
      if (phase == 2
          && mc.level.dimension().equals(MoonSurface.dimension())
          && ticks - start > 100) {
        checkMoon(mc);
        phase = 3;
        start = ticks;
        return;
      }
      if (phase == 3 && ticks - start > 80) {
        AroundPlanet.LOGGER.info(
            "CLOUD_DH_CLIENT_PASS nullPipelineReplay=1000 validEarthCallbacks=true"
                + " spaceCallbacksSkipped=true moonCallbacksSkipped=true DHEventUncancelled=true"
                + " skipped={} allowed={}",
            CloudDhRenderGuard.skipped,
            CloudDhRenderGuard.allowed);
        net.minecraft.client.Screenshot.grab(
            mc.gameDirectory, "cloud-dh78-moon.png", mc.getMainRenderTarget(), m -> {});
        mc.stop();
        phase = 4;
      }
    } catch (Throwable t) {
      throw new AssertionError("Cloud DH phase=" + phase, t);
    }
  }

  private static java.lang.reflect.Field pipeline() throws Exception {
    var f = SimpleCloudsRenderer.class.getDeclaredField("renderPipelineThisPass");
    f.setAccessible(true);
    return f;
  }

  private static void callbacks(DhApiRenderParam value) {
    var event = new DhApiCancelableEventParam<DhApiRenderParam>(value);
    new SimpleCloudsBeforeDhRenderHandler().beforeRender(event);
    if (event.isEventCanceled()) throw new AssertionError("Cloud guard cancelled DH terrain event");
    SimpleCloudsDhCompatHandler._markPassComplete(false);
    new SimpleCloudsAfterDhRenderHandler().afterRender(new DhApiEventParam<Void>(null));
  }

  @SuppressWarnings("unchecked")
  private static void checkEarth(Minecraft mc) throws Exception {
    var renderer = SimpleCloudsRenderer.getInstance();
    var field = pipeline();
    var old = field.get(renderer);
    var fbo = SimpleCloudsDhCompatHandler.class.getDeclaredField("dhFramebufferId");
    fbo.setAccessible(true);
    int oldFbo = fbo.getInt(null);
    int[] calls = {0};
    var views = SpaceCells.class.getDeclaredField("VIEWS");
    views.setAccessible(true);
    var oldView =
        List.copyOf(
            ((Map<net.minecraft.world.level.Level, List<SpaceCells.Cell>>) views.get(null))
                .getOrDefault(mc.level, List.of()));
    try {
      field.set(renderer, null);
      try {
        renderer.getRenderPipeline();
        throw new AssertionError("Missing-pipeline reproducer did not match user trace");
      } catch (NullPointerException expected) {
        if (!"Pipeline not determined".equals(expected.getMessage())) throw expected;
      }
      for (int i = 0; i < 500; i++) callbacks(null);
      var proxy =
          (CloudsRenderPipeline)
              java.lang.reflect.Proxy.newProxyInstance(
                  CloudsRenderPipeline.class.getClassLoader(),
                  new Class[] {CloudsRenderPipeline.class},
                  (p, m, a) -> {
                    if (m.getName().equals("beforeDistantHorizonsApplyShader")
                        || m.getName().equals("afterDistantHorizonsRender")) calls[0]++;
                    return null;
                  });
      field.set(renderer, proxy);
      fbo.setInt(null, 1);
      callbacks(new DhApiRenderParam());
      if (calls[0] != 2)
        throw new AssertionError("Valid Earth cloud pipeline was suppressed: " + calls[0]);
      var p = mc.player;
      var oldPosition = p.position();
      p.setPos(p.getX(), 6144, p.getZ());
      try {
        SpaceCells.view(
            mc.level,
            List.of(
                new SpaceCells.Cell(
                    UUID.randomUUID(),
                    0,
                    p.getX(),
                    p.getY(),
                    p.getZ(),
                    0,
                    2000,
                    0,
                    List.of(UUID.randomUUID()))));
        callbacks(null);
        if (calls[0] != 2) throw new AssertionError("Space invoked stale clouds");
      } finally {
        p.setPos(oldPosition.x, oldPosition.y, oldPosition.z);
      }
    } finally {
      SpaceCells.view(mc.level, oldView);
      field.set(renderer, old);
      fbo.setInt(null, oldFbo);
    }
  }

  private static void checkMoon(Minecraft mc) throws Exception {
    var renderer = SimpleCloudsRenderer.getInstance();
    var field = pipeline();
    var old = field.get(renderer);
    try {
      field.set(renderer, null);
      for (int i = 0; i < 500; i++) callbacks(null);
    } finally {
      field.set(renderer, old);
    }
  }
}
