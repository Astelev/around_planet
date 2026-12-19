package io.github.astelev.around_planet.client;
import com.mojang.blaze3d.vertex.*;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
/** Warm dusty horizon; celestial bodies themselves use the shared orbital ephemeris. */
final class MarsSkyBackdrop {
 static void render(Matrix4f view,Matrix4f projection,double sun){double day=Math.clamp(sun*2+.2,.015,1);var b=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);int color=0xff000000|((int)(168*day)<<16)|((int)(112*day)<<8)|(int)(83*day);float s=90;
  float[][] points={{-s,-s,-s},{s,-s,-s},{s,s,-s},{-s,s,-s},{-s,-s,s},{s,-s,s},{s,s,s},{-s,s,s}};
  for(int[] face:new int[][]{{0,1,2,3},{4,7,6,5},{0,4,5,1},{3,2,6,7},{0,3,7,4},{1,5,6,2}})for(int i:face){var p=points[i];b.addVertex(p[0],p[1],p[2]).setColor(color);}
  RenderSystem.setShader(GameRenderer::getPositionColorShader);var mesh=b.buildOrThrow();var shader=GameRenderer.getPositionColorShader();shader.MODEL_VIEW_MATRIX.set(view);shader.PROJECTION_MATRIX.set(projection);shader.apply();BufferUploader.draw(mesh);shader.clear();
 }
}
