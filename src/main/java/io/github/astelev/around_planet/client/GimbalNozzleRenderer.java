package io.github.astelev.around_planet.client;
import io.github.astelev.around_planet.propulsion.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT,bus=net.neoforged.fml.common.EventBusSubscriber.Bus.MOD)
public final class GimbalNozzleRenderer {
 private static final ModelResourceLocation MODEL=ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("around_planet","block/gimballed_rocket_engine_bell"));
 @SubscribeEvent public static void register(net.neoforged.neoforge.client.event.ModelEvent.RegisterAdditional e){e.register(MODEL);}
 public static void rotate(PropulsionBlockEntity be,PoseStack p){var v=be.gimbalDirection();p.translate(0,GimbalMath.PIVOT,0);p.mulPose(new org.joml.Quaternionf().rotationTo(new org.joml.Vector3f(0,1,0),new org.joml.Vector3f((float)v.x(),(float)v.y(),(float)v.z())));p.translate(0,-GimbalMath.PIVOT,0);}
 public static void render(PropulsionBlockEntity be,PoseStack p,MultiBufferSource buffers,int light,int overlay){
  var frame=io.github.astelev.around_planet.sensor.OrbitalSensorBlock.frame(be.getBlockState());var r=frame.right();var f=frame.forward();var u=frame.up();
  p.pushPose();p.translate(.5,.5,.5);p.mulPose(new org.joml.Quaternionf().setFromNormalized(new org.joml.Matrix3f((float)r.x(),(float)r.y(),(float)r.z(),(float)f.x(),(float)f.y(),(float)f.z(),(float)u.x(),(float)u.y(),(float)u.z())));rotate(be,p);p.translate(-.5,-.5,-.5);
  var mc=Minecraft.getInstance();var model=mc.getModelManager().getModel(MODEL);
  mc.getBlockRenderer().getModelRenderer().renderModel(p.last(),buffers.getBuffer(RenderType.solid()),be.getBlockState(),model,1,1,1,light,overlay,net.neoforged.neoforge.client.model.data.ModelData.EMPTY,RenderType.solid());p.popPose();
 }
 private GimbalNozzleRenderer(){}
}
