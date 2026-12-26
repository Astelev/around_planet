package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.space.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

/** One world render scope; HUD and hand rendering never inherit the curvature uniforms. */
public final class SurfaceRenderState {
  public static final Matrix4f view = new Matrix4f(),
      inverseView = new Matrix4f(),
      viewProjection = new Matrix4f(),
      inverseViewProjection = new Matrix4f();
  private static int fallbackDepth;
  private static boolean frame, sky, frameEnabled;
  private static double frameRadius;
  public static long curvedDraws, dhDraws, skyFrames, fallbackDraws;

  public static void enter(Matrix4f view, Matrix4f projection) {
    frameEnabled = baseEnabled();
    frameRadius = frameEnabled && PlanetConfig.SURFACE_CURVE.getAsBoolean() ? surfaceRadius() : 0;
    frame = true;
    sky = false;
    SurfaceRenderState.view.set(view);
    inverseView.set(view).invert();
    viewProjection.set(projection).mul(view);
    inverseViewProjection.set(viewProjection).invert();
  }

  public static void exit() {
    frame = false;
    sky = false;
  }

  public static void sky(boolean value) {
    sky = value;
  }

  public static boolean enabled() {
    return frame ? frameEnabled : baseEnabled();
  }

  public static boolean earthSkyEnabled() {
    var mc = Minecraft.getInstance();
    return mc.level != null && mc.level.dimension().equals(Level.OVERWORLD) && enabled();
  }

  private static boolean baseEnabled() {
    var mc = Minecraft.getInstance();
    return mc.level != null
        && mc.player != null
        && (mc.level.dimension().equals(Level.OVERWORLD)
            || mc.level.dimension().equals(MoonSurface.dimension())||mc.level.dimension().equals(MarsSurface.dimension()))
        && PlanetConfig.SPEC.isLoaded()
        && PlanetConfig.ENABLED.getAsBoolean()
        && !SpaceRenderView.active()
        && !shaderPack();
  }

  private static boolean shaderPack() {
    try {
      if (!net.neoforged.fml.ModList.get().isLoaded("iris")) return false;
      var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
      return (Boolean)
          api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null));
    } catch (ReflectiveOperationException e) {
      return true;
    }
  }

  private static double surfaceRadius() {
    var scale = new PlanetScale(PlanetConfig.PLANET_SIZE.get());
    if(Minecraft.getInstance().level.dimension().equals(MarsSurface.dimension()))return MarsScale.fromEarthCircumference(PlanetConfig.PLANET_SIZE.get()).radius();
    return Minecraft.getInstance().level.dimension().equals(MoonSurface.dimension())
        ? MoonScale.fromEarthCircumference(PlanetConfig.PLANET_SIZE.get()).radius()
        : scale.radius();
  }

  public static double radius() {
    return frame && !sky ? frameRadius : 0;
  }

  public static void enterFallback() {
    fallbackDepth++;
  }

  public static void exitFallback() {
    fallbackDepth--;
  }

  public static double terrainRadius() {
    return !sky && enabled() && PlanetConfig.SURFACE_CURVE.getAsBoolean() ? surfaceRadius() : 0;
  }

  public static double fallbackRadius() {
    return fallbackDepth > 0 ? terrainRadius() : radius();
  }

  public static double darkness(double y) {
    return SurfaceVisualMath.darkness(
        y,
        PlanetConfig.SKY_DARKEN.getAsInt(),
        Math.max(PlanetConfig.SKY_DARKEN.getAsInt() + 1, PlanetConfig.SPACE_ENTRY.getAsInt()));
  }

  private SurfaceRenderState() {}
}
