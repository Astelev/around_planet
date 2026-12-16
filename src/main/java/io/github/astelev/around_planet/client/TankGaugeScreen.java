package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.gas.*;
import io.github.astelev.around_planet.network.TankGaugeConfigurePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public final class TankGaugeScreen extends AbstractContainerScreen<TankGaugeMenu> {
    private EditBox threshold,full;
    private boolean range(){return menu.machine.kind()==GaugeKind.DOSIMETER;}private Button apply,mode;private boolean below;
    public TankGaugeScreen(TankGaugeMenu menu,net.minecraft.world.entity.player.Inventory inventory,Component title){super(menu,inventory,title);imageWidth=236;imageHeight=146;below=menu.initialBelow;}
    @Override protected void init(){
        super.init();threshold=new EditBox(font,leftPos+10,topPos+69,104,20,Component.translatable(range()?"around_planet.gauge.zero_label":"around_planet.gauge.value"));threshold.setMaxLength(32);threshold.setValue(Double.toString(range()?menu.initialZero:menu.initialThreshold));addRenderableWidget(threshold);
        if(range()){full=new EditBox(font,leftPos+122,topPos+69,104,20,Component.translatable("around_planet.gauge.full_label"));full.setMaxLength(32);full.setValue(Double.toString(menu.initialFull));addRenderableWidget(full);}else mode=addRenderableWidget(Button.builder(modeText(),button->{below=!below;button.setMessage(modeText());}).bounds(leftPos+142,topPos+69,84,20).build());
        apply=addRenderableWidget(Button.builder(Component.translatable("around_planet.gauge.apply"),button->{
            var value=parsed();if(value!=null){if(range()){var end=parsed(full);if(end!=null&&value.doubleValue()!=end.doubleValue())PacketDistributor.sendToServer(new io.github.astelev.around_planet.network.DosimeterRangePayload(menu.containerId,value,end));}else PacketDistributor.sendToServer(new TankGaugeConfigurePayload(menu.containerId,value,below));}
        }).bounds(leftPos+10,topPos+106,216,20).build());
        threshold.setResponder(value->validateInput());if(full!=null)full.setResponder(value->validateInput());validateInput();setInitialFocus(threshold);
    }
    private Component modeText(){return Component.translatable(below?"around_planet.gauge.below":"around_planet.gauge.above");}
    private Double parsed(){return parsed(threshold);}
    private Double parsed(EditBox input){try{double value=Double.parseDouble(input.getValue().trim().replace(',','.'));return menu.machine.kind().valid(value)?value:null;}catch(NumberFormatException ignored){return null;}}
    private void validateInput(){apply.active=parsed()!=null&&(!range()||parsed(full)!=null&&parsed().doubleValue()!=parsed(full).doubleValue());threshold.setTextColor(apply.active?0xffeeeeee:0xffff7777);if(full!=null)full.setTextColor(apply.active?0xffeeeeee:0xffff7777);}
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY){
        g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xff29343a);g.renderOutline(leftPos,topPos,imageWidth,imageHeight,0xffb4a07b);
        var value=menu.data.get(3)==1?Component.translatable("around_planet.gauge.reading",menu.machine.formatReading(menu.reading()),menu.machine.unit()):menu.machine.missingTarget();
        g.drawString(font,value,leftPos+10,topPos+28,0xffe6e2d5,false);
        g.drawString(font,Component.translatable("around_planet.gauge.signal",menu.data.get(4)),leftPos+10,topPos+43,menu.data.get(4)>0?0xffa5dd89:0xffa9b5b8,false);
        g.drawString(font,Component.translatable(range()?"around_planet.gauge.zero_label":"around_planet.gauge.value"),leftPos+10,topPos+57,0xffd0c8b3,false);
        if(range())g.drawString(font,Component.translatable("around_planet.gauge.full_label"),leftPos+122,topPos+57,0xffd0c8b3,false);else g.drawString(font,menu.machine.unit(),leftPos+119,topPos+75,0xffd0c8b3,false);
        if(apply!=null&&!apply.active)g.drawString(font,Component.translatable(range()?"around_planet.gauge.range_invalid":"around_planet.gauge.invalid"),leftPos+10,topPos+132,0xffff8888,false);
    }
    @Override protected void renderLabels(GuiGraphics g,int mouseX,int mouseY){g.drawString(font,title,10,9,0xffeeeeee,false);}
    @Override public boolean keyPressed(int key,int scan,int modifiers){
        if((key==257||key==335)&&apply.active){apply.onPress();return true;}
        if((threshold.isFocused()||full!=null&&full.isFocused())&&minecraft.options.keyInventory.matches(key,scan))return true;
        return super.keyPressed(key,scan,modifiers);
    }
}
