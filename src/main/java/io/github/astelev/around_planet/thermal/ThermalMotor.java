package io.github.astelev.around_planet.thermal;
import io.github.astelev.around_planet.propulsion.PropulsionBlockEntity;
import io.github.astelev.around_planet.fuel.FuelMassBridge;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
/** Any liquid; prepaid fractional mass, not prepaid hot impulse. Cooling cannot preserve a free hot jet. */
public final class ThermalMotor {
 private final PropulsionBlockEntity owner;private double credit,lastDensity;private int lastAmount;public final HeatBuffer heat=new HeatBuffer();
 public static final double MAX_TARGET=10_000_000;
 private boolean fixedThrust;private double targetThrust=10000,actualFlow;private int limit;
 public boolean fixedThrust(){return fixedThrust;}public double targetThrust(){return targetThrust;}public double actualFlow(){return actualFlow;}public int limit(){return limit;}
 public void mode(boolean fixed){fixedThrust=fixed;}
 public void target(double force){if(Double.isFinite(force))targetThrust=Math.clamp(force,0,MAX_TARGET);}
 private net.minecraft.world.level.material.Fluid lastFluid=net.minecraft.world.level.material.Fluids.EMPTY;
 public final FluidTank tank=new FluidTank(8000){@Override protected void onContentsChanged(){changed();}};
 public ThermalMotor(PropulsionBlockEntity owner){this.owner=owner;}
 public static double maxFlow(){return ThermalConfig.SPEC.isLoaded()?ThermalConfig.FLOW.get():10;}
 public double temperature(){return heat.value();}public double credit(){return credit;}
 public void refresh(){if(owner.getLevel()!=null)ThermalRuntime.add(owner);}
 public double exhaustSpeed(){return ThermalMath.exhaust(heat.value(),ThermalConfig.specificHeat(),ThermalConfig.EFFICIENCY.get());}
 private void changed(){int now=tank.getFluidAmount();if(owner.getLevel()!=null&&!owner.getLevel().isClientSide){if(!tank.isEmpty())lastFluid=tank.getFluid().getFluid();if(lastFluid!=net.minecraft.world.level.material.Fluids.EMPTY)lastDensity=FuelMassBridge.rsuKgPerMb(owner,lastFluid);if(net.neoforged.fml.ModList.get().isLoaded("sable"))io.github.astelev.around_planet.compat.RocketMassChange.changed(owner,(now-lastAmount)*lastDensity);}lastAmount=now;owner.setChanged();}
 public double burn(double dt){synchronized(ThermalNetworks.class){return burnLocked(dt);}}
 private double burnLocked(double dt){actualFlow=0;limit=0;if(!Double.isFinite(dt)||dt<=0)return 0;double signal=owner.signal(0)/15d;if(signal<=0){limit=4;return 0;}var reservoir=ThermalNetworks.reservoir(owner.getLevel(),heat);reservoir.equalize();double heatCost=ThermalConfig.engineHeatCost()/reservoir.capacity();double speed=exhaustSpeed();if(speed<=0){limit=3;return 0;}double requested;
  if(fixedThrust){double wanted=targetThrust*signal*dt,maxMass=maxFlow()*dt;requested=ThermalMath.massForImpulse(speed,wanted,heatCost,maxMass);if(wanted>ThermalMath.impulse(speed,maxMass,heatCost)+1e-8)limit=2;}
  else requested=Math.clamp(owner.controlValue(),0,maxFlow())*signal*dt;
  if(requested<=0)return 0;double used=Math.min(credit,requested);credit-=used;double left=requested-used;
  if(left>0&&!tank.isEmpty()){double density=FuelMassBridge.rsuKgPerMb(owner,tank.getFluid().getFluid());if(density>0){lastDensity=density;int amount=(int)Math.min(tank.getFluidAmount(),Math.ceil(left/density));double bought=tank.drain(amount,FluidAction.EXECUTE).getAmount()*density;double paid=Math.min(left,bought);used+=paid;credit+=Math.max(0,bought-paid);}}
  actualFlow=used/dt;if(used+1e-10<requested)limit=1;if(used>0)owner.setChanged();return reservoir.burn(used,ThermalConfig.specificHeat(),ThermalConfig.EFFICIENCY.get(),ThermalConfig.engineHeatCost());
 }
 public double mass(){return tank.isEmpty()?0:tank.getFluidAmount()*FuelMassBridge.rsuKgPerMb(owner,tank.getFluid().getFluid());}
 public void save(CompoundTag n,HolderLookup.Provider r){n.put("ThermalFluid",tank.writeToNBT(r,new CompoundTag()));n.putDouble("ThermalCredit",credit);n.putDouble("ThermalTemperature",heat.value());n.putBoolean("ThermalFixedThrust",fixedThrust);n.putDouble("ThermalTargetThrust",targetThrust);n.putDouble("ThermalActualFlow",actualFlow);n.putInt("ThermalLimit",limit);}
 public void load(CompoundTag n,HolderLookup.Provider r){tank.readFromNBT(r,n.getCompound("ThermalFluid"));lastAmount=tank.getFluidAmount();lastFluid=tank.getFluid().getFluid();fixedThrust=n.getBoolean("ThermalFixedThrust");targetThrust=10000;if(n.contains("ThermalTargetThrust"))target(n.getDouble("ThermalTargetThrust"));actualFlow=Double.isFinite(n.getDouble("ThermalActualFlow"))?Math.clamp(n.getDouble("ThermalActualFlow"),0,maxFlow()):0;limit=Math.clamp(n.getInt("ThermalLimit"),0,4);credit=Double.isFinite(n.getDouble("ThermalCredit"))?Math.clamp(n.getDouble("ThermalCredit"),0,1000000):0;heat.set(n.contains("ThermalTemperature")?n.getDouble("ThermalTemperature"):23);}
}
