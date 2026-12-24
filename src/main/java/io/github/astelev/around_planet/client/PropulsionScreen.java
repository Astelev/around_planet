package io.github.astelev.around_planet.client;
import io.github.astelev.around_planet.propulsion.*;
import io.github.astelev.around_planet.network.PropulsionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
/** Ghost frequency slots copy real inventory items without consuming or moving them. */
public final class PropulsionScreen extends Screen {
    private final PropulsionBlockEntity be;private int left,top,w,selected=-1;private double value;private boolean fixedThrust;
    public PropulsionScreen(PropulsionBlockEntity be){super(be.getBlockState().getBlock().getName());this.be=be;fixedThrust=be.thermal.fixedThrust();value=be.kind()==PropulsionRegistry.Kind.DAMPER?be.strength():be.kind()==PropulsionRegistry.Kind.THERMAL&&fixedThrust?be.thermal.targetThrust():be.controlValue();}
    public static void open(PropulsionBlockEntity be){Minecraft.getInstance().setScreen(new PropulsionScreen(be));}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void renderBackground(GuiGraphics g,int x,int y,float partial){}
    @Override protected void init(){w=Math.min(360,width-16);left=(width-w)/2;top=Math.max(4,(height-(be.hasControlLinks()?236:be.kind()==PropulsionRegistry.Kind.THERMAL?235:160))/2);
        boolean damping=be.kind()==PropulsionRegistry.Kind.DAMPER,thermal=be.kind()==PropulsionRegistry.Kind.THERMAL;
        if(thermal)addRenderableWidget(Button.builder(Component.translatable(fixedThrust?"around_planet.thermal.mode_thrust":"around_planet.thermal.mode_flow"),b->{fixedThrust=!fixedThrust;value=fixedThrust?be.thermal.targetThrust():be.controlValue();PacketDistributor.sendToServer(new PropulsionPayload(be.getBlockPos(),4,0,fixedThrust?1:0));rebuildWidgets();}).bounds(left+12,top+28,w-24,20).build());double scale=(be.kind()==PropulsionRegistry.Kind.RSU||be.massFlowEngine())?Math.log10((thermal&&fixedThrust?io.github.astelev.around_planet.thermal.ThermalMotor.MAX_TARGET:be.maximumThrust())+1):7;double initial=damping?(value-.1)/19.9:Math.log10(value+1)/scale;
        addRenderableWidget(new AbstractSliderButton(left+12,top+(thermal?54:28),w-24,20,Component.empty(),initial){
            {updateMessage();}
            @Override protected void updateMessage(){double n=damping?.1+value*19.9:Math.pow(10,value*scale)-1;setMessage(Component.translatable(damping?"around_planet.propulsion.damping":thermal?(fixedThrust?"around_planet.thermal.target_thrust":"around_planet.thermal.mass_flow"):be.massFlowEngine()?"around_planet.propulsion.mass_flow":"around_planet.propulsion.thrust",String.format(java.util.Locale.ROOT,damping?"%.2f":thermal&&!fixedThrust?"%.3f":"%.0f",n)));}
            @Override protected void applyValue(){PropulsionScreen.this.value=damping?.1+value*19.9:Math.pow(10,value*scale)-1;PacketDistributor.sendToServer(new PropulsionPayload(be.getBlockPos(),thermal?(fixedThrust?5:3):0,0,(int)Math.round(PropulsionScreen.this.value*(damping?100:thermal&&!fixedThrust?1000:1))));}
        });
        if(be.hasControlLinks()){for(int i=0;i<8;i++){final int index=i;addRenderableWidget(Button.builder(Component.literal(""),b->selected=index).bounds(left+142+(i%2)*24,top+49+(i/2)*18,22,18).build());}
            addRenderableWidget(Button.builder(Component.translatable("around_planet.propulsion.clear"),b->{if(selected>=0)PacketDistributor.sendToServer(new PropulsionPayload(be.getBlockPos(),1,selected,-1));}).bounds(left+208,top+50,w-220,20).build());
            for(int i=0;i<36;i++){final int slot=i;addRenderableWidget(Button.builder(Component.empty(),b->{if(selected>=0)PacketDistributor.sendToServer(new PropulsionPayload(be.getBlockPos(),1,selected,slot));}).bounds(left+12+(i%9)*18,top+138+(i/9)*18,18,18).build());}
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),b->onClose()).bounds(left+12,top+(be.hasControlLinks()?214:be.kind()==PropulsionRegistry.Kind.THERMAL?205:130),w-24,18).build());
    }
    @Override public void tick(){if(minecraft.level==null||be.isRemoved()||minecraft.level.getBlockEntity(be.getBlockPos())!=be)onClose();}
    @Override public void render(GuiGraphics g,int mx,int my,float dt){int h=be.hasControlLinks()?236:be.kind()==PropulsionRegistry.Kind.THERMAL?235:155;g.fill(left,top,left+w,top+h,0xF0111D2D);g.drawCenteredString(font,title,left+w/2,top+9,0xFFFFFF);super.render(g,mx,my,dt);
        if(be.hasControlLinks()){for(int i=0;i<4;i++){String[] sides={"gold","copper","red","green"};g.drawString(font,Component.translatable(be.kind()==PropulsionRegistry.Kind.GIMBAL?"around_planet.gimbal.port."+i:"around_planet.propulsion.side."+sides[i]),left+12,top+54+i*18,0xFFFFFF);g.drawString(font,""+be.linkSignal(i)+"/15",left+98,top+54+i*18,0x72D5FF);for(int j=0;j<2;j++){int index=i*2+j,x=left+145+j*24,y=top+50+i*18;g.renderItem(be.frequency(index),x,y);if(index==selected)g.renderOutline(x-3,y-3,22,22,0xFFFFDC54);}}
            if(be.kind()==PropulsionRegistry.Kind.GIMBAL)g.drawString(font,String.format(java.util.Locale.ROOT,"LH2 %.0f | LOX %.0f mB | ±15°",be.rocket.fuel(),be.rocket.oxidizer()),left+12,top+111,0x72D5FF);
            g.drawString(font,Component.translatable("around_planet.propulsion.frequency_help"),left+12,top+125,0xCCCCCC);for(int i=0;i<36;i++)g.renderItem(minecraft.player.getInventory().getItem(i),left+13+(i%9)*18,top+139+(i/9)*18);
            if(!net.neoforged.fml.ModList.get().isLoaded("create"))g.drawString(font,Component.translatable("around_planet.propulsion.requires_create"),left+12,top+130,0xFF8888);
        }else{g.drawString(font,Component.translatable("around_planet.propulsion.signal",be.signal(0)),left+12,top+(be.kind()==PropulsionRegistry.Kind.THERMAL?80:63),0x72D5FF);if(be.kind()==PropulsionRegistry.Kind.DAMPER){g.drawString(font,Component.literal(be.energy.getEnergyStored()+" / "+PropulsionMath.CAPACITY+" FE"),left+12,top+83,0x72D5FF);g.drawString(font,Component.translatable("around_planet.propulsion.rotation_only"),left+12,top+103,0xCCCCCC);}else if(be.kind()==PropulsionRegistry.Kind.THERMAL){g.drawString(font,Component.literal(String.format(java.util.Locale.ROOT,"%.1f C  |  %.0f m/s",be.thermal.temperature(),be.thermal.exhaustSpeed())),left+12,top+97,0xFFBD70);g.drawString(font,Component.literal(be.thermal.tank.getFluidAmount()+" / 8000 mB"),left+12,top+114,0x72D5FF);}else if(be.massFlowEngine()){g.drawString(font,String.format(java.util.Locale.ROOT,"LH2 %.1f / LOX %.1f mB",be.rocket.fuel(),be.rocket.oxidizer()),left+12,top+83,0x72D5FF);g.drawString(font,Component.translatable("around_planet.propulsion.configured_thrust",String.format(java.util.Locale.ROOT,"%.0f",value*io.github.astelev.around_planet.fuel.RocketFuelParameters.hydrolox().exhaustSpeed()),String.format(java.util.Locale.ROOT,"%.0f",io.github.astelev.around_planet.fuel.RocketFuelParameters.hydrolox().exhaustSpeed())),left+12,top+103,0xCCCCCC);}else g.drawString(font,Component.translatable("around_planet.propulsion.vacuum"),left+12,top+85,0xCCCCCC);}
        if(be.kind()==PropulsionRegistry.Kind.THERMAL){g.drawString(font,Component.translatable("around_planet.thermal.actual_thrust",String.format(java.util.Locale.ROOT,"%.1f",be.signal(0)>0?be.actualThrust():0)),left+12,top+131,0x72D5FF);g.drawString(font,Component.translatable("around_planet.thermal.calculated_thrust",String.format(java.util.Locale.ROOT,"%.1f",fixedThrust?value:value*be.thermal.exhaustSpeed())),left+12,top+148,0xDDDDDD);g.drawString(font,Component.translatable("around_planet.thermal.current_flow",String.format(java.util.Locale.ROOT,"%.3f",be.signal(0)>0?be.thermal.actualFlow():0)),left+12,top+165,0x72D5FF);g.drawString(font,Component.translatable("around_planet.thermal.limit."+be.thermal.limit()),left+12,top+182,0xDDDDDD);}

    }
}
