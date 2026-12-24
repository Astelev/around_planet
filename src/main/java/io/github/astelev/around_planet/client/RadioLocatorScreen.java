package io.github.astelev.around_planet.client;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
/** Last-known coordinates are not tied to loaded chunks; selecting a row centers Xaero's native map. */
public final class RadioLocatorScreen extends Screen {
 private final Screen parent;private int page;private java.util.List<io.github.astelev.around_planet.radio.RadioPayload.Beacon> shown=java.util.List.of();
 public RadioLocatorScreen(Screen parent){super(Component.translatable("around_planet.radio.map_list"));this.parent=parent;}
 @Override public void tick(){if(shown!=RadioMapClient.beacons())rebuildWidgets();}
 @Override public boolean isPauseScreen(){return false;}
 @Override protected void init(){shown=RadioMapClient.beacons();int count=Math.max(1,(height-84)/30),pages=Math.max(1,(shown.size()+count-1)/count);page=Math.clamp(page,0,pages-1);int w=Math.min(420,width-24),x=(width-w)/2;
  for(int row=0;row<count&&page*count+row<shown.size();row++){var b=shown.get(page*count+row);var m=b.marker();String line=RadioMapClient.label(b)+"  ["+m.dimension().getPath()+"]  "+(int)Math.floor(m.x())+", "+(int)Math.floor(m.z())+(b.online()?"":" *");addRenderableWidget(Button.builder(Component.literal(line),button->{minecraft.setScreen(parent);RadioMapClient.center(parent,b);}).bounds(x,34+row*30,w,24).build());}
  addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;rebuildWidgets();}).bounds(x,height-34,30,20).build());addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;rebuildWidgets();}).bounds(x+34,height-34,30,20).build());addRenderableWidget(Button.builder(Component.translatable("gui.back"),b->onClose()).bounds(x+w-90,height-34,90,20).build());
 }
 @Override public void render(GuiGraphics g,int mx,int my,float dt){super.render(g,mx,my,dt);g.drawCenteredString(font,title,width/2,12,0xffffff);if(shown.isEmpty())g.drawCenteredString(font,Component.translatable("around_planet.radio.no_markers"),width/2,50,0xcccccc);g.drawCenteredString(font,Component.translatable("around_planet.radio.last_known"),width/2,height-51,0xaaaaaa);}
 @Override public void onClose(){minecraft.setScreen(parent);}
}
