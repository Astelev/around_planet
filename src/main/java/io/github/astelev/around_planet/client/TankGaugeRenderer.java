package io.github.astelev.around_planet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.astelev.around_planet.gas.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.level.block.Blocks;

public final class TankGaugeRenderer implements BlockEntityRenderer<TankGaugeBlockEntity> {
    public TankGaugeRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(TankGaugeBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(!be.valid)return;
        pose.pushPose();pose.translate(.5,.5,.5);
        var facing=be.getBlockState().getValue(TankGaugeBlock.FACING);
        if(facing==net.minecraft.core.Direction.UP)pose.mulPose(Axis.XP.rotationDegrees(90));
        else pose.mulPose(Axis.YP.rotationDegrees(180-facing.toYRot()));
        pose.translate(-.5,-.5,-.5);
        if(be.kind()!=GaugeKind.THERMOMETER){
            double ratio=be.kind()==GaugeKind.DOSIMETER?Math.clamp(Math.log10(1+be.reading)/18,0,1):Math.clamp(be.reading/io.github.astelev.around_planet.PlanetConfig.GAS_MAX_PRESSURE.get(),0,1);
            if(be.kind()==GaugeKind.DOSIMETER){for(int i=0;i<3;i++){pose.pushPose();pose.translate(.5,.5,12.15/16);pose.mulPose(Axis.ZP.rotationDegrees(i*120));box(pose,buffers,light,overlay,-.035,.04,0,.07,.095,.006,true);pose.popPose();}}
            pose.pushPose();pose.translate(.5,.5,12.1/16);pose.mulPose(Axis.ZP.rotationDegrees((float)(-135+270*ratio)));
            box(pose,buffers,light,overlay,-.0125,-.025,-.004,.025,.225,.008,false);pose.popPose();
            box(pose,buffers,light,overlay,.475,.475,12.0/16,.05,.05,.02,true);
        }else{
            double ratio=Math.clamp((be.reading+273.15)/1773.15,0,1);
            box(pose,buffers,light,overlay,7.45/16,3.5/16,12.1/16,1.1/16,Math.max(.0001,ratio*9/16),.15/16,false);
        }
        pose.popPose();
    }
    private static void box(PoseStack pose,MultiBufferSource buffers,int light,int overlay,double x,double y,double z,double sx,double sy,double sz,boolean metal){
        pose.pushPose();pose.translate(x,y,z);pose.scale((float)sx,(float)sy,(float)sz);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock((metal?Blocks.IRON_BLOCK:Blocks.REDSTONE_BLOCK).defaultBlockState(),pose,buffers,light,overlay);pose.popPose();
    }
}
