package io.github.astelev.around_planet.fuel;
import io.github.astelev.around_planet.propulsion.*;
/** Register missing base masses; read effective density for thrust without overriding Pondus accounting. */
public final class FuelMassBridge {
 private static java.lang.reflect.Method fluidEntry,blockEntry,registerFluid,registerBlock,fluidMass,inventoryMultiplier,globalInstance;
 private static java.lang.reflect.Constructor<?> fluidConstructor,blockConstructor;
 private static java.lang.reflect.Field fluidModifier;private static boolean initialized;
 public static double defaultKgPerBucket(boolean oxygen){return oxygen?Bipropellant.HYDROLOX.oxidizerKgPerMb()/Bipropellant.HYDROLOX.fuelKgPerMb():1;}
 public static void registerDefaults(){if(!pondus())return;var be=new PropulsionBlockEntity(net.minecraft.core.BlockPos.ZERO,PropulsionRegistry.LIQUID.get().defaultBlockState());kgPerMb(be,false);kgPerMb(be,true);registerHydrogenGasDefault();var gimbal=new PropulsionBlockEntity(net.minecraft.core.BlockPos.ZERO,PropulsionRegistry.GIMBAL.get().defaultBlockState());kgPerMb(gimbal,false);if(net.neoforged.fml.ModList.get().isLoaded("create"))registerContainerDefault(io.github.astelev.around_planet.turbopump.TurbopumpRegistry.BLOCK.get().defaultBlockState(),25);}
 /** Gas has one eighth of the liquid mass per bucket in the stock 8:1 phase recipe. */
 private static void registerHydrogenGasDefault(){initialize();try{
  var liquid=fluidEntry.invoke(null,CryogenicFluids.HYDROGEN.get());double mass=(double)fluidMass.invoke(liquid,1000)/8;
  var gases=new java.util.HashSet<net.minecraft.world.level.material.Fluid>();gases.add(CryogenicFluids.HYDROGEN_GAS.get());gases.add(io.github.astelev.around_planet.compat.petrochem.BreathingGases.hydrogen());
  for(var gas:gases)if(fluidEntry.invoke(null,gas)==null){String id=net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(gas).toString();registerFluid.invoke(null,id,fluidConstructor.newInstance(id,Double.toString(mass)));}
 }catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot register Pondus hydrogen gas mass",e);}}


 public static boolean pondus(){return net.neoforged.fml.ModList.get().isLoaded("pondus_inventory_fi");}
 private static void initialize(){if(initialized)return;try{String root="org.fractalinteractive.ci.pondus_inventory_fi.";var registry=Class.forName(root+"mass.MassRegistry");var fluid=Class.forName(root+"config.FluidMassEntry");var block=Class.forName(root+"config.BlockMassEntry");var global=Class.forName(root+"config.GlobalConfig");fluidEntry=registry.getMethod("getFluidMass",net.minecraft.world.level.material.Fluid.class);blockEntry=registry.getMethod("getBlockMass",net.minecraft.world.level.block.Block.class,net.minecraft.world.level.block.state.BlockState.class);registerFluid=registry.getMethod("registerFluid",String.class,fluid);registerBlock=registry.getMethod("registerBlock",String.class,block);fluidConstructor=fluid.getConstructor(String.class,String.class);blockConstructor=block.getConstructor(String.class,String.class,double.class,boolean.class);fluidMass=fluid.getMethod("getMass",int.class);inventoryMultiplier=block.getMethod("getInventoryMultiplier");globalInstance=global.getMethod("getInstance");fluidModifier=global.getField("fluidMassModifier");initialized=true;}catch(ReflectiveOperationException e){throw new IllegalStateException("Unsupported Pondus fuel mass API",e);}}
 public static void registerContainerDefault(net.minecraft.world.level.block.state.BlockState state,double base){
  if(!pondus())return;initialize();try{if(blockEntry.invoke(null,state.getBlock(),state)==null){String id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();registerBlock.invoke(null,id,blockConstructor.newInstance(id,Double.toString(base),1.0,true));}}catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot register container mass",e);}
 }
 public static double kgPerMb(PropulsionBlockEntity be,boolean oxygen){double nominal=defaultKgPerBucket(oxygen)/1000;if(!pondus())return nominal;initialize();try{var fluid=oxygen?CryogenicFluids.OXYGEN.get():CryogenicFluids.HYDROGEN.get();var entry=fluidEntry.invoke(null,fluid);if(entry==null){String id="around_planet:"+(oxygen?"liquid_oxygen":"liquid_hydrogen");registerFluid.invoke(null,id,fluidConstructor.newInstance(id,Double.toString(nominal*1000)));entry=fluidEntry.invoke(null,fluid);}var state=be.getBlockState();var block=blockEntry.invoke(null,state.getBlock(),state);if(block==null){String id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();registerBlock.invoke(null,id,blockConstructor.newInstance(id,be.kind()==PropulsionRegistry.Kind.GIMBAL?"240":"200",1.0,true));block=blockEntry.invoke(null,state.getBlock(),state);}double mass=(double)fluidMass.invoke(entry,1)*fluidModifier.getDouble(globalInstance.invoke(null))*(double)inventoryMultiplier.invoke(block);return Double.isFinite(mass)&&mass>0?mass:0;}catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot read Pondus propellant mass",e);}}
 public static double rsuKgPerMb(PropulsionBlockEntity be,net.minecraft.world.level.material.Fluid fluid){
  double nominal=Math.max(1,fluid.getFluidType().getDensity())/1_000_000.0;
  if(!pondus())return nominal;initialize();try{var entry=fluidEntry.invoke(null,fluid);if(entry==null){String id=net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid).toString();registerFluid.invoke(null,id,fluidConstructor.newInstance(id,Double.toString(nominal*1000)));entry=fluidEntry.invoke(null,fluid);}var state=be.getBlockState();var block=blockEntry.invoke(null,state.getBlock(),state);if(block==null){String id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();double base=be.kind()==PropulsionRegistry.Kind.DISTRIBUTOR?distributorBaseMass(be):200;registerBlock.invoke(null,id,blockConstructor.newInstance(id,Double.toString(base),1.0,true));block=blockEntry.invoke(null,state.getBlock(),state);}double mass=(double)fluidMass.invoke(entry,1)*fluidModifier.getDouble(globalInstance.invoke(null))*(double)inventoryMultiplier.invoke(block);return Double.isFinite(mass)&&mass>0?mass:0;}catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot read Pondus RSU fluid mass",e);}
 }
 /** Read native mass before adding a missing Pondus inventory definition; never turn a distributor into a 200 kg engine. */
 private static double distributorBaseMass(PropulsionBlockEntity be){
  if(be.getLevel()==null)return 1;
  double mass=dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyHelper.getMass(be.getLevel(),be.getBlockPos(),be.getBlockState());
  return Double.isFinite(mass)?Math.max(0,mass):1;
 }
 /** Read native fluid density without changing contents or registering missing entries. */
 public static double storedKgPerMb(net.minecraft.world.level.block.entity.BlockEntity be,
     net.minecraft.world.level.material.Fluid fluid) {
  if(be instanceof PropulsionBlockEntity engine)return rsuKgPerMb(engine,fluid);
  double nominal=fluid.isSame(CryogenicFluids.HYDROGEN.get())?defaultKgPerBucket(false)/1000
      :fluid.isSame(CryogenicFluids.OXYGEN.get())?defaultKgPerBucket(true)/1000
      :Math.max(1,fluid.getFluidType().getDensity())/1_000_000.0;
  if(!pondus())return nominal;
  initialize();
  try {
   var entry=fluidEntry.invoke(null,fluid);
   var block=blockEntry.invoke(null,be.getBlockState().getBlock(),be.getBlockState());
   double density=entry==null?0:(double)fluidMass.invoke(entry,1);
   // Pondus distributes raw shared fluid mass for multiblocks, bypassing inventoryMultiplier.
   double multiplier=block==null
       ||io.github.astelev.around_planet.compat.PondusMassCompatibility.multiblock(be)
       ?1:(double)inventoryMultiplier.invoke(block);
   double mass=density*fluidModifier.getDouble(globalInstance.invoke(null))*multiplier;
   return Double.isFinite(mass)&&mass>0?mass:0;
  }catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot read selected tank fluid mass",e);}
 }
 public static double mass(PropulsionBlockEntity be){if(be.kind()==PropulsionRegistry.Kind.THERMAL)return be.thermal.mass();if(be.kind()==PropulsionRegistry.Kind.DISTRIBUTOR)return be.rsuFuel.tank.isEmpty()?0:be.rsuFuel.tank.getFluidAmount()*rsuKgPerMb(be,be.rsuFuel.tank.getFluid().getFluid());return be.rocket.fuel()*kgPerMb(be,false)+be.rocket.oxidizer()*kgPerMb(be,true);}
 private FuelMassBridge(){}
}
