package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.gas.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import com.mojang.blaze3d.vertex.PoseStack;

public final class PressureTankRenderer extends com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer<PressureTankBlockEntity>{
 public PressureTankRenderer(BlockEntityRendererProvider.Context c){super(c);}
 protected void renderSafe(PressureTankBlockEntity be,float dt,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
   if(be.getBlockState().getValue(PressureTankBlock.TOP)){pose.pushPose();pose.translate(0,.751,0);pose.scale(1,.25f,1);renderRotatingKineticBlock(be,shaft(Direction.Axis.Y),pose,buffers.getBuffer(RenderType.solid()),light);pose.popPose();}
   if(!be.isController())return;
   double width=be.getWidth(),height=be.getHeight();double y=.125+(height-.375)*be.renderFraction(dt);
   // One continuous vessel rather than opaque caps/posts between every merged cell.
   block(Blocks.COPPER_BLOCK.defaultBlockState(),pose,buffers,light,overlay,0,0,0,width,.125,width);
   block(Blocks.COPPER_BLOCK.defaultBlockState(),pose,buffers,light,overlay,0,height-.125,0,width,.125,width);
   block(Blocks.GLASS.defaultBlockState(),pose,buffers,light,overlay,.0625,.125,.0625,width-.125,height-.25,width-.125);
   for(double x:new double[]{0,width-.125})for(double z:new double[]{0,width-.125})block(Blocks.COPPER_BLOCK.defaultBlockState(),pose,buffers,light,overlay,x,.125,z,.125,height-.25,.125);
   pose.pushPose();pose.translate(.0625,y,.0625);pose.scale((float)(width-.125),.125f,(float)(width-.125));Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Blocks.IRON_BLOCK.defaultBlockState(),pose,buffers,light,overlay);pose.popPose();
   pose.pushPose();pose.translate(width/2-.0625,y+.125,width/2-.0625);pose.scale(.125f,(float)Math.max(.001,height-y-.125),.125f);Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Blocks.IRON_BLOCK.defaultBlockState(),pose,buffers,light,overlay);pose.popPose();
   if(!be.tank.isEmpty())fluid(be,pose,buffers,light,overlay,.125,.125,.125,width-.125,y,width-.125);
 }
 private static void block(net.minecraft.world.level.block.state.BlockState state,PoseStack pose,MultiBufferSource buffers,int light,int overlay,double x,double y,double z,double sx,double sy,double sz){pose.pushPose();pose.translate(x,y,z);pose.scale((float)sx,(float)sy,(float)sz);Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state,pose,buffers,light,overlay);pose.popPose();}
 private static void fluid(PressureTankBlockEntity be,PoseStack p,MultiBufferSource buffers,int light,int overlay,double x0,double y0,double z0,double x1,double y1,double z1){
   var f=be.tank.getFluid();var ext=net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.of(f.getFluidType());var texture=ext.getStillTexture(f);if(texture==null)return;
   var sprite=Minecraft.getInstance().getTextureAtlas(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS).apply(texture);int tint=ext.getTintColor(f);int color=0x50000000|(tint&0xffffff);var out=buffers.getBuffer(RenderType.entityTranslucent(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS));var matrix=p.last();
   float[][][] faces={{{(float)x0,(float)y0,(float)z0},{(float)x1,(float)y0,(float)z0},{(float)x1,(float)y1,(float)z0},{(float)x0,(float)y1,(float)z0}},{{(float)x1,(float)y0,(float)z1},{(float)x0,(float)y0,(float)z1},{(float)x0,(float)y1,(float)z1},{(float)x1,(float)y1,(float)z1}},{{(float)x0,(float)y0,(float)z1},{(float)x0,(float)y0,(float)z0},{(float)x0,(float)y1,(float)z0},{(float)x0,(float)y1,(float)z1}},{{(float)x1,(float)y0,(float)z0},{(float)x1,(float)y0,(float)z1},{(float)x1,(float)y1,(float)z1},{(float)x1,(float)y1,(float)z0}}};
   for(var face:faces)for(int i=0;i<4;i++){var v=face[i];out.addVertex(matrix.pose(),v[0],v[1],v[2]).setColor(color).setUv(i==0||i==3?sprite.getU0():sprite.getU1(),i<2?sprite.getV1():sprite.getV0()).setOverlay(overlay).setLight(light).setNormal(matrix,0,1,0);}
 }
}
