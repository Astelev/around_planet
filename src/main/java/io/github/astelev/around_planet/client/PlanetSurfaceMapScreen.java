package io.github.astelev.around_planet.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.astelev.around_planet.space.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Atlas fallback when Xaero is absent. Read-only equirectangular chart of the chosen body. */
public final class PlanetSurfaceMapScreen extends Screen {
  private final Screen parent;
  private final SurfaceMapTarget target;
  private DynamicTexture texture;
  private ResourceLocation id;
  private long revision = Long.MIN_VALUE;
  private double centerX, centerZ, zoom = 1;

  public PlanetSurfaceMapScreen(Screen parent, SurfaceMapTarget target) {
    super(Component.translatable("around_planet.map.surface_title", target.name()));
    this.parent = parent;
    this.target = target;
    centerX = 0;
    centerZ = 0;
  }

  @Override
  public void renderBackground(GuiGraphics graphics, int x, int y, float partial) {}

  @Override
  protected void init() {
    addRenderableWidget(
        Button.builder(Component.translatable("gui.back"), b -> onClose())
            .bounds(width - 78, 8, 70, 20)
            .build());
    addRenderableWidget(
        Button.builder(
                Component.translatable("around_planet.map.surface_focus"),
                b -> {
                  centerX = target.focus().x();
                  centerZ = target.focus().z();
                  zoom = 4;
                })
            .bounds(width - 205, 8, 120, 20)
            .build());
  }

  private double scale() {
    return Math.min(
            (width - 24) / (target.planet().halfX() * 2),
            (height - 90) / (target.planet().halfZ() * 2))
        * zoom;
  }

  private void image() {
    boolean mars=CelestialSystem.MARS.equals(target.primary());boolean moon = CelestialSystem.MOON.equals(target.primary());
    long next = mars?MarsAtlasTexture.revision:moon ? MoonAtlasTexture.revision : PlanetAtlasTexture.revision;
    if (next == revision && texture != null) return;
    if (texture == null) {
      texture = new DynamicTexture(new NativeImage(512, 256, true));
      id = minecraft.getTextureManager().register("around_planet_surface_map", texture);
    }
    var pixels = texture.getPixels();
    for (int y = 0; y < 256; y++)
      for (int x = 0; x < 512; x++) {
        var p =
            target
                .planet()
                .position(
                    (x + .5) / 512 * target.planet().halfX() * 2 - target.planet().halfX(),
                    0,
                    (y + .5) / 256 * target.planet().halfZ() * 2 - target.planet().halfZ());
        p = p.scale(1 / p.length());
        int rgb =
            mars ? (MarsAtlasTexture.ready()?MarsAtlasTexture.sample(p.x(),p.y(),p.z()):0xb9764b):moon
                ? (MoonAtlasTexture.ready()
                    ? MoonAtlasTexture.sample(p.x(), p.y(), p.z())
                    : 0x777777)
                : (PlanetAtlasTexture.ready()
                    ? PlanetAtlasTexture.sample(p.x(), p.y(), p.z())
                    : SphereGrid.color(p.x(), p.y(), p.z(), 1));
        pixels.setPixelRGBA(
            x, y, 0xff000000 | (rgb & 255) << 16 | (rgb & 0xff00) | (rgb >> 16 & 255));
      }
    texture.upload();
    revision = next;
  }

  @Override
  public void render(GuiGraphics g, int mx, int my, float partial) {
    g.fill(0, 0, width, height, 0xff08111f);
    image();
    g.drawString(font, title, 12, 13, 0xffe8f3ff);
    double s = scale(), cx = width / 2.0, cy = (height + 22) / 2.0;
    int x = (int) (cx + (-target.planet().halfX() - centerX) * s),
        y = (int) (cy + (-target.planet().halfZ() - centerZ) * s),
        w = (int) (target.planet().halfX() * 2 * s),
        h = (int) (target.planet().halfZ() * 2 * s);
    g.enableScissor(8, 36, width - 8, height - 38);
    g.blit(id, x, y, w, h, 0, 0, 512, 256, 512, 256);
    if (target.entry() != null) {
      var p = target.entry().surface();
      int px = (int) (cx + (p.x() - centerX) * s), py = (int) (cy + (p.z() - centerZ) * s);
      drawPin(g, px, py);
      if (Math.hypot(mx - px, my - py) <= 10)
        g.renderComponentTooltip(
            font,
            java.util.List.of(
                Component.translatable("around_planet.map.surface_entry"), target.coordinates()),
            mx,
            my);
    }
    g.disableScissor();
    g.drawString(font, target.coordinates(), 12, height - 30, 0xff70f1dd);
    g.drawString(
        font,
        Component.translatable("around_planet.map.surface_controls"),
        12,
        height - 16,
        0xffa9bfd4);
    super.render(g, mx, my, partial);
  }

  public static void drawPin(GuiGraphics g, int x, int y) {
    g.fill(x - 6, y - 1, x + 7, y + 2, 0xff07101c);
    g.fill(x - 1, y - 6, x + 2, y + 7, 0xff07101c);
    g.fill(x - 5, y, x + 6, y + 1, 0xff70f1dd);
    g.fill(x, y - 5, x + 1, y + 6, 0xff70f1dd);
    g.fill(x - 2, y - 2, x + 3, y + 3, 0xff70f1dd);
    g.fill(x - 1, y - 1, x + 2, y + 2, 0xffffffff);
  }

  @Override
  public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
    if (button == 0 || button == 1) {
      centerX -= dx / scale();
      centerZ -= dy / scale();
      return true;
    }
    return super.mouseDragged(x, y, button, dx, dy);
  }

  @Override
  public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
    zoom = Math.clamp(zoom * Math.pow(1.2, vertical), .5, 64);
    return true;
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  @Override
  public void onClose() {
    minecraft.setScreen(parent);
  }

  @Override
  public void removed() {
    if (id != null) minecraft.getTextureManager().release(id);
    id = null;
    texture = null;
    super.removed();
  }
}
