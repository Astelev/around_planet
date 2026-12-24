package io.github.astelev.around_planet.radio;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
public final class RadioRelayBlockEntity extends BlockEntity {
 public static final int PAIRS=16;
 private UUID id=UUID.randomUUID();private String label="";private boolean hidden;private int range;
 private final ItemStack[] frequencies=new ItemStack[PAIRS*2];
 public RadioRelayBlockEntity(BlockPos pos,BlockState state){super(RadioRegistry.TYPE.get(),pos,state);Arrays.fill(frequencies,ItemStack.EMPTY);range=RadioConfig.SPEC.isLoaded()?RadioConfig.initialRange():131072;}
 public UUID id(){return id;}void freshId(){id=UUID.randomUUID();setChanged();}
 public String label(){return label;}public boolean hidden(){return hidden;}public int range(){return Math.min(range,RadioConfig.MAX_RANGE.get());}
 public ItemStack frequency(int i){return frequencies[i].copy();}
 public void frequency(int i,ItemStack value){if(i<0||i>=PAIRS*2)return;frequencies[i]=value.copyWithCount(1);changed();}
 public void configure(String name,int distance,boolean stealth){label=name.replaceAll("[\\p{Cntrl}]","").strip();if(label.length()>64)label=label.substring(0,64);range=Math.clamp(distance,0,RadioConfig.MAX_RANGE.get());hidden=stealth;changed();}
 private void changed(){setChanged();if(level instanceof net.minecraft.server.level.ServerLevel server){RadioRuntime.changed(this);server.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);}}
 @Override public void onLoad(){super.onLoad();if(level instanceof net.minecraft.server.level.ServerLevel)RadioRuntime.add(this);}
 @Override public void onChunkUnloaded(){RadioRuntime.remove(this,false);super.onChunkUnloaded();}
 @Override public void setRemoved(){RadioRuntime.remove(this,false);super.setRemoved();}
 @Override protected void saveAdditional(CompoundTag n,HolderLookup.Provider r){super.saveAdditional(n,r);n.putUUID("RelayId",id);n.putString("RelayName",label);n.putBoolean("Hidden",hidden);n.putInt("Range",range);for(int i=0;i<frequencies.length;i++)if(!frequencies[i].isEmpty())n.put("Frequency"+i,frequencies[i].save(r));}
 @Override protected void loadAdditional(CompoundTag n,HolderLookup.Provider r){super.loadAdditional(n,r);id=n.hasUUID("RelayId")?n.getUUID("RelayId"):UUID.randomUUID();label=n.getString("RelayName");if(label.length()>64)label=label.substring(0,64);hidden=n.getBoolean("Hidden");range=n.contains("Range")?Math.clamp(n.getInt("Range"),0,2000000):131072;for(int i=0;i<frequencies.length;i++)frequencies[i]=n.contains("Frequency"+i)?ItemStack.parseOptional(r,n.getCompound("Frequency"+i)):ItemStack.EMPTY;}
 @Override public CompoundTag getUpdateTag(HolderLookup.Provider r){return saveWithoutMetadata(r);}
 @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
}
