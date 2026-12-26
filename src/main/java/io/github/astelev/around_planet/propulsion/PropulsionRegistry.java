package io.github.astelev.around_planet.propulsion;
import net.neoforged.neoforge.registries.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
public final class PropulsionRegistry {
    public enum Kind {CREATIVE,RSU,DAMPER,LIQUID,SOLID,DISTRIBUTOR,THERMAL,GIMBAL}
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("around_planet");
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("around_planet");
    private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,"around_planet");
    public static final DeferredBlock<PropulsionBlock> ENGINE=block("creative_thruster",Kind.CREATIVE),RSU=block("rsu",Kind.RSU),DAMPER=block("inertia_damper",Kind.DAMPER),LIQUID=block("liquid_rocket_engine",Kind.LIQUID),SOLID=block("solid_rocket_nozzle",Kind.SOLID);
    public static final DeferredBlock<PropulsionBlock> GIMBAL=block("gimballed_rocket_engine",Kind.GIMBAL);
    public static final DeferredBlock<PropulsionBlock> THERMAL=block("thermal_rocket_engine",Kind.THERMAL);
    public static final DeferredBlock<PropulsionBlock> DISTRIBUTOR=block("rsu_distributor",Kind.DISTRIBUTOR);
    public static final java.util.function.Supplier<BlockEntityType<PropulsionBlockEntity>> TYPE=TYPES.register("propulsion",()->BlockEntityType.Builder.of(PropulsionBlockEntity::new,ENGINE.get(),RSU.get(),DAMPER.get(),LIQUID.get(),SOLID.get(),DISTRIBUTOR.get(),THERMAL.get(),GIMBAL.get()).build(null));
    private static DeferredBlock<PropulsionBlock> block(String id,Kind kind){var block=BLOCKS.registerBlock(id,p->new PropulsionBlock(p,kind),BlockBehaviour.Properties.of().strength(3).noOcclusion());ITEMS.registerSimpleBlockItem(block);return block;}
    public static void register(net.neoforged.bus.api.IEventBus bus){BLOCKS.register(bus);ITEMS.register(bus);TYPES.register(bus);bus.addListener(PropulsionRegistry::capabilities);bus.addListener(PropulsionRegistry::creative);}
    private static void capabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e){e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,TYPE.get(),(be,side)->be.kind()==Kind.THERMAL?be.thermal.tank:be.liquidEngine()?be.rocket:be.kind()==Kind.DISTRIBUTOR?be.rsuFuel.tank:null);e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,TYPE.get(),(be,side)->be.kind()==Kind.DAMPER?be.energy:null);}
    private static void creative(net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e){if(e.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.REDSTONE_BLOCKS)){e.accept(ENGINE.get());e.accept(RSU.get());e.accept(DAMPER.get());e.accept(LIQUID.get());e.accept(GIMBAL.get());e.accept(SOLID.get());e.accept(DISTRIBUTOR.get());e.accept(THERMAL.get());}}
    private PropulsionRegistry(){}
}
