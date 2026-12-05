package io.github.astelev.around_planet.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import io.github.astelev.around_planet.network.HelmetSettingsPayload;
import io.github.astelev.around_planet.suit.HelmetData;

public final class SpacesuitScreen extends Screen {
    private final int slot;private boolean enabled,clear;private EditBox scale,x,y;
    public static void open(int slot){Minecraft.getInstance().setScreen(new SpacesuitScreen(slot));}
    private SpacesuitScreen(int slot){super(Component.translatable("item.around_planet.spacesuit_helmet"));this.slot=slot;}
    protected void init(){var stack=HelmetSettingsPayload.stack(minecraft.player,slot);enabled=HelmetData.enabled(stack);int left=width/2-110,top=height/2-90;
        addRenderableWidget(Button.builder(toggleLabel(),b->{enabled=!enabled;b.setMessage(toggleLabel());}).bounds(left,top+24,220,20).build());
        scale=field(left+120,top+52,Float.toString(HelmetData.scale(stack)),"around_planet.suit.scale");x=field(left+120,top+78,Integer.toString(HelmetData.offset(stack,true)),"around_planet.suit.offset_x");y=field(left+120,top+104,Integer.toString(HelmetData.offset(stack,false)),"around_planet.suit.offset_y");
        addRenderableWidget(Button.builder(Component.translatable("around_planet.suit.clear"),b->{clear=true;b.active=false;}).bounds(left,top+134,108,20).build());
        addRenderableWidget(Button.builder(Component.translatable("around_planet.suit.apply"),b->apply()).bounds(left+112,top+134,108,20).build());
    }
    private Component toggleLabel(){return Component.translatable(enabled?"around_planet.suit.hud_on":"around_planet.suit.hud_off");}
    private EditBox field(int x,int y,String value,String label){var f=new EditBox(font,x,y,100,20,Component.translatable(label));f.setMaxLength(12);f.setValue(value);addRenderableWidget(f);return f;}
    private void apply(){try{float s=Float.parseFloat(scale.getValue().replace(',','.'));int ox=Integer.parseInt(x.getValue()),oy=Integer.parseInt(y.getValue());if(!Float.isFinite(s)||s<.5||s>2||Math.abs((long)ox)>1000||Math.abs((long)oy)>1000)return;net.neoforged.neoforge.network.PacketDistributor.sendToServer(new HelmetSettingsPayload(slot,enabled,s,ox,oy,clear));onClose();}catch(NumberFormatException ignored){}}
    public void render(GuiGraphics g,int mx,int my,float partial){renderBackground(g,mx,my,partial);super.render(g,mx,my,partial);int left=width/2-110,top=height/2-90;g.drawCenteredString(font,title,width/2,top+4,0xffdbe7e9);g.drawString(font,Component.translatable("around_planet.suit.scale"),left,top+58,0xffdbe7e9);g.drawString(font,Component.translatable("around_planet.suit.offset_x"),left,top+84,0xffdbe7e9);g.drawString(font,Component.translatable("around_planet.suit.offset_y"),left,top+110,0xffdbe7e9);}
    public boolean isPauseScreen(){return false;}
}
