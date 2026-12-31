package io.github.astelev.around_planet.solar;

import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

public final class SolarPanelEntity extends BlockEntity {
    private static final int CAPACITY=4000;
    private static final int SAMPLE_TICKS=10;
    private static final WeakHashMap<Level,Object> TOPOLOGY=new WeakHashMap<>();

    private static final class Sheet {
        final Object revision;
        final int count;
        final LinkedHashSet<SolarPanelEntity> charged=new LinkedHashSet<>();
        final LinkedHashSet<SolarPanelEntity> available=new LinkedHashSet<>();
        long energy;

        Sheet(Object revision,LinkedHashSet<SolarPanelEntity> panels){
            this.revision=revision;
            count=panels.size();
            for(var panel:panels)changed(panel,0);
        }

        void changed(SolarPanelEntity panel,int previous){
            energy+=panel.stored-previous;
            if(panel.stored>0)charged.add(panel);else charged.remove(panel);
            if(panel.stored<CAPACITY)available.add(panel);else available.remove(panel);
        }
    }
    private Sheet sheet;
    private int stored;
    private double fraction;
    private double generation;
    private int displayedTenths;

    final IEnergyStorage port=new IEnergyStorage(){
        @Override public int receiveEnergy(int amount,boolean simulate){return 0;}
        @Override public boolean canReceive(){return false;}
        @Override public boolean canExtract(){return !isRemoved();}
        @Override public int getMaxEnergyStored(){
            var connected=network();
            return connected==null?0:(int)Math.min(Integer.MAX_VALUE,(long)CAPACITY*connected.count);
        }
        @Override public int getEnergyStored(){
            var connected=network();
            return connected==null?0:(int)Math.min(Integer.MAX_VALUE,connected.energy);
        }
        @Override public int extractEnergy(int amount,boolean simulate){
            var connected=network();
            if(connected==null)return 0;
            int extracted=(int)Math.min(Math.max(0,amount),connected.energy);
            if(!simulate){
                int remaining=extracted;
                while(remaining>0){
                    var panel=connected.charged.getFirst();
                    int used=Math.min(remaining,panel.stored);
                    panel.changeEnergy(-used);
                    remaining-=used;
                }
            }
            return extracted;
        }
    };

    public SolarPanelEntity(BlockPos pos,BlockState state){super(SolarPanelRegistry.TYPE.get(),pos,state);}

    private Sheet network(){
        if(isRemoved() || !(level instanceof ServerLevel))return null;
        var revision=TOPOLOGY.computeIfAbsent(level,key->new Object());
        if(sheet!=null && sheet.revision==revision)return sheet;
        var visited=new LinkedHashSet<SolarPanelEntity>();
        var pending=new ArrayDeque<SolarPanelEntity>();
        visited.add(this);
        pending.add(this);
        while(!pending.isEmpty()){
            var panel=pending.removeFirst();
            var state=panel.getBlockState();
            for(var direction:Direction.values()){
                var adjacent=panel.worldPosition.relative(direction);
                if(!level.hasChunkAt(adjacent) || !(level.getBlockEntity(adjacent) instanceof SolarPanelEntity next)
                        || next.isRemoved())continue;
                var nextState=next.getBlockState();
                if(touches(state,nextState,direction) && visited.add(next))pending.add(next);
            }
        }
        // Each panel retains its own saved energy, so merge, split and unload need no energy migration.
        var connected=new Sheet(revision,visited);
        for(var panel:visited)panel.sheet=connected;
        return connected;
    }

    static boolean touches(BlockState first,BlockState second,Direction edge){
        var a=SolarPanelBlock.facing(first).getAxis();
        var b=SolarPanelBlock.facing(second).getAxis();
        int startA=SolarPanelBlock.thicknessStart(first);
        int startB=SolarPanelBlock.thicknessStart(second);
        if(a==b)return a!=edge.getAxis() && startA==startB;
        // A folded edge can meet the other panel only if its plate reaches the shared boundary.
        boolean positive=edge.getAxisDirection()==Direction.AxisDirection.POSITIVE;
        if(a==edge.getAxis())return startA==(positive?14:0);
        if(b==edge.getAxis())return startB==(positive?0:14);
        return false;
    }

    private int store(int amount){
        int accepted=Math.min(amount,CAPACITY-stored);
        if(accepted>0)changeEnergy(accepted);
        return accepted;
    }

    private void changeEnergy(int delta){
        int previous=stored;
        stored+=delta;
        if(sheet!=null)sheet.changed(this,previous);
        setChanged();
    }

    public static void tick(Level level,BlockPos pos,BlockState state,SolarPanelEntity panel){
        if(!(level instanceof ServerLevel server))return;
        if(Math.floorMod(level.getGameTime()+pos.asLong(),SAMPLE_TICKS)==0){
            panel.generation=SolarExposure.output(server,pos,SolarPanelBlock.facing(state));
            int tenths=(int)Math.round(panel.generation*10);
            if(tenths!=panel.displayedTenths){
                panel.displayedTenths=tenths;
                level.sendBlockUpdated(pos,state,state,2);
            }
        }
        if(panel.generation>0){
            double produced=panel.fraction+panel.generation;
            int whole=(int)produced;
            panel.fraction=produced-whole;
            int overflow=whole-panel.store(whole);
            if(overflow>0){
                var connected=panel.network();
                while(connected!=null && overflow>0 && !connected.available.isEmpty()){
                    overflow-=connected.available.getFirst().store(overflow);
                }
            }
        }

        for(var side:Direction.values()){
            var adjacent=pos.relative(side);
            if(!level.hasChunkAt(adjacent))continue;
            var neighbor=level.getBlockState(adjacent);
            if(neighbor.isAir() || neighbor.is(SolarPanelRegistry.BLOCK.get()))continue;
            var target=level.getCapability(Capabilities.EnergyStorage.BLOCK,adjacent,side.getOpposite());
            if(target==null || !target.canReceive())continue;
            int available=panel.port.getEnergyStored();
            if(available>0)panel.port.extractEnergy(target.receiveEnergy(available,false),false);
        }
    }

    @Override public void onLoad(){super.onLoad();invalidate();}
    @Override public void setRemoved(){invalidate();super.setRemoved();}
    @Override public void onChunkUnloaded(){invalidate();super.onChunkUnloaded();}
    @Override public void setBlockState(BlockState state){super.setBlockState(state);invalidate();}

    private void invalidate(){
        sheet=null;
        if(level instanceof ServerLevel)TOPOLOGY.remove(level);
    }

    public double productionForDisplay(){return displayedTenths/10.0;}

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup){
        var tag=super.getUpdateTag(lookup);
        tag.putInt("ProductionTenths",displayedTenths);
        return tag;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider lookup){
        super.saveAdditional(tag,lookup);
        tag.putInt("Energy",stored);
        tag.putDouble("Fraction",fraction);
    }
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider lookup){
        super.loadAdditional(tag,lookup);
        int previous=stored;
        stored=Math.clamp(tag.getInt("Energy"),0,CAPACITY);
        if(sheet!=null)sheet.changed(this,previous);
        double saved=tag.getDouble("Fraction");
        fraction=Double.isFinite(saved) && saved>=0 && saved<1?saved:0;
        generation=0;
        displayedTenths=Math.max(0,tag.getInt("ProductionTenths"));
    }
}
