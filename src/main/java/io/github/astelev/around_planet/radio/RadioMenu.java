package io.github.astelev.around_planet.radio;
import com.simibubi.create.foundation.gui.menu.GhostItemMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.ClickType;
import net.neoforged.neoforge.items.*;
public final class RadioMenu extends GhostItemMenu<RadioRelayBlockEntity> {
 private boolean ready;
 public RadioMenu(int id,Inventory inv,RegistryFriendlyByteBuf b){this(id,inv,read(inv,b));}
 public RadioMenu(int id,Inventory inv,RadioRelayBlockEntity be){super(RadioRegistry.MENU.get(),id,inv,be);ready=true;}
 private static RadioRelayBlockEntity read(Inventory inv,RegistryFriendlyByteBuf b){if(inv.player.level().getBlockEntity(b.readBlockPos()) instanceof RadioRelayBlockEntity be)return be;throw new IllegalStateException("Missing radio relay");}
 @Override protected RadioRelayBlockEntity createOnClient(RegistryFriendlyByteBuf b){throw new UnsupportedOperationException("Resolved before menu initialization");}
 @Override protected ItemStackHandler createGhostInventory(){return new ItemStackHandler(32){@Override public int getSlotLimit(int slot){return 1;}@Override protected void onContentsChanged(int slot){if(ready&&!player.level().isClientSide&&stillValid(player)&&slot<RadioConfig.CHANNELS.get()*2)contentHolder.frequency(slot,getStackInSlot(slot));}};}
 @Override protected void initAndReadInventory(RadioRelayBlockEntity be){super.initAndReadInventory(be);for(int i=0;i<32;i++)ghostInventory.setStackInSlot(i,be.frequency(i));}
 @Override protected boolean allowRepeats(){return true;}
 @Override protected void addSlots(){addPlayerSlots(40,146);for(int i=0;i<32;i++){final int index=i;int pair=i/2;addSlot(new SlotItemHandler(ghostInventory,i,22+(pair%4)*55+(i%2)*18,56+(pair/4)*18){@Override public boolean isActive(){return index<RadioConfig.CHANNELS.get()*2;}});}}
 @Override protected void saveData(RadioRelayBlockEntity be){}
 @Override public boolean stillValid(Player p){return valid(p,contentHolder);}
 public static boolean valid(Player p,RadioRelayBlockEntity be){if(be==null||be.isRemoved()||p.isSpectator()||!p.mayBuild()||p.level()!=be.getLevel()||!p.level().hasChunkAt(be.getBlockPos())||p.level().getBlockEntity(be.getBlockPos())!=be)return false;var target=io.github.astelev.around_planet.compat.SpaceSensorNavigation.worldPoint(be.getLevel(),be.getBlockPos());var viewer=io.github.astelev.around_planet.compat.SpaceSensorNavigation.worldPoint(p.level(),p.blockPosition());return target.distanceSquared(viewer)<=64;}
 @Override public void clicked(int slot,int button,ClickType type,Player p){if(stillValid(p)&&(slot<36||slot-36<RadioConfig.CHANNELS.get()*2))super.clicked(slot,button,type,p);}
}
