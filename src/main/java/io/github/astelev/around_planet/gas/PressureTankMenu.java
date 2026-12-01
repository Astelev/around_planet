package io.github.astelev.around_planet.gas;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** Fixed-width IEEE values split across vanilla short menu packets, without precision loss. */
public final class PressureTankMenu extends AbstractContainerMenu {
 public final PressureTankBlockEntity machine,access;public final ContainerData data;
 public static PressureTankMenu client(int id,Inventory inv,net.minecraft.network.RegistryFriendlyByteBuf b){var be=inv.player.level().getBlockEntity(b.readBlockPos());if(!(be instanceof PressureTankBlockEntity tank))throw new IllegalStateException("Missing pressure tank");return new PressureTankMenu(id,inv,tank);}
 public PressureTankMenu(int id,Inventory inv,PressureTankBlockEntity be){super(PressureTankRegistry.MENU.get(),id);access=be;machine=be.getControllerBE();if(machine==null)throw new IllegalStateException("Missing pressure tank controller");
   data=inv.player.level().isClientSide?new SimpleContainerData(23):new ContainerData(){
     public int getCount(){return 23;}public void set(int i,int v){}
     private int word(int n,int shift){return n>>>shift&32767;}
     public int get(int i){return switch(i){
       case 0->BuiltInRegistries.FLUID.getId(machine.tank.getFluid().getFluid());case 1->machine.getWidth();case 2->machine.getHeight();
       case 3,4->word(machine.tank.getFluidAmount(),(i-3)*15);case 5,6->word(machine.tank.getCapacity(),(i-5)*15);
       case 7,8,9->word(Float.floatToIntBits((float)machine.kelvin),(i-7)*15);
       case 10,11,12->word(Float.floatToIntBits((float)machine.pressure()),(i-10)*15);
       case 13,14,15->word(Float.floatToIntBits((float)machine.volume()),(i-13)*15);
       case 16->machine.adiabatic?1:0;case 17,18->word(machine.progress,(i-17)*15);case 19,20->word(machine.recipeTicks,(i-19)*15);
       case 21->(int)Math.clamp(machine.driveSpeed*10,-32768,32767);case 22->machine.status;default->0;};}
   };addDataSlots(data);
   for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inv,9+row*9+col,8+col*18,142+row*18));for(int col=0;col<9;col++)addSlot(new Slot(inv,col,8+col*18,200));
 }
 public int integer(int low){return data.get(low)|data.get(low+1)<<15;}
 public float number(int low){return Float.intBitsToFloat(data.get(low)|data.get(low+1)<<15|data.get(low+2)<<30);}
 public ItemStack quickMoveStack(Player p,int i){return ItemStack.EMPTY;}
 public boolean stillValid(Player p){return !machine.isRemoved()&&!access.isRemoved()&&p.level()==machine.getLevel()&&access.getControllerBE()==machine&&p.distanceToSqr(access.getBlockPos().getCenter())<=64;}
}
