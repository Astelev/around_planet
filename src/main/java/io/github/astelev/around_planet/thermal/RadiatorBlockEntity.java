package io.github.astelev.around_planet.thermal;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
public final class RadiatorBlockEntity extends BlockEntity {
 public final HeatBuffer heat=new HeatBuffer();public double removed;
 public RadiatorBlockEntity(BlockPos p,BlockState s){super(ThermalRegistry.RADIATOR_TYPE.get(),p,s);}
 public void cool(){var environment=RadiatorEnvironment.at(level,worldPosition);int open=0;for(var face:Direction.values()){var p=worldPosition.relative(face);if(level.hasChunkAt(p)&&!level.getBlockState(p).isFaceSturdy(level,p,face.getOpposite()))open++;}removed=heat.remove(Math.max(0,heat.value()-environment.ambient())*environment.rate()*open/6d,environment.ambient());if(level.getGameTime()%10==0)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);}
 public static void tick(net.minecraft.world.level.Level l,BlockPos p,BlockState s,RadiatorBlockEntity be){ThermalRuntime.add(be);}
 @Override public void onLoad(){super.onLoad();ThermalRuntime.add(this);}
 @Override public void setRemoved(){ThermalRuntime.remove(this);super.setRemoved();}
 @Override public void onChunkUnloaded(){ThermalRuntime.remove(this);super.onChunkUnloaded();}
 @Override protected void saveAdditional(CompoundTag n,HolderLookup.Provider r){super.saveAdditional(n,r);n.putDouble("Heat",heat.value());n.putDouble("Removed",removed);}
 @Override protected void loadAdditional(CompoundTag n,HolderLookup.Provider r){super.loadAdditional(n,r);heat.set(n.contains("Heat")?n.getDouble("Heat"):23);removed=n.getDouble("Removed");}
 @Override public CompoundTag getUpdateTag(HolderLookup.Provider r){return saveWithoutMetadata(r);}
 @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
}
