package io.github.astelev.around_planet.intake;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import io.github.astelev.around_planet.compat.AtmosphericIntakeEnvironment;
import io.github.astelev.around_planet.PlanetConfig;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.fluids.capability.*;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import java.util.*;
public final class AtmosphericIntakeBlockEntity extends KineticBlockEntity implements com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation {
 public double pressure,production;private double credit;private long productionTick=Long.MIN_VALUE;
 public final FluidTank tank=new FluidTank(8000){@Override protected void onContentsChanged(){setChanged();if(level!=null&&!level.isClientSide)sendData();}};
 public final IFluidHandler output=new IFluidHandler(){public int getTanks(){return 1;}public FluidStack getFluidInTank(int i){return tank.getFluidInTank(i);}public int getTankCapacity(int i){return 8000;}public boolean isFluidValid(int i,FluidStack s){return false;}public int fill(FluidStack s,FluidAction a){return 0;}public FluidStack drain(int n,FluidAction a){return tank.drain(n,a);}public FluidStack drain(FluidStack s,FluidAction a){return tank.drain(s,a);}};
 public AtmosphericIntakeBlockEntity(BlockPos pos,BlockState state){super(AtmosphericIntakeRegistry.TYPE.get(),pos,state);}
 @Override public void addBehaviours(List<BlockEntityBehaviour> b){}
 @Override public void tick(){super.tick();if(!(level instanceof ServerLevel server)||level.getGameTime()%20!=0||productionTick==level.getGameTime())return;productionTick=level.getGameTime();io.github.astelev.around_planet.compat.petrochem.BreathingGases.migrate(tank);pressure=AtmosphericIntakeEnvironment.pressure(server,worldPosition);var gas=AtmosphericGases.gas(level);production=0;
  boolean exposed=AtmosphericIntakeEnvironment.exposed(server,worldPosition,getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING));
  if(exposed&&gas!=net.minecraft.world.level.material.Fluids.EMPTY&&!isOverStressed()&&(tank.isEmpty()||tank.getFluid().is(gas))&&tank.getSpace()>0){production=IntakeMath.rate(getSpeed(),pressure,PlanetConfig.INTAKE_RATE.get());credit+=Math.min(production,tank.getSpace());int n=Math.min(tank.getSpace(),(int)Math.floor(credit+1e-9));if(n>0){int filled=tank.fill(new FluidStack(gas,n),IFluidHandler.FluidAction.EXECUTE);credit-=filled;}}
  credit=Math.clamp(credit,0,.999999999);setChanged();sendData();
 }
 @Override protected void write(CompoundTag n,HolderLookup.Provider r,boolean packet){super.write(n,r,packet);n.put("Gas",tank.writeToNBT(r,new CompoundTag()));n.putDouble("Credit",credit);n.putDouble("Pressure",pressure);n.putDouble("Production",production);}
 @Override protected void read(CompoundTag n,HolderLookup.Provider r,boolean packet){super.read(n,r,packet);tank.readFromNBT(r,n.getCompound("Gas"));io.github.astelev.around_planet.compat.petrochem.BreathingGases.migrate(tank);credit=n.getDouble("Credit");credit=Double.isFinite(credit)?Math.clamp(credit,0,.999999999):0;pressure=n.getDouble("Pressure");production=n.getDouble("Production");}
 @Override public boolean addToGoggleTooltip(List<Component> lines,boolean sneak){lines.add(Component.translatable("around_planet.intake.status",String.format(Locale.ROOT,"%.3f",pressure),String.format(Locale.ROOT,"%.2f",production)));lines.add(Component.translatable("around_planet.intake.tank",tank.getFluidAmount(),tank.getCapacity()));return true;}
}
