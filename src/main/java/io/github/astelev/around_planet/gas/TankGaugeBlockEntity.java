package io.github.astelev.around_planet.gas;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class TankGaugeBlockEntity extends BlockEntity implements MenuProvider,com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation {
    public double threshold,reading;
    public double rangeZero=0,rangeFull=1e12;private int output;
    public int signal(){return kind()==GaugeKind.DOSIMETER?output:getBlockState().getValue(TankGaugeBlock.POWERED)?15:0;}
    public boolean below,valid;
    private double sentReading=Double.NaN;private boolean sentValid;
    public TankGaugeBlockEntity(BlockPos pos,BlockState state){super(PressureTankRegistry.GAUGE_TYPE.get(),pos,state);threshold=kind().defaultThreshold;below=kind().defaultBelow;}
    public GaugeKind kind(){return ((TankGaugeBlock)getBlockState().getBlock()).kind;}
    public PressureTankBlockEntity tank(){
        if(level==null)return null;var face=getBlockState().getValue(TankGaugeBlock.FACING);
        var near=worldPosition.relative(face.getOpposite());var far=near.relative(face.getOpposite());
        if(!level.hasChunkAt(near))return null;
        if(level.getBlockState(near).is(net.minecraft.tags.BlockTags.WOOL)&&!level.hasChunkAt(far))return null;
        var pos=TankGaugeBlock.tankPosition(level,worldPosition,face);
        return pos!=null&&level.getBlockEntity(pos) instanceof PressureTankBlockEntity be?be.getControllerBE():null;
    }
    public static void tick(Level level,BlockPos pos,BlockState state,TankGaugeBlockEntity be){be.sample();}
    public void sample(){
        if(level==null||level.isClientSide||isRemoved()||level.getBlockEntity(worldPosition)!=this)return;
        if(kind()==GaugeKind.DOSIMETER){valid=true;reading=io.github.astelev.around_planet.radiation.RadiationSources.measure(level,worldPosition,4);}
        else{var tank=tank();valid=tank!=null&&!tank.isRemoved();reading=valid?(kind()==GaugeKind.BAROMETER?tank.pressure():tank.kelvin-273.15):0;if(!valid&&kind()==GaugeKind.THERMOMETER){var p=TankGaugeBlock.probePosition(level,worldPosition,getBlockState().getValue(TankGaugeBlock.FACING),kind());valid=p!=null&&level.hasChunkAt(p)&&level.getBlockState(p).is(io.github.astelev.around_planet.thermal.ThermalRegistry.CONDUCTOR.get())&&io.github.astelev.around_planet.thermal.ThermalNetworks.hasMachines(level,p);if(valid)reading=io.github.astelev.around_planet.thermal.ThermalNetworks.temperature(level,p);}}
        if(!Double.isFinite(reading)){valid=false;reading=0;}
        int nextOutput=valid?(kind()==GaugeKind.DOSIMETER?GaugeKind.rangeSignal(reading,rangeZero,rangeFull):kind().active(reading,threshold,below)?15:0):0;boolean changed=output!=nextOutput;output=nextOutput;boolean powered=output>0;var state=getBlockState();
        if(state.getValue(TankGaugeBlock.POWERED)!=powered){
            var next=state.setValue(TankGaugeBlock.POWERED,powered);level.setBlock(worldPosition,next,3);TankGaugeBlock.notifyPower(level,worldPosition,next);
        }
        if(changed){setChanged();TankGaugeBlock.notifyPower(level,worldPosition,getBlockState());sync();}
        if(sentValid!=valid||(level.getGameTime()%8==0&&Double.compare(sentReading,reading)!=0))sync();
    }
    public boolean configureRange(double zero,double full){if(kind()!=GaugeKind.DOSIMETER||!GaugeKind.validRange(zero,full)||level==null||level.isClientSide||isRemoved()||level.getBlockEntity(worldPosition)!=this)return false;rangeZero=zero;rangeFull=full;setChanged();sample();sync();return true;}
    public boolean configure(double value,boolean below){
        if(kind()==GaugeKind.DOSIMETER)return configureRange(below?value:0,below?0:value);
        if(!kind().valid(value)||level==null||level.isClientSide||isRemoved()||level.getBlockEntity(worldPosition)!=this)return false;
        threshold=value;this.below=below;setChanged();sample();sync();return true;
    }
    private void sync(){sentValid=valid;sentReading=reading;level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);}
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider lookup){super.saveAdditional(tag,lookup);tag.putDouble("RangeZero",rangeZero);tag.putDouble("RangeFull",rangeFull);tag.putInt("Signal",output);tag.putDouble("Threshold",threshold);tag.putBoolean("Below",below);tag.putDouble("Reading",reading);tag.putBoolean("Valid",valid);}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider lookup){
        super.loadAdditional(tag,lookup);double value=tag.getDouble("Threshold");threshold=tag.contains("Threshold")&&kind().valid(value)?value:kind().defaultThreshold;
        below=tag.contains("Below")?tag.getBoolean("Below"):kind().defaultBelow;double read=tag.getDouble("Reading");reading=Double.isFinite(read)?read:0;valid=tag.getBoolean("Valid");double zero=tag.contains("RangeZero")?tag.getDouble("RangeZero"):below?threshold:0,full=tag.contains("RangeFull")?tag.getDouble("RangeFull"):below?0:threshold;rangeZero=GaugeKind.validRange(zero,full)?zero:0;rangeFull=GaugeKind.validRange(zero,full)?full:1e12;output=Math.clamp(tag.getInt("Signal"),0,15);
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup){return saveWithoutMetadata(lookup);}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
    @Override public boolean addToGoggleTooltip(java.util.List<Component> lines,boolean sneaking){
        lines.add(getDisplayName());lines.add(valid?Component.translatable("around_planet.gauge.reading",formatReading(reading),unit()):missingTarget());
        if(kind()==GaugeKind.DOSIMETER){lines.add(Component.translatable("around_planet.gauge.range_zero",formatReading(rangeZero)));lines.add(Component.translatable("around_planet.gauge.range_full",formatReading(rangeFull)));lines.add(Component.translatable("around_planet.gauge.signal",signal()));return true;}
        lines.add(Component.translatable("around_planet.gauge.threshold",below?"≤":"≥",formatReading(threshold),unit()));return true;
    }
    public Component missingTarget(){return Component.translatable(kind()==GaugeKind.THERMOMETER?"around_planet.gauge.no_temperature":"around_planet.gauge.no_tank");}
    public String formatReading(double value){return kind()==GaugeKind.DOSIMETER?String.format(java.util.Locale.ROOT,"%.3g",value):format(value);}
    public static String format(double value){return String.format(java.util.Locale.ROOT,"%.2f",value);}
    public String unit(){return kind()==GaugeKind.BAROMETER?"atm":kind()==GaugeKind.DOSIMETER?"Bq":"°C";}
    @Override public Component getDisplayName(){return Component.translatable("block.around_planet."+kind().id);}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){return new TankGaugeMenu(id,inventory,this,threshold,below);}
}
