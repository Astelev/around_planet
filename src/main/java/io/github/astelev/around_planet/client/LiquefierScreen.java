package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.fuel.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

public final class LiquefierScreen extends AbstractContainerScreen<LiquefierMenu> {
 public LiquefierScreen(LiquefierMenu m,net.minecraft.world.entity.player.Inventory inv,Component title){super(m,inv,title);imageWidth=176;imageHeight=193;inventoryLabelY=98;}
 protected void renderBg(GuiGraphics g,float dt,int mx,int my){
   g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xff182735);g.renderOutline(leftPos,topPos,imageWidth,imageHeight,0xff91b6c6);
   for(var slot:menu.slots)g.fill(leftPos+slot.x-1,topPos+slot.y-1,leftPos+slot.x+17,topPos+slot.y+17,0xff080f16);
   tank(g,0,10,0xff99ccee);tank(g,2,108,0xff66aaff);
   g.drawString(font,"→",leftPos+82,topPos+35,0xffeeeeee,false);
   g.fill(leftPos+12,topPos+68,leftPos+164,topPos+74,0xff080f16);
   int total=menu.value(8);if(total>0)g.fill(leftPos+12,topPos+68,leftPos+12+(int)(152L*menu.value(6)/total),topPos+74,0xff66bddd);
   g.drawString(font,menu.value(4)+" / 200000 FE",leftPos+12,topPos+82,0xffbce1e8,false);
 }
 private void tank(GuiGraphics g,int i,int x,int color){int amount=menu.data.get(i+1);g.fill(leftPos+x,topPos+24,leftPos+x+58,topPos+50,0xff080f16);g.fill(leftPos+x,topPos+50-26*amount/16000,leftPos+x+58,topPos+50,color);g.drawString(font,amount+" mB",leftPos+x,topPos+54,0xffeeeeee,false);}
 @Override protected void renderLabels(GuiGraphics g,int x,int y){g.drawString(font,title,8,7,0xffeeeeee,false);g.drawString(font,playerInventoryTitle,8,inventoryLabelY,0xffeeeeee,false);}
 @Override public void render(GuiGraphics g,int x,int y,float dt){super.render(g,x,y,dt);renderTooltip(g,x,y);for(int i=0;i<2;i++){int bx=leftPos+(i==0?10:108);if(x>=bx&&x<bx+58&&y>=topPos+24&&y<topPos+64){var f=BuiltInRegistries.FLUID.byId(menu.data.get(i*2));g.renderTooltip(font,new net.neoforged.neoforge.fluids.FluidStack(f,Math.max(1,menu.data.get(i*2+1))).getHoverName(),x,y);}}}
}
