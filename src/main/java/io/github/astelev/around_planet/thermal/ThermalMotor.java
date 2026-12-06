package io.github.astelev.around_planet.thermal;
import io.github.astelev.around_planet.propulsion.PropulsionBlockEntity;
import io.github.astelev.around_planet.fuel.FuelMassBridge;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
/** Any liquid; prepaid fractional mass, not prepaid hot impulse. Cooling cannot preserve a free hot jet. */
public final class ThermalMotor {
 private final PropulsionBlockEntity owner;private double credit,lastDensity;private int lastAmount;private double temperature=23;
 private net.minecraft.world.level.material.Fluid lastFluid=net.minecraft.world.level.material.Fluids.EMPTY;
 public final FluidTank tank=new FluidTank(8000){@Override protected void onContentsChanged(){changed();}};
 public ThermalMotor(PropulsionBlockEntity owner){this.owner=owner;}
 public static double maxFlow(){return ThermalConfig.SPEC.isLoaded()?ThermalConfig.FLOW.get():10;}
 public double temperature(){return temperature;}public double credit(){return credit;}
 public void refresh(){if(owner.getLevel()!=null)temperature=ThermalNetworks.engineTemperature(owner.getLevel(),owner.getBlockPos());}
 public double exhaustSpeed(){return ThermalMath.exhaust(temperature,ThermalConfig.HEAT_CAPACITY.get(),ThermalConfig.EFFICIENCY.get());}
 private void changed(){int now=tank.getFluidAmount();if(owner.getLevel()!=null&&!owner.getLevel().isClientSide){if(!tank.isEmpty())lastFluid=tank.getFluid().getFluid();if(lastFluid!=net.minecraft.world.level.material.Fluids.EMPTY)lastDensity=FuelMassBridge.rsuKgPerMb(owner,lastFluid);if(net.neoforged.fml.ModList.get().isLoaded("sable"))io.github.astelev.around_planet.compat.RocketMassChange.changed(owner,(now-lastAmount)*lastDensity);}lastAmount=now;owner.setChanged();}
 public double burn(double dt){if(!Double.isFinite(dt)||dt<=0)return 0;double speed=exhaustSpeed();if(speed<=0)return 0;double requested=Math.clamp(owner.controlValue(),0,maxFlow())*owner.signal(0)/15d*dt;if(requested<=0)return 0;double used=Math.min(credit,requested);credit-=used;double left=requested-used;
  if(left>0&&!tank.isEmpty()){double density=FuelMassBridge.rsuKgPerMb(owner,tank.getFluid().getFluid());if(density>0){lastDensity=density;int amount=(int)Math.min(tank.getFluidAmount(),Math.ceil(left/density));double bought=tank.drain(amount,FluidAction.EXECUTE).getAmount()*density;double paid=Math.min(left,bought);used+=paid;credit+=Math.max(0,bought-paid);}}
  if(used>0)owner.setChanged();return used*speed;
 }
 public double mass(){return tank.isEmpty()?0:tank.getFluidAmount()*FuelMassBridge.rsuKgPerMb(owner,tank.getFluid().getFluid());}
 public void save(CompoundTag n,HolderLookup.Provider r){n.put("ThermalFluid",tank.writeToNBT(r,new CompoundTag()));n.putDouble("ThermalCredit",credit);n.putDouble("ThermalTemperature",temperature);}
 public void load(CompoundTag n,HolderLookup.Provider r){tank.readFromNBT(r,n.getCompound("ThermalFluid"));lastAmount=tank.getFluidAmount();lastFluid=tank.getFluid().getFluid();credit=Double.isFinite(n.getDouble("ThermalCredit"))?Math.clamp(n.getDouble("ThermalCredit"),0,1000000):0;temperature=n.contains("ThermalTemperature")&&Double.isFinite(n.getDouble("ThermalTemperature"))?Math.clamp(n.getDouble("ThermalTemperature"),-272.15,100000):23;}
}
