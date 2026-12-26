package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.gas.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;

public final class PressureTankScreen extends AbstractContainerScreen<PressureTankMenu>{
 public PressureTankScreen(PressureTankMenu m,net.minecraft.world.entity.player.Inventory inv,Component title){super(m,inv,title);imageWidth=176;imageHeight=225;inventoryLabelY=130;}
 protected void renderBg(GuiGraphics g,float dt,int mx,int my){
   g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xff172c38);g.renderOutline(leftPos,topPos,imageWidth,imageHeight,0xff8baab6);
   for(var s:menu.slots)g.fill(leftPos+s.x-1,topPos+s.y-1,leftPos+s.x+17,topPos+s.y+17,0xff080f16);
   int x=leftPos+9,y=topPos+23;int color=0xffd0e6ea;
   g.drawString(font,Component.translatable("around_planet.gas.pressure",fmt(menu.number(10))),x,y,color,false);
   g.drawString(font,Component.translatable("around_planet.gas.temperature",fmt(menu.number(7)-273.15)),x,y+13,color,false);
   g.drawString(font,Component.translatable("around_planet.gas.volume",fmt(menu.number(13))),x,y+26,color,false);
   g.drawString(font,Component.translatable("around_planet.gas.amount",menu.integer(3),menu.integer(5)),x,y+39,color,false);
   g.drawString(font,Component.translatable(menu.data.get(16)==1?"around_planet.gas.adiabatic":"around_planet.gas.isothermal"),x,y+53,0xffe6c977,false);
   g.drawString(font,Component.translatable("around_planet.gas.rpm",menu.data.get(21)/10d),x,y+66,color,false);
   g.fill(x,y+81,x+156,y+87,0xff080f16);int total=menu.integer(19);if(total>0)g.fill(x,y+81,x+(int)(156L*menu.integer(17)/total),y+87,0xff70bcda);
   g.drawString(font,Component.translatable(menu.data.get(22)==2?"around_planet.gas.output_blocked":menu.data.get(22)==1?"around_planet.gas.processing":"around_planet.gas.waiting"),x,y+92,color,false);
 }
 private static String fmt(double v){return String.format(java.util.Locale.ROOT,"%.3f",v);}
 protected void renderLabels(GuiGraphics g,int x,int y){g.drawString(font,title,8,7,0xffeeeeee,false);g.drawString(font,playerInventoryTitle,8,inventoryLabelY,0xffeeeeee,false);}
 public void render(GuiGraphics g,int x,int y,float dt){super.render(g,x,y,dt);renderTooltip(g,x,y);}
}
