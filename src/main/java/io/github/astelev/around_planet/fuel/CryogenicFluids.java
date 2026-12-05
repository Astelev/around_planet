package io.github.astelev.around_planet.fuel;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.fluids.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import java.util.function.Supplier;
/** Own NeoForge fluids; neither Petrochem nor Create is needed to register or store them. */
public final class CryogenicFluids {
 private static final DeferredRegister<FluidType> TYPES=DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.FLUID_TYPES,"around_planet");
 private static final DeferredRegister<Fluid> FLUIDS=DeferredRegister.create(Registries.FLUID,"around_planet");
 private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("around_planet");
 private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("around_planet");
 public static final Supplier<FluidType> CARBON_DIOXIDE_TYPE=TYPES.register("carbon_dioxide",()->new FluidType(FluidType.Properties.create().density(2).viscosity(100).temperature(293).canSwim(false).canDrown(false)){
   @Override public net.minecraft.world.level.material.FluidState getStateForPlacement(net.minecraft.world.level.BlockAndTintGetter level,net.minecraft.core.BlockPos pos,FluidStack stack){return net.minecraft.world.level.material.Fluids.EMPTY.defaultFluidState();}
 });
 public static final Supplier<BaseFlowingFluid.Source> CARBON_DIOXIDE=FLUIDS.register("carbon_dioxide",()->new BaseFlowingFluid.Source(carbon()));
 public static final Supplier<BaseFlowingFluid.Flowing> CARBON_DIOXIDE_FLOWING=FLUIDS.register("flowing_carbon_dioxide",()->new BaseFlowingFluid.Flowing(carbon()));
 public static final Supplier<BucketItem> CARBON_DIOXIDE_BUCKET=ITEMS.register("carbon_dioxide_bucket",()->new BucketItem(CARBON_DIOXIDE.get(),new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
 private static BaseFlowingFluid.Properties carbon(){return new BaseFlowingFluid.Properties(CARBON_DIOXIDE_TYPE,CARBON_DIOXIDE,CARBON_DIOXIDE_FLOWING).bucket(CARBON_DIOXIDE_BUCKET);}
 public static final Supplier<FluidType> STEAM_TYPE=TYPES.register("steam",()->new FluidType(FluidType.Properties.create().density(1).viscosity(100).temperature(373).canSwim(false).canDrown(false)){
   @Override public net.minecraft.world.level.material.FluidState getStateForPlacement(net.minecraft.world.level.BlockAndTintGetter level,net.minecraft.core.BlockPos pos,FluidStack stack){return net.minecraft.world.level.material.Fluids.EMPTY.defaultFluidState();}
 });
 public static final Supplier<BaseFlowingFluid.Source> STEAM=FLUIDS.register("steam",()->new BaseFlowingFluid.Source(steam()));
 public static final Supplier<BaseFlowingFluid.Flowing> STEAM_FLOWING=FLUIDS.register("flowing_steam",()->new BaseFlowingFluid.Flowing(steam()));
 public static final Supplier<BucketItem> STEAM_BUCKET=ITEMS.register("steam_bucket",()->new BucketItem(STEAM.get(),new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
 private static BaseFlowingFluid.Properties steam(){return new BaseFlowingFluid.Properties(STEAM_TYPE,STEAM,STEAM_FLOWING).bucket(STEAM_BUCKET);}
 public static final Supplier<FluidType> HYDROGEN_GAS_TYPE=TYPES.register("hydrogen",()->new FluidType(FluidType.Properties.create().density(1).viscosity(100).temperature(293).canSwim(false).canDrown(false)){
   @Override public net.minecraft.world.level.material.FluidState getStateForPlacement(net.minecraft.world.level.BlockAndTintGetter level,net.minecraft.core.BlockPos pos,FluidStack stack){return net.minecraft.world.level.material.Fluids.EMPTY.defaultFluidState();}
 });
 public static final Supplier<BaseFlowingFluid.Source> HYDROGEN_GAS=FLUIDS.register("hydrogen",()->new BaseFlowingFluid.Source(gas()));
 public static final Supplier<BaseFlowingFluid.Flowing> HYDROGEN_GAS_FLOWING=FLUIDS.register("flowing_hydrogen",()->new BaseFlowingFluid.Flowing(gas()));
 public static final Supplier<BucketItem> HYDROGEN_GAS_BUCKET=ITEMS.register("hydrogen_bucket",()->new BucketItem(HYDROGEN_GAS.get(),new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
 private static BaseFlowingFluid.Properties gas(){return new BaseFlowingFluid.Properties(HYDROGEN_GAS_TYPE,HYDROGEN_GAS,HYDROGEN_GAS_FLOWING).bucket(HYDROGEN_GAS_BUCKET);}
 public static final Supplier<FluidType> HYDROGEN_TYPE=TYPES.register("liquid_hydrogen",()->new FluidType(FluidType.Properties.create().density(1).viscosity(150).temperature(20)){});
 public static final Supplier<FluidType> OXYGEN_TYPE=TYPES.register("liquid_oxygen",()->new FluidType(FluidType.Properties.create().density(16).viscosity(200).temperature(90)){});
 public static final Supplier<BaseFlowingFluid.Source> HYDROGEN=FLUIDS.register("liquid_hydrogen",()->new BaseFlowingFluid.Source(hydrogen()));
 public static final Supplier<BaseFlowingFluid.Flowing> HYDROGEN_FLOWING=FLUIDS.register("flowing_liquid_hydrogen",()->new BaseFlowingFluid.Flowing(hydrogen()));
 public static final Supplier<BaseFlowingFluid.Source> OXYGEN=FLUIDS.register("liquid_oxygen",()->new BaseFlowingFluid.Source(oxygen()));
 public static final Supplier<BaseFlowingFluid.Flowing> OXYGEN_FLOWING=FLUIDS.register("flowing_liquid_oxygen",()->new BaseFlowingFluid.Flowing(oxygen()));
 public static final Supplier<LiquidBlock> HYDROGEN_BLOCK=BLOCKS.register("liquid_hydrogen",()->new LiquidBlock(HYDROGEN.get(),BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)));
 public static final Supplier<LiquidBlock> OXYGEN_BLOCK=BLOCKS.register("liquid_oxygen",()->new LiquidBlock(OXYGEN.get(),BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)));
 public static final Supplier<BucketItem> HYDROGEN_BUCKET=ITEMS.register("liquid_hydrogen_bucket",()->new BucketItem(HYDROGEN.get(),new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
 public static final Supplier<BucketItem> OXYGEN_BUCKET=ITEMS.register("liquid_oxygen_bucket",()->new BucketItem(OXYGEN.get(),new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
 private static BaseFlowingFluid.Properties hydrogen(){return new BaseFlowingFluid.Properties(HYDROGEN_TYPE,HYDROGEN,HYDROGEN_FLOWING).bucket(HYDROGEN_BUCKET).block(HYDROGEN_BLOCK);}
 private static BaseFlowingFluid.Properties oxygen(){return new BaseFlowingFluid.Properties(OXYGEN_TYPE,OXYGEN,OXYGEN_FLOWING).bucket(OXYGEN_BUCKET).block(OXYGEN_BLOCK);}
 public static void register(net.neoforged.bus.api.IEventBus bus){TYPES.register(bus);FLUIDS.register(bus);BLOCKS.register(bus);ITEMS.register(bus);bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(CreativeModeTabs.INGREDIENTS)){e.accept(CARBON_DIOXIDE_BUCKET.get());e.accept(STEAM_BUCKET.get());e.accept(HYDROGEN_GAS_BUCKET.get());e.accept(HYDROGEN_BUCKET.get());e.accept(OXYGEN_BUCKET.get());}});}
 private CryogenicFluids(){}
}
