package io.github.astelev.around_planet.thermal;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
public final class PeltierBlockEntity extends BlockEntity {
 public double a=23,b=23,output;private double remainder;
 public final Power energy=new Power();
 public final class Power extends net.neoforged.neoforge.energy.EnergyStorage {
  private Power(){super(80000,0,10000);}
  private void generate(int n){energy=Math.min(capacity,energy+Math.max(0,n));}
  private void restore(int n){energy=Math.clamp(n,0,capacity);}
  @Override public int extractEnergy(int amount,boolean simulate){int result=super.extractEnergy(amount,simulate);if(!simulate&&result>0)setChanged();return result;}
 }
 public PeltierBlockEntity(BlockPos p,BlockState s){super(ThermalRegistry.PELTIER_TYPE.get(),p,s);}
 public static void tick(Level l,BlockPos p,BlockState s,PeltierBlockEntity be){var face=s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING);be.a=ThermalSources.at(l,p.relative(face));be.b=ThermalSources.at(l,p.relative(face.getOpposite()));be.output=ThermalMath.generation(be.a,be.b,ThermalConfig.FE_PER_DEGREE.get(),ThermalConfig.MAX_FE.get());double generated=be.remainder+be.output;int whole=(int)Math.floor(generated);be.remainder=generated-whole;be.energy.generate(whole);
  for(var d:Direction.values()){var n=p.relative(d);if(!l.hasChunkAt(n))continue;var target=l.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,n,d.getOpposite());if(target==null||!target.canReceive())continue;int sent=target.receiveEnergy(be.energy.extractEnergy(10000,true),false);be.energy.extractEnergy(sent,false);}
  if(whole>0)be.setChanged();if(l.getGameTime()%10==0)l.sendBlockUpdated(p,s,s,2);
 }
 @Override protected void saveAdditional(CompoundTag n,HolderLookup.Provider r){super.saveAdditional(n,r);n.putInt("Energy",energy.getEnergyStored());n.putDouble("Remainder",remainder);n.putDouble("A",a);n.putDouble("B",b);n.putDouble("Output",output);}
 @Override protected void loadAdditional(CompoundTag n,HolderLookup.Provider r){super.loadAdditional(n,r);energy.restore(n.getInt("Energy"));remainder=Double.isFinite(n.getDouble("Remainder"))?Math.clamp(n.getDouble("Remainder"),0,.999999999):0;a=n.getDouble("A");b=n.getDouble("B");output=n.getDouble("Output");}
 @Override public CompoundTag getUpdateTag(HolderLookup.Provider r){return saveWithoutMetadata(r);}
 @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
}
