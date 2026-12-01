package io.github.astelev.around_planet.gas;

import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.IMultiBlockEntityContainer;
import io.github.astelev.around_planet.PlanetConfig;
import net.minecraft.core.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import java.util.*;

public final class PressureTankBlockEntity extends KineticBlockEntity implements IMultiBlockEntityContainer.Fluid,net.minecraft.world.MenuProvider{
 public static final int CAPACITY=8000;
 private BlockPos controller,lastPos;private int width=1,height=1;
 public boolean connectivityDirty=true,adiabatic;
 public double kelvin=GasThermodynamics.REFERENCE_K,fraction=1;
 public float driveSpeed;public int progress,recipeTicks,status;private String job="";
 private boolean rupturing,environmentDirty=true,syncPending=true,rebasing;private GasProcessingRecipe activeRecipe;private String recipeSignature="";private int lastSignal=-1;
 private double renderFrom=1;private long renderAt;private boolean gotPacket;
 public final FluidTank tank=new FluidTank(CAPACITY){protected void onContentsChanged(){syncPending=true;setChanged();}};
 public final IFluidHandler fluids=new IFluidHandler(){
   private FluidTank tank(){var c=getControllerBE();return c==null?null:c.tank;}
   public int getTanks(){return 1;}
   public FluidStack getFluidInTank(int i){var t=tank();return t==null?FluidStack.EMPTY:t.getFluid();}
   public int getTankCapacity(int i){var t=tank();return t==null?0:t.getCapacity();}
   public boolean isFluidValid(int i,FluidStack s){return true;}
   public int fill(FluidStack s,FluidAction a){var c=getControllerBE();if(c==null)return 0;int before=c.tank.getFluidAmount();int added=c.tank.fill(s,a);if(a.execute()&&added>0){c.refreshEnvironment();c.kelvin=c.adiabatic?(before*c.kelvin+added*GasThermodynamics.REFERENCE_K)/(before+added):c.targetK;}return added;}
   public FluidStack drain(FluidStack s,FluidAction a){var t=tank();return t==null?FluidStack.EMPTY:t.drain(s,a);}
   public FluidStack drain(int amount,FluidAction a){var t=tank();return t==null?FluidStack.EMPTY:t.drain(amount,a);}
 };
 public PressureTankBlockEntity(BlockPos p,BlockState s){super(PressureTankRegistry.TYPE.get(),p,s);lastPos=p;}
 @Override public void initialize(){rebaseForPosition();super.initialize();}
 /** Sable/Dimensional Sable copy plots as a rigid coordinate translation. Rebase all links atomically. */
 private void rebaseForPosition(){
   if(level==null||lastPos==null||worldPosition.equals(lastPos)||rebasing)return;
   rebasing=true;try{
     var shift=worldPosition.subtract(lastPos);var root=(controller==null?lastPos:controller).offset(shift);
     for(int x=0;x<width;x++)for(int y=0;y<height;y++)for(int z=0;z<width;z++)if(part(root.offset(x,y,z)) instanceof PressureTankBlockEntity member&&member.lastPos!=null&&!member.worldPosition.equals(member.lastPos)){
       if(member.controller!=null)member.controller=member.controller.offset(member.worldPosition.subtract(member.lastPos));
       member.lastPos=member.worldPosition;member.connectivityDirty=true;member.environmentDirty=true;
     }
     if(!worldPosition.equals(lastPos)){if(controller!=null)controller=controller.offset(shift);lastPos=worldPosition;}
     connectivityDirty=true;environmentDirty=true;setChanged();
   }finally{rebasing=false;}
 }

