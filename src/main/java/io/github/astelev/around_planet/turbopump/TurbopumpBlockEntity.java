package io.github.astelev.around_planet.turbopump;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import io.github.astelev.around_planet.fuel.CryogenicFluids;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
public final class TurbopumpBlockEntity extends GeneratingKineticBlockEntity {
 public final FluidTank output=new FluidTank(4000){@Override public boolean isFluidValid(FluidStack s){return propellant(s);}@Override protected void onContentsChanged(){setChanged();}};
 public final FluidTank main=new FluidTank(4000){@Override public boolean isFluidValid(FluidStack s){return propellant(s)&&(output.isEmpty()||s.isFluidEqual(output.getFluid()))&&(secondary==null||secondary.isEmpty()||!s.isFluidEqual(secondary.getFluid()));}@Override protected void onContentsChanged(){setChanged();}};
 public final FluidTank secondary=new FluidTank(1000){@Override public boolean isFluidValid(FluidStack s){return propellant(s)&& (main.isEmpty()||!s.isFluidEqual(main.getFluid()));}@Override protected void onContentsChanged(){setChanged();}};
 public boolean running;public int credit,moved;
 private int soundHoldTicks;
 private net.minecraft.world.level.material.Fluid creditFluid=net.minecraft.world.level.material.Fluids.EMPTY;
 public TurbopumpBlockEntity(BlockPos p,BlockState s){super(TurbopumpRegistry.TYPE.get(),p,s);}
 public static boolean propellant(FluidStack s){return !s.isEmpty()&&(s.getFluid().isSame(CryogenicFluids.HYDROGEN.get())||s.getFluid().isSame(CryogenicFluids.OXYGEN.get()));}
 @Override public float getGeneratedSpeed(){return running?TurbopumpMath.RPM:0;}
 @Override public float calculateAddedStressCapacity(){lastCapacityProvided=16;return 16;}
 private List<TurbopumpPipes.End> paths(Direction port,FluidStack fluid,boolean input){return TurbopumpPipes.find(level,worldPosition,port,fluid,input);}
 private void pull(Direction port,FluidTank tank,FluidStack wanted,int limit){
  for(var end:paths(port,wanted,true)){
   var source=TurbopumpPipes.handler(level,end);if(source==null||source==main||source==secondary)continue;
   int room=Math.min(limit,tank.fill(wanted.copyWithAmount(limit),IFluidHandler.FluidAction.SIMULATE));if(room==0)break;
   var offered=source.drain(wanted.copyWithAmount(room),IFluidHandler.FluidAction.SIMULATE);if(offered.isEmpty()||!offered.isFluidEqual(wanted))continue;
   var drained=source.drain(offered,IFluidHandler.FluidAction.EXECUTE);int put=tank.fill(drained,IFluidHandler.FluidAction.EXECUTE);limit-=put;
   if(put<drained.getAmount())source.fill(drained.copyWithAmount(drained.getAmount()-put),IFluidHandler.FluidAction.EXECUTE);
   if(limit<=0)break;
  }
 }
 private void active(boolean value){if(running!=value){running=value;updateGeneratedRotation();setChanged();sendData();}}
 @Override public void tick(){super.tick();if(level==null)return;if(level.isClientSide){
  // The flow can pulse as pipes or tanks accept another batch.
  if(running)soundHoldTicks=6;
  io.github.astelev.around_planet.client.PropulsionSounds.tickPump(this,soundHoldTicks>0);
  if(soundHoldTicks>0)soundHoldTicks--;
  return;
 }if(level.getGameTime()%10==0)sendData();moved=0;
  var front=getBlockState().getValue(TurbopumpBlock.FACING);var inlet=front.getOpposite();var aux=TurbopumpBlock.auxiliary(getBlockState());
  if(main.isEmpty()){
   if(!output.isEmpty())pull(inlet,main,output.getFluid().copyWithAmount(1),TurbopumpMath.RATE+32);
   if(main.isEmpty()&&(secondary.isEmpty()||secondary.getFluid().getFluid().isSame(CryogenicFluids.OXYGEN.get())))pull(inlet,main,new FluidStack(CryogenicFluids.HYDROGEN.get(),1),TurbopumpMath.RATE+32);
   if(main.isEmpty()&&(secondary.isEmpty()||secondary.getFluid().getFluid().isSame(CryogenicFluids.HYDROGEN.get())))pull(inlet,main,new FluidStack(CryogenicFluids.OXYGEN.get(),1),TurbopumpMath.RATE+32);
  }else pull(inlet,main,main.getFluid().copyWithAmount(1),TurbopumpMath.RATE+32);
  if(main.isEmpty()){active(false);pushOutput(front);return;}
  var fluid=main.getFluid().getFluid();if(creditFluid!=fluid){credit=0;creditFluid=fluid;}
  boolean hydrogen=fluid.isSame(CryogenicFluids.HYDROGEN.get());
  pull(aux,secondary,new FluidStack(hydrogen?CryogenicFluids.OXYGEN.get():CryogenicFluids.HYDROGEN.get(),1),64);
  if(!secondary.isEmpty()&&secondary.getFluid().getFluid().isSame(fluid)){active(false);return;}
  var plan=TurbopumpMath.plan(main.getFluidAmount(),secondary.getFluidAmount(),output.fill(main.getFluid().copyWithAmount(TurbopumpMath.RATE),IFluidHandler.FluidAction.SIMULATE),credit,hydrogen);
  active(plan.moved()>0);
  if(plan.moved()>0&&!isOverStressed()) {
   int accepted=output.fill(main.getFluid().copyWithAmount(plan.moved()),IFluidHandler.FluidAction.EXECUTE);
   plan=TurbopumpMath.plan(main.getFluidAmount(),secondary.getFluidAmount(),accepted,credit,hydrogen);
   main.drain(plan.moved()+plan.mainBurn(),IFluidHandler.FluidAction.EXECUTE);secondary.drain(plan.secondaryBurn(),IFluidHandler.FluidAction.EXECUTE);credit=plan.credit();moved=plan.moved();setChanged();
  }
  pushOutput(front);
 }
 private void pushOutput(Direction front){int budget=TurbopumpMath.RATE;
  if(output.isEmpty())return;
  var targets=new ArrayList<IFluidHandler>();var seen=Collections.newSetFromMap(new IdentityHashMap<IFluidHandler,Boolean>());
  for(var end:paths(front,output.getFluid(),false)){var target=TurbopumpPipes.handler(level,end);if(target!=null&&seen.add(target))targets.add(target);}
  int left=targets.size();
  for(var target:targets){int count=Math.min((budget+left-1)/left,output.getFluidAmount());left--;
   if(count<=0)continue;int accepted=Math.clamp(target.fill(output.getFluid().copyWithAmount(count),IFluidHandler.FluidAction.EXECUTE),0,count);
   output.drain(accepted,IFluidHandler.FluidAction.EXECUTE);budget-=accepted;if(output.isEmpty()||budget==0)break;
  }
 }

