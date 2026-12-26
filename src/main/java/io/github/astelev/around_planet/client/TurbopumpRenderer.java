package io.github.astelev.around_planet.client;
import io.github.astelev.around_planet.turbopump.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
public final class TurbopumpRenderer extends com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer<TurbopumpBlockEntity> {
 public TurbopumpRenderer(BlockEntityRendererProvider.Context c){super(c);}

 @Override protected void renderSafe(TurbopumpBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){renderRotatingKineticBlock(be,shaft(TurbopumpBlock.shaft(be.getBlockState()).getAxis()),pose,buffers.getBuffer(RenderType.solid()),light);
  var side=TurbopumpBlock.shaft(be.getBlockState());
  pose.pushPose();pose.translate(.5+side.getStepX()*.46,.5+side.getStepY()*.46,.5+side.getStepZ()*.46);pose.scale(.7f,.7f,.7f);pose.translate(-.5,-.5,-.5);
  var cog=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:cogwheel")).defaultBlockState().setValue(BlockStateProperties.AXIS,side.getAxis());
  renderRotatingKineticBlock(be,cog,pose,buffers.getBuffer(RenderType.solid()),light);pose.popPose();
 }
}
