package io.github.astelev.around_planet.fuel;

import io.github.astelev.around_planet.PlanetConfig;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public final class LiquefierBlockEntity extends BlockEntity implements net.minecraft.world.MenuProvider {
 public final FluidTank input=new FluidTank(16000){protected void onContentsChanged(){setChanged();}};
 public final FluidTank output=new FluidTank(16000){protected void onContentsChanged(){setChanged();}};
 /** Emergency input service must not bypass recipe validation or the disabled-input switch. */
 public final IFluidHandler inputDrain=new IFluidHandler(){
   public int getTanks(){return 1;}
   public FluidStack getFluidInTank(int i){return input.getFluid();}
   public int getTankCapacity(int i){return input.getCapacity();}
   public boolean isFluidValid(int i,FluidStack s){return false;}
   public int fill(FluidStack s,FluidAction a){return 0;}
   public FluidStack drain(FluidStack s,FluidAction a){return input.drain(s,a);}
   public FluidStack drain(int n,FluidAction a){return input.drain(n,a);}
 };
 public final MachineEnergy energy=new MachineEnergy();
 public final class MachineEnergy extends EnergyStorage{
   private MachineEnergy(){super(200000,200000,0);}
   public int receiveEnergy(int max,boolean simulate){int n=super.receiveEnergy(max,simulate);if(!simulate&&n>0)setChanged();return n;}
   private void consume(int n){energy-=n;}
   private void restore(int n){energy=Math.clamp(n,0,capacity);}
 }
 public final IFluidHandler fluids=new IFluidHandler(){
   public int getTanks(){return 2;}
   public FluidStack getFluidInTank(int i){return (i==0?input:output).getFluid();}
   public int getTankCapacity(int i){return 16000;}
   public boolean isFluidValid(int i,FluidStack s){return i==0&&accepts(s);}
   public int fill(FluidStack s,FluidAction a){return PlanetConfig.LIQUEFIER_ENABLED.get()&&accepts(s)?input.fill(s,a):0;}
   public FluidStack drain(FluidStack s,FluidAction a){return output.drain(s,a);}
   public FluidStack drain(int n,FluidAction a){return output.drain(n,a);}
 };
 private boolean accepts(FluidStack stack){return level!=null&&level.getRecipeManager().getAllRecipesFor(LiquefactionRegistry.RECIPE.get()).stream().anyMatch(r->r.value().enabled()&&r.value().input().ingredient().test(stack));}
 public int progress,totalTicks;private String job="";private LiquefactionRecipe active;
 public LiquefierBlockEntity(BlockPos p,BlockState s){super(LiquefactionRegistry.TYPE.get(),p,s);}
 public static void tick(Level l,BlockPos p,BlockState s,LiquefierBlockEntity be){be.process();}
 public void process(){
   if(level==null||level.isClientSide)return;
   var recipe=level.getRecipeManager().getAllRecipesFor(LiquefactionRegistry.RECIPE.get()).stream().filter(h->h.value().enabled()&&h.value().input().test(input.getFluid())).sorted(java.util.Comparator.comparing(h->h.id().toString())).findFirst().orElse(null);
   if(recipe==null){if(progress!=0||!job.isEmpty())setChanged();progress=0;job="";active=null;totalTicks=0;lit(false);return;}
   var r=recipe.value();if(active!=r){
     String signature=recipe.id()+"|"+LiquefactionRecipe.CODEC.codec().encodeStart(net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE,level.registryAccess()),r).getOrThrow();
     if(!signature.equals(job)){progress=0;job=signature;setChanged();}active=r;
   }totalTicks=r.ticks();
   if(!PlanetConfig.LIQUEFIER_ENABLED.get()||level.hasNeighborSignal(worldPosition)||energy.getEnergyStored()<r.energy()||output.fill(r.output(),IFluidHandler.FluidAction.SIMULATE)!=r.output().getAmount()){lit(false);return;}
   // Pay FE per active tick, but commit input/output together only on completion.
   energy.consume(r.energy());
   if(++progress>=r.ticks()){input.drain(r.input().amount(),IFluidHandler.FluidAction.EXECUTE);output.fill(r.output(),IFluidHandler.FluidAction.EXECUTE);progress=0;}
   lit(true);setChanged();
 }
 private void lit(boolean value){var s=getBlockState();if(s.getValue(BlockStateProperties.LIT)!=value)level.setBlock(worldPosition,s.setValue(BlockStateProperties.LIT,value),3);}
 public net.minecraft.network.chat.Component getDisplayName(){return net.minecraft.network.chat.Component.translatable("block.around_planet.liquefier");}
 public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id,net.minecraft.world.entity.player.Inventory inv,net.minecraft.world.entity.player.Player player){return new LiquefierMenu(id,inv,this);}

 @Override protected void saveAdditional(CompoundTag n,HolderLookup.Provider r){super.saveAdditional(n,r);n.put("Input",input.writeToNBT(r,new CompoundTag()));n.put("Output",output.writeToNBT(r,new CompoundTag()));n.putInt("Energy",energy.getEnergyStored());n.putInt("Progress",progress);n.putString("Job",job);}
 @Override protected void loadAdditional(CompoundTag n,HolderLookup.Provider r){super.loadAdditional(n,r);input.readFromNBT(r,n.getCompound("Input"));output.readFromNBT(r,n.getCompound("Output"));energy.restore(n.getInt("Energy"));progress=Math.clamp(n.getInt("Progress"),0,72000);job=n.getString("Job");active=null;}
}
