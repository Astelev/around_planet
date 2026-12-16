package io.github.astelev.around_planet.gas;

import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

public final class TankGaugeMenu extends AbstractContainerMenu {
    public final TankGaugeBlockEntity machine;
    public final double initialZero,initialFull;
    public final double initialThreshold;public final boolean initialBelow;
    public final ContainerData data;
    public static TankGaugeMenu client(int id,Inventory inventory,net.minecraft.network.RegistryFriendlyByteBuf buffer){
        var pos=buffer.readBlockPos();double threshold=buffer.readDouble();boolean below=buffer.readBoolean();
        if(!(inventory.player.level().getBlockEntity(pos) instanceof TankGaugeBlockEntity be))throw new IllegalStateException("Missing tank gauge");
        return be.kind()==GaugeKind.DOSIMETER?new TankGaugeMenu(id,inventory,be,threshold,below,buffer.readDouble(),buffer.readDouble()):new TankGaugeMenu(id,inventory,be,threshold,below);
    }
    public TankGaugeMenu(int id,Inventory inventory,TankGaugeBlockEntity be,double threshold,boolean below){this(id,inventory,be,threshold,below,be.rangeZero,be.rangeFull);}
    public TankGaugeMenu(int id,Inventory inventory,TankGaugeBlockEntity be,double threshold,boolean below,double zero,double full){
        super(PressureTankRegistry.GAUGE_MENU.get(),id);machine=be;initialZero=zero;initialFull=full;initialThreshold=threshold;initialBelow=below;
        data=inventory.player.level().isClientSide?new SimpleContainerData(5):new ContainerData(){
            public int getCount(){return 5;}public void set(int i,int value){}
            public int get(int i){return switch(i){case 0,1,2->Float.floatToIntBits((float)be.reading)>>>i*15&32767;case 3->be.valid?1:0;case 4->be.signal();default->0;};}
        };addDataSlots(data);
    }
    public float reading(){return Float.intBitsToFloat(data.get(0)|data.get(1)<<15|data.get(2)<<30);}
    public boolean configure(Player player,double threshold,boolean below){return stillValid(player)&&machine.configure(threshold,below);}
    @Override public boolean stillValid(Player player){return !player.isSpectator()&&!machine.isRemoved()&&player.level()==machine.getLevel()&&player.level().getBlockEntity(machine.getBlockPos())==machine&&player.distanceToSqr(machine.getBlockPos().getCenter())<=64;}
    @Override public ItemStack quickMoveStack(Player player,int index){return ItemStack.EMPTY;}
}
