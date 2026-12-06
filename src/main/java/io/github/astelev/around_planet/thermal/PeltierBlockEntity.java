package io.github.astelev.around_planet.thermal;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
public final class PeltierBlockEntity extends BlockEntity {
 public final HeatBuffer hot=new HeatBuffer(),cold=new HeatBuffer();
 public double a=23,b=23,output;private double remainder;
 public final Power energy=new Power();
 public final class Power extends net.neoforged.neoforge.energy.EnergyStorage {
  private Power(){super(80000,0,10000);}
  private void generate(int n){energy=Math.min(capacity,energy+Math.max(0,n));}
  private void restore(int n){energy=Math.clamp(n,0,capacity);}
  @Override public int extractEnergy(int amount,boolean simulate){int result=super.extractEnergy(amount,simulate);if(!simulate&&result>0)setChanged();return result;}
 }
 public PeltierBlockEntity(BlockPos p,BlockState s){super(ThermalRegistry.PELTIER_TYPE.get(),p,s);}
 public static void tick(Level l,BlockPos p,BlockState s,PeltierBlockEntity be){ThermalRuntime.add(be);
  for(var d:Direction.values()){var n=p.relative(d);if(!l.hasChunkAt(n))continue;var target=l.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,n,d.getOpposite());if(target==null||!target.canReceive())continue;int sent=target.receiveEnergy(be.energy.extractEnergy(10000,true),false);be.energy.extractEnergy(sent,false);}
  if(l.getGameTime()%10==0)l.sendBlockUpdated(p,s,s,2);
 }
 public void transferHeat(){double perUnit=ThermalConfig.FE_PER_UNIT.get(),conductance=ThermalConfig.CONDUCTANCE.get();double wanted=Math.abs(hot.value()-cold.value())*conductance;double efficiency=0;if(wanted>0&&perUnit>0){double room=Math.max(0,energy.getMaxEnergyStored()-energy.getEnergyStored()-remainder);efficiency=Math.min(ThermalConfig.CONVERSION.get(),Math.min(room,ThermalConfig.MAX_FE.get())/(wanted*perUnit));}double moved=hot.value()>=cold.value()?HeatBuffer.transfer(hot,cold,conductance,efficiency):HeatBuffer.transfer(cold,hot,conductance,efficiency);output=moved*efficiency*perUnit;double generated=remainder+output;int whole=(int)Math.floor(generated+1e-10);remainder=Math.max(0,generated-whole);energy.generate(whole);a=hot.value();b=cold.value();setChanged();}

 @Override public void onLoad(){super.onLoad();ThermalRuntime.add(this);}
 @Override public void setRemoved(){ThermalRuntime.remove(this);super.setRemoved();}
 @Override public void onChunkUnloaded(){ThermalRuntime.remove(this);super.onChunkUnloaded();}
 @Override protected void saveAdditional(CompoundTag n,HolderLookup.Provider r){super.saveAdditional(n,r);n.putInt("Energy",energy.getEnergyStored());n.putDouble("Remainder",remainder);n.putDouble("A",hot.value());n.putDouble("B",cold.value());n.putDouble("Output",output);}
 @Override protected void loadAdditional(CompoundTag n,HolderLookup.Provider r){super.loadAdditional(n,r);energy.restore(n.getInt("Energy"));remainder=Double.isFinite(n.getDouble("Remainder"))?Math.clamp(n.getDouble("Remainder"),0,.999999999):0;hot.set(n.contains("A")?n.getDouble("A"):23);cold.set(n.contains("B")?n.getDouble("B"):23);a=hot.value();b=cold.value();output=n.getDouble("Output");}
 @Override public CompoundTag getUpdateTag(HolderLookup.Provider r){return saveWithoutMetadata(r);}
 @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
}