 @Override public void tick(){if(isRemoved())return;super.tick();if(level==null||level.isClientSide||rupturing)return;if(connectivityDirty){connectivityDirty=false;if(isController())rebuildConnectivity();}
   if(!isController())return;
   double oldF=fraction,oldT=kelvin;float oldSpeed=driveSpeed;boolean oldMode=adiabatic;int oldProgress=progress,oldStatus=status;
   if(environmentDirty||level.getGameTime()%10==0){refreshEnvironment();environmentDirty=false;}
   advancePiston();
   if(pressure()>PlanetConfig.GAS_MAX_PRESSURE.get()){rupture();return;}
   transform();
   if(pressure()>PlanetConfig.GAS_MAX_PRESSURE.get()){rupture();return;}
   if(oldF!=fraction||oldT!=kelvin||oldSpeed!=driveSpeed||oldMode!=adiabatic||oldProgress!=progress||oldStatus!=status){setChanged();syncPending=true;}
   if(syncPending&&level.getGameTime()%5==0){sendData();syncPending=false;}
   int signal=(int)Math.clamp(Math.floor(pressure()/PlanetConfig.GAS_MAX_PRESSURE.get()*15),0,15);
   if(signal!=lastSignal){lastSignal=signal;for(var p:memberPositions())level.updateNeighbourForOutputSignal(p,getBlockState().getBlock());}
 }
 /** Native Create handles geometry/amounts; retain thermal energy and physical volume across regrouping. */
 public void rebuildConnectivity(){
   if(level==null||level.isClientSide)return;
   record Cell(double amount,double kelvin,double fraction){}
   var before=new HashMap<BlockPos,Cell>();var seen=new HashSet<BlockPos>();int maxHeight=getMaxLength(Direction.Axis.Y,3);
   for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)for(int y=-maxHeight;y<=maxHeight;y++){
     if(!(part(worldPosition.offset(x,y,z)) instanceof PressureTankBlockEntity member))continue;
     var c=member.getControllerBE();if(c==null||!seen.add(c.worldPosition))continue;
     int amount=c.tank.getFluidAmount(),slot=0;
     for(int yy=0;yy<c.height;yy++)for(int xx=0;xx<c.width;xx++)for(int zz=0;zz<c.width;zz++){
       var p=c.worldPosition.offset(xx,yy,zz);double allocated=Math.clamp(amount-(long)slot++*CAPACITY,0,CAPACITY);
       if(part(p) instanceof PressureTankBlockEntity)before.put(p,new Cell(allocated,c.kelvin,c.fraction));
     }
   }
   ConnectivityHandler.formMulti(this);
   var after=Collections.newSetFromMap(new IdentityHashMap<PressureTankBlockEntity,Boolean>());
   for(var p:before.keySet())if(part(p) instanceof PressureTankBlockEntity member){var c=member.getControllerBE();if(c!=null)after.add(c);}
   for(var c:after){double energy=0,amount=0,volume=0;int cells=0;
     for(var p:c.memberPositions()){var old=before.get(p);if(old!=null){energy+=old.amount*old.kelvin;amount+=old.amount;volume+=old.fraction;cells++;}else{volume+=1;cells++;}}
     if(amount>0)c.kelvin=Math.clamp(energy/amount,1,1e6);
     if(cells>0)c.fraction=Math.clamp(volume/cells,PlanetConfig.GAS_MIN_VOLUME.get(),1);
     c.environmentDirty=true;c.syncPending=true;c.setChanged();
   }
 }
 public void advancePiston(){
   double oldVolume=volume();driveSpeed=drive();
   fraction=Math.clamp(fraction-driveSpeed/60d*PlanetConfig.GAS_STROKE.get()/20,PlanetConfig.GAS_MIN_VOLUME.get(),1);
   if(adiabatic&&!tank.isEmpty())kelvin=GasThermodynamics.adiabatic(kelvin,oldVolume,volume(),PlanetConfig.GAS_GAMMA.get());
   else if(!adiabatic)kelvin=targetK;
 }
 private double targetK=GasThermodynamics.REFERENCE_K;
 public void environmentChanged(){environmentDirty=true;}
 public void refreshEnvironment(){
   boolean wool=true;double heat=0,cooling=0;boolean thermostat=false;
   for(int y=0;y<height;y++)for(int x=0;x<width;x++){
     wool&=woolAt(worldPosition.offset(-1,y,x))&&woolAt(worldPosition.offset(width,y,x))&&woolAt(worldPosition.offset(x,y,-1))&&woolAt(worldPosition.offset(x,y,width));
   }
   for(int x=0;x<width;x++)for(int z=0;z<width;z++){
     var p=worldPosition.offset(x,-1,z);if(!level.hasChunkAt(p)){wool=false;continue;}var s=level.getBlockState(p);
     double cold=s.is(Blocks.BLUE_ICE)?83:s.is(Blocks.PACKED_ICE)?53:s.is(Blocks.ICE)||s.is(Blocks.FROSTED_ICE)?33:0;
     if(cold>0){thermostat=true;cooling+=cold/(width*width);}
     float h=com.simibubi.create.api.boiler.BoilerHeater.findHeat(level,p,s);
     if(h==com.simibubi.create.api.boiler.BoilerHeater.NO_HEAT&&s.hasProperty(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL))h=com.simibubi.create.api.boiler.BoilerHeater.BLAZE_BURNER.getHeat(level,p,s);
     if(h>=com.simibubi.create.api.boiler.BoilerHeater.PASSIVE_HEAT){thermostat=true;heat+=h==0?.125:h;}
   }
   targetK=Math.max(1,GasThermodynamics.REFERENCE_K+heat*(1500-23)/18-cooling);
   adiabatic=wool&&!thermostat;
 }
 private boolean woolAt(BlockPos p){return level.hasChunkAt(p)&&level.getBlockState(p).is(BlockTags.WOOL);}
 private float drive(){float speed=0;int n=0;boolean positive=false,negative=false;
   for(int x=0;x<width;x++)for(int z=0;z<width;z++)if(part(worldPosition.offset(x,height-1,z)) instanceof PressureTankBlockEntity be){float rpm=be.getSpeed();if(rpm!=0){positive|=rpm>0;negative|=rpm<0;speed+=rpm;n++;}}
   return positive&&negative||n==0?0:speed/n;
 }
 public double volume(){return 8d*width*width*height*fraction;}
 public double pressure(){return GasThermodynamics.pressure(tank.getFluidAmount(),volume(),kelvin);}
 private void transform(){
   if(tank.isEmpty()){progress=0;job="";recipeTicks=0;status=0;return;}
   var found=level.getRecipeManager().getAllRecipesFor(GasRecipeRegistry.TYPE.get()).stream().filter(h->h.value().accepts(tank.getFluid(),pressure(),kelvin-273.15)).sorted(java.util.Comparator.comparing(h->h.id().toString())).findFirst().orElse(null);
   if(found==null){progress=0;job="";recipeTicks=0;status=0;return;}
   var r=found.value();if(activeRecipe!=r){recipeSignature=found.id()+"|"+GasProcessingRecipe.CODEC.codec().encodeStart(net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE,level.registryAccess()),r).getOrThrow();activeRecipe=r;}String signature=recipeSignature;
   if(!signature.equals(job)){job=signature;progress=0;}recipeTicks=r.ticks();
   long amount=GasThermodynamics.convertedAmount(tank.getFluidAmount(),r.output().getAmount());
   if(amount<=0||amount>tank.getCapacity()||!GasThermodynamics.exactBatch(tank.getFluidAmount(),r.output().getAmount())){status=2;return;}
   status=1;if(++progress<r.ticks())return;
   tank.setFluid(r.output().copyWithAmount((int)amount));
   progress=0;job="";setChanged();sendData();
 }
 public boolean isRupturing(){return rupturing;}
 public java.util.List<BlockPos> memberPositions(){var root=getControllerBE();if(root==null)return java.util.List.of();var result=new ArrayList<BlockPos>();for(int x=0;x<root.width;x++)for(int y=0;y<root.height;y++)for(int z=0;z<root.width;z++){var p=root.worldPosition.offset(x,y,z);if(part(p) instanceof PressureTankBlockEntity be&&be.getController().equals(root.worldPosition))result.add(p);}return result;}
 public void rupture(){
   if(rupturing||level==null||level.isClientSide)return;var members=new ArrayList<BlockPos>();
   for(int x=0;x<width;x++)for(int y=0;y<height;y++)for(int z=0;z<width;z++)if(part(worldPosition.offset(x,y,z)) instanceof PressureTankBlockEntity be){be.rupturing=true;be.connectivityDirty=false;be.tank.setFluid(FluidStack.EMPTY);members.add(be.getBlockPos());}
   var center=worldPosition.getCenter().add((width-1)/2d,(height-1)/2d,(width-1)/2d);
   for(var p:members)level.removeBlock(p,false);
   level.explode(null,center.x,center.y,center.z,(float)(2+Math.min(4,Math.cbrt(members.size())*.5)),net.minecraft.world.level.Level.ExplosionInteraction.BLOCK);
 }
 private BlockEntity part(BlockPos p){return level!=null&&level.hasChunkAt(p)?level.getBlockEntity(p):null;}
 public BlockPos getController(){return controller==null?worldPosition:controller;}
 @SuppressWarnings("unchecked") public PressureTankBlockEntity getControllerBE(){rebaseForPosition();return isController()?this:part(controller) instanceof PressureTankBlockEntity be&&be.isController()?be:null;}
 public boolean isController(){return controller==null||worldPosition.equals(controller);}
 public void setController(BlockPos p){controller=p;invalidateCapabilities();setChanged();sendData();}
 public void removeController(boolean keepFluids){controller=null;width=height=1;if(!keepFluids)setTankSize(0,1);connectivityDirty=true;notifyMultiUpdated();}
 public BlockPos getLastKnownPos(){return lastPos;}
 public void preventConnectivityUpdate(){connectivityDirty=false;}
 public void notifyMultiUpdated(){
   environmentDirty=true;invalidateRenderBoundingBox();
   // A moving/removing tank can still be referenced by an in-flight split. It must
   // never recreate a source block or overwrite the replacement using cached state.
   if(level==null||isRemoved()||level.getBlockEntity(worldPosition)!=this||!level.getBlockState(worldPosition).is(PressureTankRegistry.BLOCK.get()))return;
   var s=level.getBlockState(worldPosition).setValue(PressureTankBlock.BOTTOM,worldPosition.getY()==getController().getY()).setValue(PressureTankBlock.TOP,worldPosition.getY()==getController().getY()+height-1);
   if(s!=getBlockState())level.setBlock(worldPosition,s,3);invalidateCapabilities();setChanged();sendData();
 }
 public Direction.Axis getMainConnectionAxis(){return Direction.Axis.Y;}
 public int getMaxLength(Direction.Axis axis,int width){return axis==Direction.Axis.Y?Math.min(32,com.simibubi.create.content.fluids.tank.FluidTankBlockEntity.getMaxHeight()):3;}
 public int getMaxWidth(){return 3;}
 public int getHeight(){return height;}public void setHeight(int n){height=n;}
 public int getWidth(){return width;}public void setWidth(int n){width=n;}
 public boolean hasTank(){return true;}public int getTankSize(int i){return CAPACITY;}
 public void setTankSize(int i,int n){tank.setCapacity(CAPACITY*n);if(tank.getFluidAmount()>tank.getCapacity())tank.drain(tank.getFluidAmount()-tank.getCapacity(),IFluidHandler.FluidAction.EXECUTE);syncPending=true;}
 public net.neoforged.neoforge.fluids.IFluidTank getTank(int i){return tank;}
 public FluidStack getFluid(int i){return tank.getFluid().copy();}
 private record Thermal(double kelvin,double fraction){}
 public Object getExtraData(){return new Thermal(kelvin,fraction);}
 public Object modifyExtraData(Object data){return data;}
 public void setExtraData(Object data){if(data instanceof Thermal t){kelvin=t.kelvin;fraction=t.fraction;}}
 @Override public boolean addToGoggleTooltip(java.util.List<Component> lines,boolean sneaking){super.addToGoggleTooltip(lines,sneaking);var c=getControllerBE();if(c!=null){lines.add(Component.translatable("around_planet.gas.reading",String.format(java.util.Locale.ROOT,"%.3f",c.pressure()),String.format(java.util.Locale.ROOT,"%.2f",c.kelvin-273.15),String.format(java.util.Locale.ROOT,"%.3f",c.volume()),c.tank.getFluidAmount()/1000d));lines.add(Component.translatable(c.adiabatic?"around_planet.gas.adiabatic":"around_planet.gas.isothermal"));}return true;}
 @Override protected void write(CompoundTag n,HolderLookup.Provider r,boolean packet){super.write(n,r,packet);if(controller!=null)n.putLong("Controller",controller.asLong());n.putLong("LastPos",lastPos.asLong());n.putInt("Width",width);n.putInt("Size",width);n.putInt("Height",height);n.put("Fluid",tank.writeToNBT(r,new CompoundTag()));n.putDouble("Kelvin",kelvin);n.putDouble("Fraction",fraction);n.putBoolean("Adiabatic",adiabatic);n.putInt("Progress",progress);n.putString("Job",job);}
 @Override protected void read(CompoundTag n,HolderLookup.Provider r,boolean packet){super.read(n,r,packet);double previous=renderFraction(0);controller=n.contains("Controller")?BlockPos.of(n.getLong("Controller")):null;lastPos=n.contains("LastPos")?BlockPos.of(n.getLong("LastPos")):worldPosition;width=Math.clamp(n.getInt("Width"),1,3);height=Math.clamp(n.getInt("Height"),1,32);tank.setCapacity(isController()?CAPACITY*width*width*height:CAPACITY);tank.readFromNBT(r,n.getCompound("Fluid"));double t=n.getDouble("Kelvin"),f=n.getDouble("Fraction");kelvin=Double.isFinite(t)&&t>=1?Math.min(t,1e6):GasThermodynamics.REFERENCE_K;fraction=Double.isFinite(f)&&f>0?Math.clamp(f,.0001,1):1;invalidateRenderBoundingBox();environmentDirty=true;activeRecipe=null;adiabatic=n.getBoolean("Adiabatic");progress=Math.clamp(n.getInt("Progress"),0,72000);job=n.getString("Job");if(packet){renderFrom=gotPacket?previous:fraction;renderAt=level==null?0:level.getGameTime();gotPacket=true;}}
 public double renderFraction(float partial){if(level==null||!level.isClientSide)return fraction;return net.minecraft.util.Mth.lerp(Math.clamp((level.getGameTime()-renderAt+partial)/5d,0,1),renderFrom,fraction);}
 @Override protected AABB createRenderBoundingBox(){return new AABB(worldPosition).expandTowards(width-1,height-1,width-1);}
 public Component getDisplayName(){return Component.translatable("block.around_planet.pressure_tank");}
 public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id,net.minecraft.world.entity.player.Inventory inv,net.minecraft.world.entity.player.Player player){return new PressureTankMenu(id,inv,this);}
}
