package io.github.astelev.around_planet.client;
import io.github.astelev.around_planet.propulsion.*;
import io.github.astelev.around_planet.sensor.OrbitalSensorBlock;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.api.distmarker.Dist;
/** Smooth dense engine exhaust and two-section RSU exhaust with GPU-advected gas; fixed geometry and no particles. */
@EventBusSubscriber(modid="around_planet",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class PropulsionExhaustRenderer implements BlockEntityRenderer<PropulsionBlockEntity> {
    public static long frames,quads,nozzleGlowFrames;public static float lastFlowTime;
    public static ShaderInstance shader;
    private static final int SIDES=8;
    private static final float[] ENGINE_RADII={.45f,.75f,1},ENGINE_DENSITIES={1.1f,.65f,.40f};
    private static final float[] X=new float[SIDES+1],Z=new float[SIDES+1];
    static {for(int i=0;i<=SIDES;i++){X[i]=(float)Math.cos(i*2*Math.PI/SIDES);Z[i]=(float)Math.sin(i*2*Math.PI/SIDES);}}
    public PropulsionExhaustRenderer(BlockEntityRendererProvider.Context context){}
    @SubscribeEvent public static void register(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e){e.registerBlockEntityRenderer(PropulsionRegistry.TYPE.get(),PropulsionExhaustRenderer::new);}
    @SubscribeEvent public static void shaders(net.neoforged.neoforge.client.event.RegisterShadersEvent e)throws java.io.IOException{e.registerShader(new ShaderInstance(e.getResourceProvider(),net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("around_planet","rendertype_exhaust"),DefaultVertexFormat.POSITION_TEX_COLOR),s->shader=s);}
    @Override public void render(PropulsionBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(be.kind()==PropulsionRegistry.Kind.GIMBAL&&be.getLevel()!=null)GimbalNozzleRenderer.render(be,pose,buffers,light,overlay);
        if(shader==null||be.getLevel()==null||(be.kind()==PropulsionRegistry.Kind.DAMPER||be.kind()==PropulsionRegistry.Kind.DISTRIBUTOR)||be.thrust()<=0)return;
        boolean rsu=be.kind()==PropulsionRegistry.Kind.RSU;int count=rsu?4:1;boolean active=false;for(int i=0;i<count;i++)active|=be.signal(i)>0;if(!active)return;
        long start=io.github.astelev.around_planet.diagnostics.SeamDiagnostics.start();var frame=OrbitalSensorBlock.frame(be.getBlockState());var r=frame.right();var f=frame.forward();var u=frame.up();var vertices=DeferredExhaust.vertices();
        pose.pushPose();pose.translate(.5,.5,.5);pose.mulPose(new org.joml.Quaternionf().setFromNormalized(new org.joml.Matrix3f((float)r.x(),(float)r.y(),(float)r.z(),(float)f.x(),(float)f.y(),(float)f.z(),(float)u.x(),(float)u.y(),(float)u.z())));
        if(be.kind()==PropulsionRegistry.Kind.GIMBAL)GimbalNozzleRenderer.rotate(be,pose);
        float ignition=PropulsionSounds.ignition(be,partial);
        if(be.massFlowEngine()||be.kind()==PropulsionRegistry.Kind.SOLID)nozzleGlow(pose,buffers,be,ignition);
        double time=be.getLevel().getGameTime()+partial;lastFlowTime=(float)((time%24000)/20.0);shader.safeGetUniform("FlowTime").set(lastFlowTime);double sin=Math.sin(Math.PI/8),cos=Math.cos(Math.PI/8);
        for(int i=0;i<count;i++){
            var jet=ExhaustMath.jet(be.thrust()*(rsu?be.rsuPower():1),be.signal(i),rsu,time*.8+((be.getBlockPos().asLong()+i*31)&255));jet=ExhaustMath.ignite(jet,ignition);if(!jet.visible())continue;
            pose.pushPose();var direction=new org.joml.Vector3f(0,-1,0);
            if(rsu){float x=0,z=0;switch(i){case 0->z=-1;case 1->x=1;case 2->z=1;default->x=-1;}pose.translate(x*(1+cos)/8,(1.75+2*sin)/16-.5,z*(1+cos)/8);direction.set((float)(x*cos),(float)sin,(float)(z*cos));}
            // The liquid bell extends 10 model pixels below the block; start just beyond its lip.
            else pose.translate(0,be.massFlowEngine()?LiquidNozzleMesh.current().outlet():be.kind()==PropulsionRegistry.Kind.SOLID?SolidNozzleMesh.current().outlet():-.505,0);
            pose.mulPose(new org.joml.Quaternionf().rotationTo(new org.joml.Vector3f(0,1,0),direction));
            if(be.massFlowEngine())pose.scale(LiquidNozzleMesh.current().plumeScale(),1,LiquidNozzleMesh.current().plumeScale());
            if(be.kind()==PropulsionRegistry.Kind.SOLID)pose.scale(SolidNozzleMesh.current().plumeScale(),1,SolidNozzleMesh.current().plumeScale());
            plume(pose,vertices,jet,rsu);quads+=rsu?2*SIDES:3*16*SIDES;pose.popPose();
        }
        pose.popPose();frames++;io.github.astelev.around_planet.diagnostics.SeamDiagnostics.time("client","propulsion.exhaust",start);
    }
    /** Full-bright inner lining only while fuel is actually burning; no world-light updates. */
    private static void nozzleGlow(PoseStack pose,MultiBufferSource buffers,PropulsionBlockEntity be,float ignition){
        if(be.actualThrust()<=0||be.signal(0)<=0)return;
        nozzleGlowFrames++;
        var v=buffers.getBuffer(RenderType.eyes(net.minecraft.resources.ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png")));
        float brightness=(float)Math.clamp(be.actualThrust()/1000,.25,1)*ignition;
        var lining=be.kind()==PropulsionRegistry.Kind.SOLID?SolidNozzleMesh.current():LiquidNozzleMesh.current();
        for(var face:lining.faces())for(int corner=0;corner<4;corner++){
            var point=face.points().get(corner);var n=face.normal();
            float fade=Math.clamp((point.y()-lining.bottom())/Math.max(.001f,lining.top()-lining.bottom()),0,1);
            v.addVertex(pose.last().pose(),point.x()+n.x()*.0008f,point.y()+n.y()*.0008f,point.z()+n.z()*.0008f)
                .setColor(255,(int)(95+100*fade),(int)(25+90*fade),(int)((65+150*fade)*brightness))
                .setUv(corner>=2?1:0,corner==1||corner==2?1:0)
                .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose.last(),n.x(),n.y(),n.z());
        }
    }
    private static void plume(PoseStack pose,VertexConsumer v,ExhaustMath.Jet jet,boolean rsu){
        if(!rsu){enginePlume(pose,v,jet);return;}
        float neck=jet.halfWidth()*1.3f;
        section(pose,v,0,jet.activeLength(),jet.halfWidth(),neck,rsu?0xEBFCFF:0xFFBA70,rsu?0xA2EDFF:0xE4F4FF,jet.alpha(),jet.alpha());
        section(pose,v,jet.activeLength(),jet.length(),neck,neck+jet.coneLength()*(rsu?.11f:.14f),rsu?0xA2EDFF:0xE4F4FF,rsu?0x4B6FC9:0x4864CE,jet.coneAlpha(),0);
    }
    /** Nested, smoothly curved density shells; all are part of the same deferred mesh. */
    private static void enginePlume(PoseStack pose,VertexConsumer v,ExhaustMath.Jet jet){
        for(int shell=0;shell<3;shell++)for(int ring=0;ring<16;ring++){
            float a=ring/16f,b=(ring+1)/16f;
            for(int side=0;side<SIDES;side++){
                engineVertex(pose,v,jet,a,side,ENGINE_RADII[shell],ENGINE_DENSITIES[shell]);
                engineVertex(pose,v,jet,a,side+1,ENGINE_RADII[shell],ENGINE_DENSITIES[shell]);
                engineVertex(pose,v,jet,b,side+1,ENGINE_RADII[shell],ENGINE_DENSITIES[shell]);
                engineVertex(pose,v,jet,b,side,ENGINE_RADII[shell],ENGINE_DENSITIES[shell]);
            }
        }
    }
    private static void engineVertex(PoseStack pose,VertexConsumer v,ExhaustMath.Jet jet,float t,int side,float shell,float density){
        float y=t*jet.length(),radius=ExhaustMath.engineRadius(jet,y)*shell;
        var matrix=pose.last().pose();
        float x=X[side]*radius,z=Z[side]*radius;
        float px=matrix.m00()*x+matrix.m10()*y+matrix.m20()*z+matrix.m30();
        float py=matrix.m01()*x+matrix.m11()*y+matrix.m21()*z+matrix.m31();
        float pz=matrix.m02()*x+matrix.m12()*y+matrix.m22()*z+matrix.m32();
        float nx=matrix.m00()*X[side]+matrix.m20()*Z[side],ny=matrix.m01()*X[side]+matrix.m21()*Z[side],nz=matrix.m02()*X[side]+matrix.m22()*Z[side];
        float divisor=(float)Math.sqrt((nx*nx+ny*ny+nz*nz)*(px*px+py*py+pz*pz));
        float facing=divisor>1e-8?Math.clamp(Math.abs(nx*px+ny*py+nz*pz)/divisor,0,1):1;
        // Less light at the silhouette removes the hollow tube/rim appearance.
        float fade=1-smooth(.36f,1,t),alpha=jet.alpha()*density*fade*(.22f+.78f*facing*facing);
        float white=smooth(0,.30f,t),blue=smooth(.24f,1,t);
        int r=(int)((255+(235-255)*white)*(1-blue)+82*blue);
        int g=(int)((188+(248-188)*white)*(1-blue)+126*blue);
        int b=(int)((116+(255-116)*white)*(1-blue)+234*blue);
        v.addVertex(px,py,pz).setColor(r,g,b,Math.clamp((int)alpha,0,255)).setUv(2+side/(float)SIDES,y);
    }
    private static float smooth(float a,float b,float x){float t=Math.clamp((x-a)/(b-a),0,1);return t*t*(3-2*t);}
    private static void section(PoseStack pose,VertexConsumer v,float start,float end,float r0,float r1,int color0,int color1,int alpha0,int alpha1){
        for(int i=0;i<SIDES;i++){
            vertex(pose,v,X[i]*r0,start,Z[i]*r0,color0,alpha0,i/(float)SIDES,start);
            vertex(pose,v,X[i+1]*r0,start,Z[i+1]*r0,color0,alpha0,(i+1)/(float)SIDES,start);
            vertex(pose,v,X[i+1]*r1,end,Z[i+1]*r1,color1,alpha1,(i+1)/(float)SIDES,end);
            vertex(pose,v,X[i]*r1,end,Z[i]*r1,color1,alpha1,i/(float)SIDES,end);
        }
    }
    private static void vertex(PoseStack pose,VertexConsumer v,float x,float y,float z,int color,int alpha,float u,float along){v.addVertex(pose.last().pose(),x,y,z).setColor((color>>16)&255,(color>>8)&255,color&255,alpha).setUv(u,along);}
    @Override public net.minecraft.world.phys.AABB getRenderBoundingBox(PropulsionBlockEntity be){return new net.minecraft.world.phys.AABB(be.getBlockPos()).inflate((be.kind()==PropulsionRegistry.Kind.CREATIVE||be.massFlowEngine()||be.kind()==PropulsionRegistry.Kind.SOLID)?14:be.kind()==PropulsionRegistry.Kind.RSU?3.5:0);}
    @Override public int getViewDistance(){return 96;}
}
