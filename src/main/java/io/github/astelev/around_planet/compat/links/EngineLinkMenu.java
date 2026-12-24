package io.github.astelev.around_planet.compat.links;
import com.simibubi.create.foundation.gui.menu.GhostItemMenu;
import io.github.astelev.around_planet.propulsion.PropulsionBlockEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.*;
/** Native Create ghost slots: normal inventory interactions, no frequency item consumption. */
public final class EngineLinkMenu extends GhostItemMenu<PropulsionBlockEntity> {
 private boolean ready;
 public EngineLinkMenu(int id,Inventory inv,RegistryFriendlyByteBuf data){this(id,inv,read(inv,data));}
 public EngineLinkMenu(int id,Inventory inv,PropulsionBlockEntity be){super(EngineLinkRegistry.MENU.get(),id,inv,be);ready=true;}
 private static PropulsionBlockEntity read(Inventory inv,RegistryFriendlyByteBuf b){
  if(inv.player.level().getBlockEntity(b.readBlockPos()) instanceof PropulsionBlockEntity be)return be;
  throw new IllegalStateException("Missing engine for link menu");
 }
 @Override protected PropulsionBlockEntity createOnClient(RegistryFriendlyByteBuf b){throw new UnsupportedOperationException("Client holder is read before menu initialization");}
 @Override protected ItemStackHandler createGhostInventory(){return new ItemStackHandler(8){
  @Override public int getSlotLimit(int slot){return 1;}
  @Override protected void onContentsChanged(int slot){if(ready&&!player.level().isClientSide&&stillValid(player))contentHolder.frequency(slot,getStackInSlot(slot));}
 };}
 @Override protected void initAndReadInventory(PropulsionBlockEntity be){super.initAndReadInventory(be);for(int i=0;i<8;i++)ghostInventory.setStackInSlot(i,be.frequency(i));}
 @Override protected boolean allowRepeats(){return true;}
 @Override protected void addSlots(){addPlayerSlots(24,150);for(int i=0;i<8;i++)addSlot(new SlotItemHandler(ghostInventory,i,148+(i%2)*18,44+(i/2)*18));}
 @Override protected void saveData(PropulsionBlockEntity be){} // Each server-side ghost change is applied immediately.
 @Override public boolean stillValid(Player p){
  var be=contentHolder;if(be==null||be.isRemoved()||p.isSpectator()||!p.mayBuild()||!be.hasControlLinks()||p.level()!=be.getLevel()||!p.level().hasChunkAt(be.getBlockPos())||p.level().getBlockEntity(be.getBlockPos())!=be)return false;
  var at=be.getBlockPos();if(net.neoforged.fml.ModList.get().isLoaded("sable")){
   var target=io.github.astelev.around_planet.compat.SpaceSensorNavigation.worldPoint(be.getLevel(),at);
   var viewer=io.github.astelev.around_planet.compat.SpaceSensorNavigation.worldPoint(p.level(),p.blockPosition());return target.distanceSquared(viewer)<=64;
  }
  return p.distanceToSqr(at.getX()+.5,at.getY()+.5,at.getZ()+.5)<=64;
 }
 @Override public void clicked(int slot,int button,ClickType type,Player p){if(stillValid(p))super.clicked(slot,button,type,p);}
}