 public IFluidHandler port(Direction side){if(side==null)return contents;
  var front=getBlockState().getValue(TurbopumpBlock.FACING);
  if(side==front)return new View(output,false,true);
  if(side==front.getOpposite())return new View(main,true,false);
  if(side==TurbopumpBlock.auxiliary(getBlockState()))return new View(secondary,true,false);
  return null;
 }
 private final IFluidHandler contents=new IFluidHandler(){
  private FluidTank tank(int i){return i==0?main:i==1?secondary:output;}
  public int getTanks(){return 3;}public FluidStack getFluidInTank(int i){return i>=0&&i<3?tank(i).getFluid().copy():FluidStack.EMPTY;}public int getTankCapacity(int i){return i>=0&&i<3?tank(i).getCapacity():0;}public boolean isFluidValid(int i,FluidStack s){return false;}public int fill(FluidStack s,FluidAction a){return 0;}public FluidStack drain(int n,FluidAction a){return FluidStack.EMPTY;}public FluidStack drain(FluidStack s,FluidAction a){return FluidStack.EMPTY;}
 };
 @Override public void initialize(){super.initialize();io.github.astelev.around_planet.fuel.FuelMassBridge.registerContainerDefault(getBlockState(),25);}
 private record View(FluidTank tank,boolean input,boolean output) implements IFluidHandler{
  public int getTanks(){return 1;}public FluidStack getFluidInTank(int i){return i==0?tank.getFluid().copy():FluidStack.EMPTY;}public int getTankCapacity(int i){return i==0?tank.getCapacity():0;}public boolean isFluidValid(int i,FluidStack s){return i==0&&input&&tank.isFluidValid(s);}
  public int fill(FluidStack s,FluidAction a){return input?tank.fill(s,a):0;}
  public FluidStack drain(int n,FluidAction a){return output?tank.drain(n,a):FluidStack.EMPTY;}
  public FluidStack drain(FluidStack s,FluidAction a){return output?tank.drain(s,a):FluidStack.EMPTY;}
 }
 @Override protected void write(CompoundTag n,HolderLookup.Provider r,boolean packet){super.write(n,r,packet);n.put("Output",output.writeToNBT(r,new CompoundTag()));n.put("Main",main.writeToNBT(r,new CompoundTag()));n.put("Secondary",secondary.writeToNBT(r,new CompoundTag()));n.putBoolean("Running",running);n.putInt("Credit",credit);n.putInt("Moved",moved);n.putString("CreditFluid",net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(creditFluid).toString());}
 @Override protected void read(CompoundTag n,HolderLookup.Provider r,boolean packet){super.read(n,r,packet);output.readFromNBT(r,n.getCompound("Output"));main.readFromNBT(r,n.getCompound("Main"));secondary.readFromNBT(r,n.getCompound("Secondary"));running=n.getBoolean("Running");if(packet&&running)soundHoldTicks=6;credit=Math.clamp(n.getInt("Credit"),0,199);moved=Math.clamp(n.getInt("Moved"),0,TurbopumpMath.RATE);var id=net.minecraft.resources.ResourceLocation.tryParse(n.getString("CreditFluid"));creditFluid=id==null?net.minecraft.world.level.material.Fluids.EMPTY:net.minecraft.core.registries.BuiltInRegistries.FLUID.get(id);}
 @Override public boolean addToGoggleTooltip(List<Component> tip,boolean sneak){super.addToGoggleTooltip(tip,sneak);tip.add(Component.translatable("around_planet.turbopump.flow",moved*20,TurbopumpMath.RATE*20));tip.add(Component.translatable("around_planet.turbopump.contents",main.getFluidAmount(),secondary.getFluidAmount()));return true;}
}
