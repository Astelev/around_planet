package io.github.astelev.around_planet;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/** East/west world topology; independent of terrain-rendering mods. */
@Mod(AroundPlanet.MOD_ID)
public final class AroundPlanet {
    public static final String MOD_ID = "around_planet";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AroundPlanet(net.neoforged.bus.api.IEventBus bus, ModContainer container) {
        bus.addListener(io.github.astelev.around_planet.network.SeamChunkPayload::register);
        bus.addListener(io.github.astelev.around_planet.network.SeamVehiclePayload::register);
        bus.addListener(io.github.astelev.around_planet.network.SeamEntitiesPayload::register);
        bus.addListener(io.github.astelev.around_planet.network.SeamShipTransferPayload::register);
        bus.addListener(io.github.astelev.around_planet.network.SpaceTransferPayload::register);
        bus.addListener(io.github.astelev.around_planet.network.SpaceStatusPayload::register);
        bus.addListener(io.github.astelev.around_planet.network.VacuumPayload::register);
        io.github.astelev.around_planet.suit.SpacesuitRegistry.register(bus);
        io.github.astelev.around_planet.chlorella.ChlorellaRegistry.register(bus);
        bus.addListener(io.github.astelev.around_planet.network.HelmetSettingsPayload::register);
        bus.addListener(io.github.astelev.around_planet.network.ShipSyncProbePayload::register);
        bus.addListener(io.github.astelev.around_planet.network.TankGaugeConfigurePayload::register);
        bus.addListener(io.github.astelev.around_planet.network.ShipMiningWatchPayload::register);
        bus.addListener(io.github.astelev.around_planet.network.PlasmaPayload::register);
        bus.addListener(io.github.astelev.around_planet.network.CelestialSkyPayload::register);
        bus.addListener(io.github.astelev.around_planet.network.SpaceMapPayload::register);
        bus.addListener(io.github.astelev.around_planet.network.PlanetAtlasPayload::register);
        bus.addListener(io.github.astelev.around_planet.network.MoonTerrainPayload::register);
        bus.addListener(io.github.astelev.around_planet.network.MarsTerrainPayload::register);
        io.github.astelev.around_planet.maneuver.ManeuverRegistry.register(bus);
        io.github.astelev.around_planet.loader.ShipLoaderRegistry.register(bus);
        bus.addListener(io.github.astelev.around_planet.network.ManeuverPayload::register);
        bus.addListener(io.github.astelev.around_planet.network.RendezvousPayload::register);
        io.github.astelev.around_planet.sensor.OrbitalSensorRegistry.register(bus);
        io.github.astelev.around_planet.fuelcomputer.FuelComputerRegistry.register(bus);
        io.github.astelev.around_planet.propulsion.PropulsionRegistry.register(bus);
        if(net.neoforged.fml.ModList.get().isLoaded("create")){io.github.astelev.around_planet.turbopump.TurbopumpRegistry.register(bus);io.github.astelev.around_planet.compat.links.EngineLinkRegistry.register(bus);io.github.astelev.around_planet.radio.RadioRegistry.register(bus);}
        io.github.astelev.around_planet.fuel.CryogenicFluids.register(bus);
        io.github.astelev.around_planet.fuel.LiquefactionRegistry.register(bus);
        io.github.astelev.around_planet.gas.GasRecipeRegistry.register(bus);
        if(net.neoforged.fml.ModList.get().isLoaded("create"))io.github.astelev.around_planet.gas.PressureTankRegistry.register(bus);
        io.github.astelev.around_planet.solid.SolidRegistry.register(bus);
        io.github.astelev.around_planet.moon.MoonRegistry.register(bus);
        io.github.astelev.around_planet.mars.MarsRegistry.register(bus);
        io.github.astelev.around_planet.thermal.ThermalRegistry.register(bus);
        io.github.astelev.around_planet.solar.SolarPanelRegistry.register(bus);
        io.github.astelev.around_planet.nuclear.NuclearRegistry.register(bus);
        container.registerConfig(ModConfig.Type.SERVER,io.github.astelev.around_planet.radio.RadioConfig.SPEC,"around_planet-radio.toml");
        container.registerConfig(ModConfig.Type.SERVER, io.github.astelev.around_planet.thermal.ThermalConfig.SPEC,"around_planet-thermal.toml");
        if(net.neoforged.fml.ModList.get().isLoaded("create"))io.github.astelev.around_planet.intake.AtmosphericIntakeRegistry.register(bus);
        io.github.astelev.around_planet.manufacturing.ManufacturingRegistry.register(bus);
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event)->event.enqueueWork(io.github.astelev.around_planet.solid.SolidMassBridge::registerDefaults));
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event)->event.enqueueWork(io.github.astelev.around_planet.mars.DeshMassDefaults::register));
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event)->event.enqueueWork(io.github.astelev.around_planet.fuel.FuelMassBridge::registerDefaults));
        bus.addListener(io.github.astelev.around_planet.network.PropulsionPayload::register);
        bus.addListener(io.github.astelev.around_planet.radio.RadioPayload::register);
        bus.addListener(io.github.astelev.around_planet.network.OrbitalSensorPayload::register);
        if(net.neoforged.fml.ModList.get().isLoaded("sable")){io.github.astelev.around_planet.compat.SpaceRendezvous.init();io.github.astelev.around_planet.compat.ShipLoaderBridge.init();}
        if(net.neoforged.fml.ModList.get().isLoaded("sable")&&net.neoforged.fml.ModList.get().isLoaded("dimensional_sable"))io.github.astelev.around_planet.compat.DimensionalTransfers.init();
        if(net.neoforged.fml.ModList.get().isLoaded("pondus_inventory_fi"))io.github.astelev.around_planet.compat.PondusStructuralMass.init();
        if(net.neoforged.fml.ModList.get().isLoaded("distanthorizons"))bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event)->event.enqueueWork(()->{io.github.astelev.around_planet.compat.MoonDhWorldgen.init();io.github.astelev.around_planet.compat.MarsDhWorldgen.init();}));
        if(net.neoforged.fml.ModList.get().isLoaded("create")&&net.neoforged.fml.ModList.get().isLoaded("computercraft"))bus.addListener(io.github.astelev.around_planet.compat.computer.CcInstruments::register);
        if(net.neoforged.fml.ModList.get().isLoaded("create")&&net.neoforged.fml.ModList.get().isLoaded("gadgetsngizmos"))bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event)->event.enqueueWork(io.github.astelev.around_planet.compat.computer.GadgetsInstruments::register));
        io.github.astelev.around_planet.radiation.RadiationEffects.register(bus);
        container.registerConfig(ModConfig.Type.SERVER,new io.github.astelev.around_planet.radiation.RadiationConfigMigration(),"around_planet-radiation.toml");
        container.registerConfig(ModConfig.Type.SERVER, new PlanetConfigMigration());
    }
}
