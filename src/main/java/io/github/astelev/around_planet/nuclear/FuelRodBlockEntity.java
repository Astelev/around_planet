package io.github.astelev.around_planet.nuclear;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
public final class FuelRodBlockEntity extends BlockEntity {
 private long born=-1;
 public FuelRodBlockEntity(BlockPos p,BlockState s){super(NuclearRegistry.ROD_TYPE.get(),p,s);}
 @Override public void onLoad(){super.onLoad();io.github.astelev.around_planet.radiation.RadiationRuntime.add(this);}
 @Override public void setRemoved(){io.github.astelev.around_planet.radiation.RadiationRuntime.remove(this);super.setRemoved();}
 public long born(){if(born<0&&level!=null&&!level.isClientSide){born=NuclearDecay.now(level);setChanged();level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);}return born;}
 public double decay(){return level==null?0:NuclearDecay.fraction(NuclearDecay.now(level),born(),io.github.astelev.around_planet.thermal.ThermalConfig.ROD_LIFE.get());}
 public io.github.astelev.around_planet.thermal.ThermalSources.Supply supply(){if(decay()>=1)return new io.github.astelev.around_planet.thermal.ThermalSources.Supply(0,23);boolean active=level.hasNeighborSignal(worldPosition);return new io.github.astelev.around_planet.thermal.ThermalSources.Supply(active?io.github.astelev.around_planet.thermal.ThermalConfig.ROD_ACTIVE_POWER.get():io.github.astelev.around_planet.thermal.ThermalConfig.ROD_PASSIVE_POWER.get(),active?(io.github.astelev.around_planet.compat.CreateNuclearIntegration.replacesUranium()?io.github.astelev.around_planet.thermal.ThermalConfig.CROWNS_ROD_TEMPERATURE.get():2800):100);}
 public static void tick(Level l,BlockPos p,BlockState s,FuelRodBlockEntity be){io.github.astelev.around_planet.radiation.RadiationRuntime.add(be);be.born();if(be.decay()>=1){l.removeBlock(p,false);io.github.astelev.around_planet.thermal.ThermalNetworks.invalidate(l);return;}boolean powered=l.hasNeighborSignal(p);if(s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED)!=powered)l.setBlockAndUpdate(p,s.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED,powered));}
 public net.minecraft.world.item.ItemStack stack(){var stack=new net.minecraft.world.item.ItemStack(NuclearRegistry.ROD.get());born();var tag=new CompoundTag();tag.putLong("BirthTick",born);net.minecraft.world.item.BlockItem.setBlockEntityData(stack,NuclearRegistry.ROD_TYPE.get(),tag);return stack;}
 @Override protected void saveAdditional(CompoundTag n,HolderLookup.Provider r){super.saveAdditional(n,r);n.putLong("BirthTick",born);}
 @Override protected void loadAdditional(CompoundTag n,HolderLookup.Provider r){super.loadAdditional(n,r);born=n.contains("BirthTick")?Math.max(-1,n.getLong("BirthTick")):-1;}
 @Override public CompoundTag getUpdateTag(HolderLookup.Provider r){return saveWithoutMetadata(r);}
 @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
}
