package io.github.astelev.around_planet.thermal;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
/** Insulated passive heat storage. No delayed controller, thermostat, or free heat supply. */
public final class ThermalAccumulatorBlockEntity extends BlockEntity {
 public final HeatBuffer heat=new HeatBuffer();
 public final ThermalContact contact=new ThermalContact(){public double value(){return heat.value();}public void set(double t){heat.set(t);}public double capacity(){return ThermalConfig.ACCUMULATOR_CAPACITY.get();}public Object identity(){return heat;}};
 public ThermalAccumulatorBlockEntity(BlockPos pos,BlockState state){super(ThermalRegistry.ACCUMULATOR_TYPE.get(),pos,state);}
 public static void tick(Level level,BlockPos pos,BlockState state,ThermalAccumulatorBlockEntity be){ThermalRuntime.add(be);if(level.getGameTime()%10==0)level.sendBlockUpdated(pos,state,state,2);}
 public net.minecraft.world.item.ItemStack stack(){var s=new net.minecraft.world.item.ItemStack(ThermalRegistry.ACCUMULATOR.get());var n=new CompoundTag();n.putDouble("Heat",heat.value());net.minecraft.world.item.BlockItem.setBlockEntityData(s,ThermalRegistry.ACCUMULATOR_TYPE.get(),n);return s;}
 @Override public void onLoad(){super.onLoad();ThermalRuntime.add(this);}
 @Override public void setRemoved(){ThermalRuntime.remove(this);super.setRemoved();}
 @Override public void onChunkUnloaded(){ThermalRuntime.remove(this);super.onChunkUnloaded();}
 @Override protected void saveAdditional(CompoundTag n,HolderLookup.Provider r){super.saveAdditional(n,r);n.putDouble("Heat",heat.value());}
 @Override protected void loadAdditional(CompoundTag n,HolderLookup.Provider r){super.loadAdditional(n,r);heat.set(n.contains("Heat")?n.getDouble("Heat"):23);}
 @Override public CompoundTag getUpdateTag(HolderLookup.Provider r){return saveWithoutMetadata(r);}
 @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
}
