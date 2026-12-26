package io.github.astelev.around_planet.carbon;

import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.fuel.CryogenicFluids;
import io.github.astelev.around_planet.compat.petrochem.BreathingGases;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** All matter conversions use actual transferred mB; no synthesis from plants without CO2. */
public final class DiffuserCarbon {
    public final BlockEntity owner;
    public final FluidTank oxygen,carbon;
    public final DiffuserPorts ports;
    public final io.github.astelev.around_planet.compat.DiffuserPhotosynthesis.Scan scan;
    public double units,litUnits,credit;
    public int volume,converted,consumed;
    private final OxygenConsumption consumption=new OxygenConsumption();
    private long lastSecond=Long.MIN_VALUE;
    private boolean dirty;
    private boolean airMode;
    public net.minecraft.world.level.material.Fluid regeneratedGas(){return airMode&&BreathingGases.petrochem()?BreathingGases.air():BreathingGases.oxygen();}
    public void remember(FluidStack gas){if(BreathingGases.breathable(gas)){boolean air=BreathingGases.air(gas);if(airMode!=air){airMode=air;changed();}}}
    public int regenerate(int amount){if(amount<=0)return 0;BreathingGases.migrate(oxygen);remember(oxygen.getFluid());int n=Math.min(amount,Math.min(carbon.getFluidAmount(),oxygen.getSpace()));if(n<=0)return 0;int filled=oxygen.fill(new FluidStack(regeneratedGas(),n),IFluidHandler.FluidAction.EXECUTE);carbon.drain(filled,IFluidHandler.FluidAction.EXECUTE);return filled;}
    public DiffuserCarbon(BlockEntity owner,FluidTank oxygen){this.owner=owner;this.oxygen=oxygen;
        oxygen.setValidator(BreathingGases::breathable);
        carbon=new FluidTank(PlanetConfig.SPEC.isLoaded()?PlanetConfig.CARBON_CAPACITY.get():8000,s->s.is(CryogenicFluids.CARBON_DIOXIDE.get())){@Override protected void onContentsChanged(){changed();}};
        ports=new DiffuserPorts(oxygen,carbon,this::remember);scan=new io.github.astelev.around_planet.compat.DiffuserPhotosynthesis.Scan(this);
    }
    public boolean present(){return owner.getLevel()!=null&&!owner.isRemoved()&&owner.getLevel().hasChunkAt(owner.getBlockPos())&&owner.getLevel().getBlockEntity(owner.getBlockPos())==owner;}
    public void changed(){if(present()){owner.setChanged();dirty=true;}}
    /** Native consumption and stationary-room consumption both call this, never external pipe drainage. */
    public FluidStack consume(int amount,IFluidHandler.FluidAction action){var used=oxygen.drain(amount,action);exhaust(used,action);return used;}
    public void exhaust(FluidStack used,IFluidHandler.FluidAction action){if(action.execute()&&!used.isEmpty())remember(used);if(action.execute()&&!used.isEmpty()&&PlanetConfig.CARBON_CYCLE.get()){if(owner.getLevel() instanceof ServerLevel level)consumption.record(level.getGameTime(),used.getAmount());carbon.fill(new FluidStack(CryogenicFluids.CARBON_DIOXIDE.get(),used.getAmount()),IFluidHandler.FluidAction.EXECUTE);changed();}}
    public void tick(){
        if(!(owner.getLevel() instanceof ServerLevel level)||!present())return;
        BreathingGases.migrate(oxygen);remember(oxygen.getFluid());
        int capacity=PlanetConfig.CARBON_CAPACITY.get();if(carbon.getCapacity()!=capacity){carbon.setCapacity(capacity);if(carbon.getFluidAmount()>capacity)carbon.setFluid(carbon.getFluid().copyWithAmount(capacity));changed();}
        long now=level.getGameTime();int rate=consumption.rate(now);if(consumed!=rate){consumed=rate;changed();}boolean enabled=(PlanetConfig.CARBON_CYCLE.get()||PlanetConfig.MACHINE_OXYGEN.get())&&level.hasNeighborSignal(owner.getBlockPos());
        var geometry=enabled?io.github.astelev.around_planet.compat.DiffuserPlantRooms.find(owner):null;
        scan.geometry(geometry,now);volume=geometry==null?0:geometry.volume();
        if(now/20!=lastSecond){lastSecond=now/20;units=geometry==null?0:scan.units;litUnits=geometry==null?0:scan.litUnits;converted=0;
            io.github.astelev.around_planet.compat.RoomMachineOxygen.enqueue(this,geometry);
            if(PlanetConfig.CARBON_CYCLE.get()&&geometry!=null){int room=Math.min(carbon.getFluidAmount(),oxygen.getSpace());if(room>0){double earned=io.github.astelev.around_planet.compat.DiffuserPhotosynthesis.allocate(level,scan.plants,Math.max(0,room-credit));credit+=earned;int n=Math.min(room,(int)Math.floor(credit+1e-9));if(n>0){converted=regenerate(n);credit-=converted;}}}
            // Sunlight is never banked beyond the sub-mB fraction of an actual conversion.
            credit=Double.isFinite(credit)?Math.clamp(credit,0,.999999999):0;changed();
        }
        if(dirty&&now%10==0&&present()){dirty=false;var state=level.getBlockState(owner.getBlockPos());level.sendBlockUpdated(owner.getBlockPos(),state,state,2);}
    }
    public double concentration(){return volume<=0?0:Math.min(100,100.0*carbon.getFluidAmount()/(volume*1000.0));}
    public void save(CompoundTag n,HolderLookup.Provider r){n.putBoolean("AroundPlanetAirMode",BreathingGases.breathable(oxygen.getFluid())?BreathingGases.air(oxygen.getFluid()):airMode);n.put("AroundPlanetCarbon",carbon.writeToNBT(r,new CompoundTag()));n.putDouble("AroundPlanetPhotoCredit",credit);n.putDouble("AroundPlanetPlantUnits",units);n.putDouble("AroundPlanetLitPlantUnits",litUnits);n.putInt("AroundPlanetRoomVolume",volume);n.putInt("AroundPlanetPhotoRate",converted);n.putInt("AroundPlanetOxygenConsumption",consumed);}
    public void load(CompoundTag n,HolderLookup.Provider r){airMode=n.getBoolean("AroundPlanetAirMode");BreathingGases.migrate(oxygen);remember(oxygen.getFluid());carbon.readFromNBT(r,n.getCompound("AroundPlanetCarbon"));if(carbon.getFluidAmount()>carbon.getCapacity())carbon.setFluid(carbon.getFluid().copyWithAmount(carbon.getCapacity()));credit=n.getDouble("AroundPlanetPhotoCredit");credit=Double.isFinite(credit)?Math.clamp(credit,0,.999999999):0;units=n.getDouble("AroundPlanetPlantUnits");if(!Double.isFinite(units)||units<0)units=0;litUnits=n.getDouble("AroundPlanetLitPlantUnits");if(!Double.isFinite(litUnits)||litUnits<0)litUnits=0;volume=Math.max(0,n.getInt("AroundPlanetRoomVolume"));converted=Math.max(0,n.getInt("AroundPlanetPhotoRate"));consumed=Math.max(0,n.getInt("AroundPlanetOxygenConsumption"));}
}
