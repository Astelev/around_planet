package io.github.astelev.around_planet.client;
import io.github.astelev.around_planet.radio.*;
import com.simibubi.create.foundation.gui.menu.AbstractSimiContainerScreen;
import com.simibubi.create.foundation.gui.*;
import com.simibubi.create.foundation.gui.widget.IconButton;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
public final class RadioScreen extends AbstractSimiContainerScreen<RadioMenu> {
 private EditBox name,range;private Checkbox hidden;
 public RadioScreen(RadioMenu menu,Inventory inv,Component title){super(menu,inv,title);setWindowSize(240,236);}
 @Override protected void init(){super.init();var be=menu.contentHolder;
  name=new EditBox(font,leftPos+12,topPos+20,198,16,Component.translatable("around_planet.radio.name"));name.setMaxLength(64);name.setValue(be.label());name.setHint(Component.translatable("around_planet.radio.name"));addRenderableWidget(name);
  range=new EditBox(font,leftPos+72,topPos+39,74,16,Component.translatable("around_planet.radio.range"));range.setMaxLength(7);range.setFilter(v->v.isEmpty()||v.matches("[0-9]{1,7}"));range.setValue(""+be.range());range.setTooltip(Tooltip.create(Component.translatable("around_planet.radio.range_help",RadioConfig.LOCAL_RADIUS.get(),RadioConfig.MAX_RANGE.get())));addRenderableWidget(range);
  hidden=Checkbox.builder(Component.translatable("around_planet.radio.hidden"),font).pos(leftPos+154,topPos+38).selected(be.hidden()).build();hidden.setTooltip(Tooltip.create(Component.translatable("around_planet.radio.hidden_help")));addRenderableWidget(hidden);
  var done=new IconButton(leftPos+216,topPos+18,AllIcons.I_CONFIRM);done.withCallback(this::onClose);addRenderableWidget(done);
 }
 @Override public void onClose(){if(name!=null&&range!=null){int value=menu.contentHolder.range();try{value=Integer.parseInt(range.getValue());}catch(NumberFormatException ignored){}value=Math.clamp(value,0,RadioConfig.MAX_RANGE.get());PacketDistributor.sendToServer(new RadioPayload.Configure(menu.contentHolder.getBlockPos(),name.getValue(),value,hidden.selected()));}super.onClose();}
 @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){int x=leftPos,y=topPos;g.fill(x,y,x+240,y+128,0xff3f3c38);g.fill(x+1,y+1,x+239,y+127,0xff8b877f);g.fill(x+3,y+3,x+237,y+125,0xffc6c2b9);g.drawCenteredString(font,title,x+120,y+6,0xffffff);g.drawString(font,Component.translatable("around_planet.radio.range"),x+10,y+43,0x3f3c38,false);
  for(int pair=0;pair<RadioConfig.CHANNELS.get();pair++){int px=x+22+(pair%4)*55,py=y+56+(pair/4)*18;g.drawString(font,""+(pair+1),px-13,py+4,0x3f3c38,false);AllGuiTextures.JEI_SLOT.render(g,px-1,py-1);AllGuiTextures.JEI_SLOT.render(g,px+17,py-1);}renderPlayerInventory(g,x+32,y+128);
 }
 @Override protected void renderLabels(GuiGraphics g,int mx,int my){}
}
