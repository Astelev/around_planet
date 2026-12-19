package io.github.astelev.around_planet.suit;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/** One bucket of breathable oxygen; native fluid-item capability supports Create spouts and partial refills. */
public final class OxygenCylinderItem extends Item {
    public static final int CAPACITY=1000;
    private static final String AMOUNT="AroundPlanetOxygenMb";
    public OxygenCylinderItem(Properties p){super(p);}
    public static int oxygen(ItemStack stack){return stack.getItem() instanceof OxygenCylinderItem?Math.clamp(stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getInt(AMOUNT),0,CAPACITY):0;}
    public static void oxygen(ItemStack stack,int amount){CustomData.update(DataComponents.CUSTOM_DATA,stack,n->n.putInt(AMOUNT,Math.clamp(amount,0,CAPACITY)));}
    public static boolean breathable(FluidStack fluid){return !fluid.isEmpty()&&net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid.getFluid()).equals(ResourceLocation.parse("create_submarine:oxygen"));}
    private static net.minecraft.world.level.material.Fluid fluid(){return net.minecraft.core.registries.BuiltInRegistries.FLUID.get(ResourceLocation.parse("create_submarine:oxygen"));}
    @Override public boolean isBarVisible(ItemStack s){return oxygen(s)>0;}
    @Override public int getBarWidth(ItemStack s){return Math.round(13f*oxygen(s)/CAPACITY);}
    @Override public int getBarColor(ItemStack s){return 0x71d9e8;}
    @Override public void appendHoverText(ItemStack s,TooltipContext c,java.util.List<Component> lines,TooltipFlag f){lines.add(Component.translatable("around_planet.suit.oxygen",oxygen(s),CAPACITY));lines.add(Component.translatable("around_planet.suit.cylinder_hint"));}
    public static final class Handler implements IFluidHandlerItem {
        private final ItemStack stack;
        public Handler(ItemStack stack){this.stack=stack;}
        public ItemStack getContainer(){return stack;}
        public int getTanks(){return 1;}
        public FluidStack getFluidInTank(int i){return i==0&&oxygen(stack)>0&&fluid()!=net.minecraft.world.level.material.Fluids.EMPTY?new FluidStack(fluid(),oxygen(stack)):FluidStack.EMPTY;}
        public int getTankCapacity(int i){return i==0?CAPACITY:0;}
        public boolean isFluidValid(int i,FluidStack f){return i==0&&breathable(f);}
        public int fill(FluidStack f,FluidAction action){if(stack.getCount()!=1||!breathable(f))return 0;int accepted=Math.min(f.getAmount(),CAPACITY-oxygen(stack));if(action.execute()&&accepted>0)oxygen(stack,oxygen(stack)+accepted);return accepted;}
        public FluidStack drain(FluidStack f,FluidAction action){return breathable(f)?drain(f.getAmount(),action):FluidStack.EMPTY;}
        public FluidStack drain(int amount,FluidAction action){int n=Math.min(Math.max(0,amount),oxygen(stack));if(n==0||fluid()==net.minecraft.world.level.material.Fluids.EMPTY)return FluidStack.EMPTY;var result=new FluidStack(fluid(),n);if(action.execute())oxygen(stack,oxygen(stack)-n);return result;}
    }
}
