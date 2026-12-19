package io.github.astelev.around_planet.fuel;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** Full-width counters split into 15-bit words for vanilla menu data packets. */
public final class LiquefierMenu extends AbstractContainerMenu {
 public final LiquefierBlockEntity machine;public final ContainerData data;
 public static LiquefierMenu client(int id,Inventory inv,net.minecraft.network.RegistryFriendlyByteBuf b){var be=inv.player.level().getBlockEntity(b.readBlockPos());if(!(be instanceof LiquefierBlockEntity m))throw new IllegalStateException("Missing liquefier");return new LiquefierMenu(id,inv,m);}
 public LiquefierMenu(int id,Inventory inv,LiquefierBlockEntity be){super(LiquefactionRegistry.MENU.get(),id);machine=be;
   data=inv.player.level().isClientSide?new SimpleContainerData(10):new ContainerData(){
     public int getCount(){return 10;}public void set(int i,int v){}
     public int get(int i){return switch(i){
       case 0->BuiltInRegistries.FLUID.getId(be.input.getFluid().getFluid());case 1->be.input.getFluidAmount();
       case 2->BuiltInRegistries.FLUID.getId(be.output.getFluid().getFluid());case 3->be.output.getFluidAmount();
       case 4->be.energy.getEnergyStored()&32767;case 5->be.energy.getEnergyStored()>>>15;
       case 6->be.progress&32767;case 7->be.progress>>>15;case 8->be.totalTicks&32767;case 9->be.totalTicks>>>15;default->0;};}
   };addDataSlots(data);
   for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inv,9+row*9+col,8+col*18,110+row*18));
   for(int col=0;col<9;col++)addSlot(new Slot(inv,col,8+col*18,168));
 }
 public int value(int low){return data.get(low)|(data.get(low+1)<<15);}
 public ItemStack quickMoveStack(Player p,int i){return ItemStack.EMPTY;}
 public boolean stillValid(Player p){return !machine.isRemoved()&&p.level()==machine.getLevel()&&p.distanceToSqr(machine.getBlockPos().getCenter())<=64;}
}
