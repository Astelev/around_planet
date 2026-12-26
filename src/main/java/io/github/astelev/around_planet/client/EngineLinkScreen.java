package io.github.astelev.around_planet.client;
import io.github.astelev.around_planet.compat.links.*;
import io.github.astelev.around_planet.propulsion.PropulsionRegistry;
import io.github.astelev.around_planet.network.PropulsionPayload;
import com.simibubi.create.foundation.gui.menu.AbstractSimiContainerScreen;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.widget.IconButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
public final class EngineLinkScreen extends AbstractSimiContainerScreen<EngineLinkMenu> {
 public EngineLinkScreen(EngineLinkMenu m,Inventory inv,Component title){super(m,inv,title);setWindowSize(208,132+AllGuiTextures.PLAYER_INVENTORY.getHeight());}
 @Override protected void init(){super.init();var be=menu.contentHolder;
  double max=be.maximumThrust(),scale=Math.log10(max+1),initial=Math.log10(be.controlValue()+1)/scale;
  addRenderableWidget(new AbstractSliderButton(leftPos+12,topPos+20,184,20,Component.empty(),initial){
   {updateMessage();}
   @Override protected void updateMessage(){setMessage(Component.translatable(be.massFlowEngine()?"around_planet.propulsion.mass_flow":"around_planet.propulsion.thrust",String.format(java.util.Locale.ROOT,"%.0f",Math.pow(10,value*scale)-1)));}
   @Override protected void applyValue(){PacketDistributor.sendToServer(new PropulsionPayload(be.getBlockPos(),0,0,(int)Math.round(Math.pow(10,value*scale)-1)));}
  });
  var done=new IconButton(leftPos+10,topPos+116,AllIcons.I_CONFIRM);done.withCallback(this::onClose);addRenderableWidget(done);
 }
 @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
  int x=leftPos,y=topPos;
  g.fill(x,y,x+208,y+132,0xff3f3c38);g.fill(x+1,y+1,x+207,y+131,0xff8b877f);g.fill(x+3,y+3,x+205,y+129,0xffc6c2b9);
  g.drawCenteredString(font,title,x+104,y+6,0xffffff);
  var be=menu.contentHolder;String[] sides={"gold","copper","red","green"};
  for(int row=0;row<4;row++){
   var name=Component.translatable(be.kind()==PropulsionRegistry.Kind.GIMBAL?"around_planet.gimbal.port."+row:"around_planet.propulsion.side."+sides[row]);
   g.drawString(font,name,x+10,y+48+row*18,0x3f3c38,false);
   g.drawString(font,be.linkSignal(row)+"/15",x+110,y+48+row*18,0x3f3c38,false);
   for(int col=0;col<2;col++)AllGuiTextures.JEI_SLOT.render(g,x+147+col*18,y+43+row*18);
  }
  if(be.massFlowEngine())g.drawString(font,String.format(java.util.Locale.ROOT,"LH2 %.0f | LOX %.0f mB",be.rocket.fuel(),be.rocket.oxidizer()),x+34,y+121,0x3f3c38,false);
  renderPlayerInventory(g,x+16,y+132);
 }
 @Override protected void renderLabels(GuiGraphics g,int mx,int my){}
}
