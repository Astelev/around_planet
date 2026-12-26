package io.github.astelev.around_planet;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class PlanetConfig {
    public static final ModConfigSpec.BooleanValue HULL_PRESSURE;
    public static final ModConfigSpec.IntValue SPACE_HULL_DEPTH;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> HULL_DEPTHS;
    public static final ModConfigSpec.DoubleValue INTAKE_RATE;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> ATMOSPHERIC_GASES;
    public static final ModConfigSpec.BooleanValue MACHINE_OXYGEN;
    public static final ModConfigSpec.IntValue MACHINE_OXYGEN_RATE;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> MACHINE_OXYGEN_RATES;
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.ConfigValue<Integer> PLANET_SIZE;
    public static final java.util.function.IntSupplier BOUNDARY=()->PlanetConfig.PLANET_SIZE.get()/2,BOUNDARY_Z=BOUNDARY;
    public static final ModConfigSpec.DoubleValue HYDROLOX_ENERGY,HYDROLOX_EFFICIENCY,FUEL_EFFICIENCY_MULTIPLIER,DAY_LENGTH_MINUTES,YEAR_LENGTH_DAYS;
    public static final ModConfigSpec.DoubleValue SPACE_GRAVITY,SPACE_UNLOAD_SPEED,RENDEZVOUS_DISTANCE,RENDEZVOUS_SPEED,ATMOSPHERE_DRAG,REENTRY_SPEED;
    public static final ModConfigSpec.BooleanValue ENABLED,RETAIN_MESHES,DH_SEAM,SHIP_SEAM,SHIP_TRANSFER,TERRAIN_BLEND,DIAGNOSTICS,PROGRESSIVE,PROGRESSIVE_LEGACY,SPACE,SURFACE_CURVE,SURFACE_SKY,VACUUM;
    public static final ModConfigSpec.IntValue MOON_LANDING,SPACE_ENTRY,SPACE_Y,SKY_DARKEN,ATMOSPHERE_TOP,ATMOSPHERE_BOTTOM, ACTIVATION, RADIUS,SNAPSHOT_INTERVAL,SNAPSHOT_BUDGET,DH_PREVIEW,SHIP_BAND,GUARD_MARGIN,TERRAIN_BAND,MESH_MIB,MESH_SECTIONS,PROGRESSIVE_DETAIL,PROGRESSIVE_RADIUS,PROGRESSIVE_PENDING;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> OXYGEN_BLOCKS,SPACESUIT_CHEST_REPLACEMENTS;
    public static final ModConfigSpec.BooleanValue VACUUM_WATER;
    public static final ModConfigSpec.BooleanValue CARBON_CYCLE;
    public static final ModConfigSpec.IntValue CARBON_CAPACITY,PHOTO_LIGHT,PHOTO_SCAN_BUDGET;
    public static final ModConfigSpec.DoubleValue PHOTO_RATE;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> PHOTO_PLANTS;
    public static final ModConfigSpec.IntValue DEEP_SEAS_OXYGEN_PER_WATER;
    public static final ModConfigSpec.BooleanValue ELECTROLYZER_HYDROGEN,LIQUEFIER_ENABLED,BUILTIN_LIQUEFACTION;
    public static final ModConfigSpec.BooleanValue GAS_RECIPES;
    public static final ModConfigSpec.DoubleValue GAS_MAX_PRESSURE,GAS_MIN_VOLUME,GAS_GAMMA,GAS_STROKE;
    public static final ModConfigSpec.BooleanValue FINITE_WATER_SPACE;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> FINITE_WATER_DIMENSIONS;
    public static final ModConfigSpec.BooleanValue STATIONARY_AIR;
    public static final ModConfigSpec.IntValue AIR_ROOM_LIMIT,AIR_SCAN_RADIUS,AIR_SCAN_BUDGET;
    static {
        var b = new ModConfigSpec.Builder();
        b.push("planet");
        PLANET_SIZE=b.comment("Equatorial circumference in blocks. Single source for both world borders (+/- half) and cosmic radius (circumference / 2pi).",
                "Multiple of 32, from 256 to 59000000. Default preserves +/-65536 borders. Restart required.").define("circumferenceBlocks",131072,v->v instanceof Integer n && n>=256 && n<=59000000 && n%32==0);
        DAY_LENGTH_MINUTES=b.comment("Real minutes per solar day. 0 = auto from circumference, gravity and atmosphere top: circular speed at atmosphere top stays >= 3 times rotation speed, rounded UP to 5 whole minutes. Stock gravity/atmosphere: 1x=20, 2x=25, 3x=30 minutes. Positive value overrides auto.").defineInRange("dayLengthMinutes",0.0,0.0,10080.0);
        YEAR_LENGTH_DAYS=b.comment("Earth year in configured solar days (dayLengthMinutes, including auto mode). 0 preserves the original solar scale (~88.4574 stock days). Sun mass and apparent radius stay fixed; orbit distance and Sun radius scale with period^(2/3). Very short years are limited so the Earth sphere still contains the lunar sphere. Restart required; changing this setting repositions Earth and Moon relative to solar trajectories, so recheck interplanetary plans.").defineInRange("yearLengthDays",0.0,0.0,1000000.0);
        b.pop();b.push("surfaceVisuals");
        SURFACE_CURVE=b.comment("Render camera-relative world curvature using the configured planet radius. Physics and world coordinates remain flat.").define("curvature",true);
        SURFACE_SKY=b.comment("Shared round Sun/Moon and stars with ordinary day/night cycle on the surface.").define("sky",true);
        SKY_DARKEN=b.comment("Camera altitude at which surface sky starts fading toward space. Full darkening at space entry height.").defineInRange("darkenFromY",1600,320,3200);
        b.pop();b.push("eastWest");
        ENABLED = b.comment("Experimental Overworld east/west transfer. Enable in a test world. Restart after changing these settings.",
                "Renders loaded chunks, ordinary entities and optional Sable ships across the seam. Optional Sable assemblies transfer by their combined center of mass. Optional terrainSeamBlending smooths noise-based generation near the seam.")
                .define("enabled", false);
        ACTIVATION = b.comment("Distance from either seam at which destination preloading begins; limited to one quarter of width.")
                .defineInRange("activationDistance", 128, 16, 1024);
        RADIUS = b.comment("Destination chunk radius. Bounded transient tickets; no synchronous generation in the entity tick.")
                .defineInRange("destinationRadius", 2, 1, 4);
        SNAPSHOT_INTERVAL=b.comment("Minimum ticks between checks of a visual chunk. Only changed snapshots are sent; queue budget can add latency.")
                .defineInRange("snapshotRefreshTicks",10,1,200);
        SNAPSHOT_BUDGET=b.comment("Maximum ready visual columns serialized per player per server tick. Oldest due columns take priority.")
                .defineInRange("snapshotChunksPerTick",2,1,8);
        DH_SEAM=b.comment("Render canonical Distant Horizons 3.3.3 terrain across the seam using an independent translated view.")
                .define("dhSeamRendering",true);
        DH_PREVIEW=b.comment("Approach distance for preparing the opposite DH tree. Adds one retained render tree sharing existing data.")
                .defineInRange("dhPreviewDistanceBlocks",512,32,4096);
        RETAIN_MESHES=b.comment("Retain bounded canonical GPU meshes from seam images and native shores during a crossing.",
                "Uses the native block compiler on one worker; Configurable bounded GPU cache. Disable to compare the original renderer.")
                .define("retainTransitionMeshes",true);
        MESH_MIB=b.comment("Maximum GPU bytes for retained transition meshes, in MiB. Existing cache is trimmed to this bound.").defineInRange("transitionMeshMaxMiB",128,16,512);
        MESH_SECTIONS=b.comment("Maximum retained sections. Visible seam geometry is preferred over off-screen cached geometry.").defineInRange("transitionMeshMaxSections",1536,128,8192);
        SHIP_SEAM=b.comment("Optional Sable 2.0.6: render ships across the seam and mirror terrain collision sections. The separate shipSeamTransfers switch controls transport.")
                .define("shipSeamSupport",true);
        SHIP_BAND=b.comment("Width in chunks of the physics collision strip beyond each seam. Only sections requested by Sable are mirrored.")
                .defineInRange("shipSeamBandChunks",8,1,32);
        SHIP_TRANSFER=b.comment("Transfer a connected Sable rigid assembly when its combined center of mass crosses the seam.")
                .define("shipSeamTransfers",true);
        GUARD_MARGIN=b.comment("Safety border distance beyond each seam. Keep larger than the maximum ship overhang plus passenger reach.")
                .defineInRange("guardMarginBlocks",1024,16,16384);
        TERRAIN_BLEND=b.comment("Blend Overworld noise-based terrain and climate at both seams. Only newly generated terrain changes; restart required.")
                .define("terrainSeamBlending",true);
        TERRAIN_BAND=b.comment("Blend width in blocks on each shore, capped at one quarter of circumference. Existing saved chunks are never rewritten.")
                .defineInRange("terrainBlendWidthBlocks",256,32,2048);
        DIAGNOSTICS=b.comment("Bounded AP-DIAG summaries every 5 seconds, chunk/cache/DH counters and timings. Toggling telemetry does not change generation or render policy.").define("seamDiagnostics",true);
        b.pop();b.push("dhProgressive");
        PROGRESSIVE=b.comment("Experimental DH 3.5.0 coarse surface first, then incremental detail. Independent of seam activation; restart to change.").define("enabled",true);
        PROGRESSIVE_LEGACY=b.comment("Explicitly opt into the legacy staged scheduler instead of DH 3.5 native surface/coverage scheduling. Existing configs use native scheduling until opted in.").define("legacyStagedScheduling",false);
        PROGRESSIVE_DETAIL=b.comment("Initial surface cell exponent: 3 means 8-block cells, refined through 4/2/1 blocks.").defineInRange("initialDataDetail",3,1,4);
        PROGRESSIVE_RADIUS=b.comment("Radius around generation target where preview stages get priority, in blocks.").defineInRange("previewRadiusBlocks",1024,128,4096);
        PROGRESSIVE_PENDING=b.comment("Bound on deferred logical requests per DH provider; shared preview stages are bounded separately.").defineInRange("maxDeferredRequests",128,16,512);
        b.pop();b.push("space");
        SPACE=b.comment("Experimental same-Overworld Sable assembly transfer to high-altitude cells. Requires eastWest.enabled and matching client. Restart required.").define("enabled",true);
        b.comment("Internal one-time migration marker for the stock cloud-ceiling default.").defineInRange("cloudCeilingRevision",1,1,1);
        SPACE_ENTRY=b.comment("Assembly center-of-mass ascent threshold. Default clears Simple Clouds stock maximum: cloud base 128 + 256 noise units x 8 world scale + 32 margin. Adjust for custom cloud height/types. The whole assembly must clear normal terrain.").defineInRange("entryY",2208,400,3200);
        b.comment("Internal one-time migration marker for late atmospheric braking.").defineInRange("atmosphereProfileRevision",1,1,1);
        ATMOSPHERE_BOTTOM=b.comment("Nominal lower atmospheric shell and native return height. Capped at entryY - 32 to avoid repeated ascent.").defineInRange("atmosphereBottom",2000,368,30000);
        ATMOSPHERE_TOP=b.comment("Atmosphere top above the planet radius, in blocks. Inbound virtual flight slows below it; effective minimum is 512 above the lower shell.").defineInRange("atmosphereTop",4000,400,1000000);
        ATMOSPHERE_DRAG=b.comment("Inbound quadratic drag strength. The upper layer is weak; the dominant quadratic density ramp is in the final 500 blocks.").defineInRange("atmosphereDrag",0.012,0.0,1.0);
        REENTRY_SPEED=b.comment("Maximum virtual center-of-mass speed in blocks/s passed to normal physics on reentry. Atmospheric drag also does not reduce a faster object below this speed. Internal relative/angular motion is retained.").defineInRange("reentryMaxSpeed",50.0,1.0,100.0);
        RENDEZVOUS_DISTANCE=b.comment("Merge nearby orbital frames within this distance in blocks, only if at least one owner is loaded. 0 disables rendezvous.").defineInRange("rendezvousDistance",96.0,0.0,160.0);
        RENDEZVOUS_SPEED=b.comment("Strict upper relative orbital speed for frame merging, in blocks/s.").defineInRange("rendezvousSpeed",50.0,0.0,1000.0);
        SPACE_UNLOAD_SPEED=b.comment("Detach a free native group when it unloads with relative center-of-mass speed above this value, in blocks/s. Does not count orbital speed; owner and constrained groups are excluded.").defineInRange("unloadDetachSpeed",1.0,0.0,1000.0);
        SPACE_GRAVITY=b.comment("Planet surface gravity in blocks/s^2 for virtual two-body trajectories; zero selects straight inertial motion. Captured on entry.").defineInRange("surfaceGravity",9.81,0.0,50.0);
        SPACE_Y=b.comment("Physical space-cell center Y, independent of entryY and orbital altitude. Loaded cells safely relocate to this height; unloaded owners wait for activation. Restart recommended. Native ship blocks remain in Sable plots.").defineInRange("cellY",6144,3072,30000);
        b.defineInRange("heightLayoutRevision",2,2,2);
        b.pop();b.push("moon");MOON_LANDING=b.comment("Lunar altitude for transfer to the Moon dimension. No atmospheric braking or speed clamp. Requires Dimensional Sable 1.1.0.").defineInRange("landingAltitude",800,400,3000);b.pop();
        b.push("fuel");
        FUEL_EFFICIENCY_MULTIPLIER=b.comment("Global useful fuel energy multiplier, applied after mixture energy/efficiency. Exhaust speed scales with its square root. Default 0.25 halves alpha.55 exhaust speed to about 1041 m/s; 1 restores about 2082 m/s. Does not change Pondus mass.").defineInRange("efficiencyMultiplier",.25,.000001,100.0);
        b.push("production");
        b.push("pressureTank");
        GAS_RECIPES=b.comment("Enable built-in pressure/temperature gas recipes; custom recipes remain available.").define("builtinRecipes",true);
        GAS_MAX_PRESSURE=b.comment("Absolute pressure in atm above which a pressure-tank multiblock ruptures and explodes.").defineInRange("maxPressureAtm",100.0,1.0,1000000.0);
        GAS_MIN_VOLUME=b.comment("Smallest piston volume fraction; nominal volume is 8 m3 per block.").defineInRange("minimumVolumeFraction",.005,.0001,.9);
        GAS_GAMMA=b.comment("Adiabatic heat-capacity ratio (ideal diatomic gas default). No compression heating in the isothermal mode.").defineInRange("adiabaticGamma",1.4,1.01,2.0);
        GAS_STROKE=b.comment("Piston stroke fraction per shaft revolution. Positive rotation compresses, negative expands.").defineInRange("strokePerRevolution",.01,.00001,1.0);
        b.pop();
        ELECTROLYZER_HYDROGEN=b.comment("Produce hydrogen alongside Deep Seas oxygen (2 gas volumes per oxygen volume); full hydrogen output pauses electrolysis. Disable to restore oxygen-only behavior. Stored gas can still be extracted.").define("electrolyzerHydrogen",true);
        LIQUEFIER_ENABLED=b.comment("Enable FE liquefier processing. Disabling preserves tanks/energy and permits extraction, but rejects new input.").define("liquefierEnabled",false);
        BUILTIN_LIQUEFACTION=b.comment("Enable recipes marked builtin in the liquefaction recipe type. Disable for modpack gas/recipe replacements; custom recipes remain usable.").define("builtinLiquefactionRecipes",false);
        b.pop();
        b.push("hydrolox");
        HYDROLOX_ENERGY=b.comment("Chemical energy per kilogram of the complete hydrogen/oxygen mixture (not hydrogen alone). Exhaust speed = sqrt(2 * energy * efficiency). Does not change Pondus mass.").defineInRange("energyJoulesPerKg",120_000_000.0/9,1.0,1.0e9);
        HYDROLOX_EFFICIENCY=b.comment("Mixture energy conversion efficiency. Before the global multiplier: 0.1625 gives about 2082 m/s; 0.65 gives about 4163 m/s. Fuel parameter, not an engine upgrade.").defineInRange("efficiency",.1625,.000001,1.0);
        b.pop();b.pop();b.push("lifeSupport");VACUUM=b.comment("Players need breathable air in space cells, above surface space-entry height and on the Moon. Optional Deep Seas sealed rooms with powered oxygen diffusers supply air; Spacesuit helmet, leggings, boots and an approved chest item seal against vacuum and use oxygen cylinders from the player's inventory; diving equipment alone does not seal against vacuum. Does not change other dimensions or underwater breathing.").define("vacuum",true);VACUUM_WATER=b.comment("Water sources in vacuum evaporate (80%) or freezes into ice (20%), including existing water after depressurization. Oxygenated Deep Seas rooms retain water.").define("waterInVacuum",true);
        b.push("hullPressure");
        HULL_PRESSURE=b.comment("Use Deep Seas hull strengths for oxygenated rooms exposed to vacuum/thin atmosphere. Native disableImplosion and strength multipliers still apply.").define("enabled",true);
        SPACE_HULL_DEPTH=b.comment("Equivalent water depth in orbital space / above the Earth space-entry altitude.").defineInRange("spaceDepth",10,0,100000);
        HULL_DEPTHS=b.comment("Dimension ID = equivalent water depth for atmosphere pressure difference. Earth surface is unchanged. Future dense atmospheres can use larger positive depths.").defineListAllowEmpty("dimensionDepths",java.util.List.of("around_planet:moon=10","around_planet:mars=9"),()->"around_planet:moon=10",io.github.astelev.around_planet.lifesupport.HullPressureRules::valid);
        b.pop();
        SPACESUIT_CHEST_REPLACEMENTS=b.comment("Item IDs or #item_tags allowed in the chest equipment slot instead of the spacesuit chestplate. The spacesuit chestplate is always valid; an empty chest slot never seals. Unknown optional mod IDs are allowed. Does not provide oxygen: carried oxygen cylinders are still required.").defineListAllowEmpty("spacesuitChestReplacements",java.util.List.of("create:copper_backtank","create:netherite_backtank"),()->"create:copper_backtank",v->v instanceof String id&&net.minecraft.resources.ResourceLocation.tryParse(id.startsWith("#")?id.substring(1):id)!=null);
        b.defineInRange("marsWaterRevision",1,1,1);
        FINITE_WATER_SPACE=b.comment("Prevent nearby water sources from creating new sources in space cells and above space-entry altitude, including oxygenated rooms and Sable ships. Independent of the vacuum/breathing switches; does not change the global gamerule or lava.").define("finiteWaterInSpace",true);
        FINITE_WATER_DIMENSIONS=b.comment("Dimensions where nearby water sources cannot create new sources, even in oxygenated rooms. Add future planet dimension IDs here. Existing sources and buckets are allowed. The global waterSourceConversion gamerule still applies elsewhere.").defineListAllowEmpty("finiteWaterDimensions",java.util.List.of("around_planet:moon","around_planet:mars"),()->"around_planet:moon",v->v instanceof String id && net.minecraft.resources.ResourceLocation.tryParse(id)!=null);
        DEEP_SEAS_OXYGEN_PER_WATER=b.comment("Deep Seas electrolyzer oxygen volume per water volume. 8 = 10 mB water -> 80 mB oxygen per native 250 FE cycle. 1 restores native 1:1. Output room is checked before consuming water or energy; Deep Seas remains optional.").defineInRange("deepSeasOxygenPerWater",8,1,400);
        OXYGEN_BLOCKS=b.comment("Block IDs or #block_tags requiring external oxygen. Server block-entity, scheduled and random ticks pause in vacuum, fire is extinguished and lit/heat indicators turn off. Deep Seas oxygenated rooms allow operation. Unknown optional IDs are allowed. Machines driven by custom physics handlers may require their own mod integration. Rocket engines carrying oxidizer should not be listed.").defineListAllowEmpty("oxygenDependentBlocks",java.util.List.of("minecraft:furnace","minecraft:blast_furnace","minecraft:smoker","minecraft:campfire","minecraft:soul_campfire","minecraft:fire","minecraft:soul_fire","create:blaze_burner","create:lit_blaze_burner","create:copper_backtank","create:netherite_backtank","aeroengineering:engine_combustor","aeroengineering:engine_afterburner","aeroengineering:airflow_engine_afterburner"),()->"minecraft:furnace",v->v instanceof String id && net.minecraft.resources.ResourceLocation.tryParse(id.startsWith("#")?id.substring(1):id)!=null);
        b.defineInRange("backtankOxygenRevision",1,1,1);
        b.push("atmosphericIntake");
        INTAKE_RATE=b.comment("Gas output in mB/s at 64 rpm and unit Sable/Aeronautics pressure; scales with pressure and speed, capped at 256 rpm. Pressurized rooms are excluded.").defineInRange("mbPerSecond",100.0,0.0,10000.0);
        ATMOSPHERIC_GASES=b.comment("Dimension ID = fluid ID. Missing or unknown entries produce nothing. Does not determine breathability.").defineListAllowEmpty("gases",java.util.List.of("minecraft:overworld="+(io.github.astelev.around_planet.compat.petrochem.BreathingGases.installed()?"petrochem:air":"create_submarine:oxygen"),"around_planet:mars=around_planet:carbon_dioxide"),()->"minecraft:overworld=create_submarine:oxygen",io.github.astelev.around_planet.intake.AtmosphericGases::valid);
        b.pop();
        b.push("machineOxygen");
        MACHINE_OXYGEN=b.comment("Extra diffuser oxygen consumption for active oxygenDependentBlocks in sealed rooms in otherwise airless environments. Shared machines are charged once across diffusers. Does not change the native 50 mB/s base cost.").define("enabled",true);
        MACHINE_OXYGEN_RATE=b.comment("Additional mB of oxygen per second per active configured machine. Idle/unlit machines use nothing. 0 disables the default cost.").defineInRange("defaultMbPerSecond",10,0,10000);
        MACHINE_OXYGEN_RATES=b.comment("Optional block ID or #block_tag = mB/s overrides. Explicit IDs override tags; first matching tag wins. Only blocks in oxygenDependentBlocks qualify. 0 exempts a block.").defineListAllowEmpty("blockRates",java.util.List.of(),()->"minecraft:furnace=10",io.github.astelev.around_planet.carbon.MachineOxygenRules::valid);
        b.pop();
        b.push("carbonCycle");
        CARBON_CYCLE=b.comment("Deep Seas diffusers turn oxygen they actually consume into CO2 (1:1 volume). Plants in their sealed room regenerate oxygen. Excess CO2 is vented automatically; rooms retain native breathing behavior.").define("enabled",true);
        CARBON_CAPACITY=b.comment("CO2 storage per ordinary Deep Seas diffuser in mB. Existing oxygen tank remains native. Excess produced gas is automatically vented.").defineInRange("carbonCapacityMb",8000,1000,1000000);
        b.comment("Migration revision for the shipped plant list; custom lists remain unchanged.").defineInRange("chlorellaRevision",1,1,1);
        PHOTO_RATE=b.comment("Maximum mB of CO2 converted to oxygen per effective plant unit per second, with enough CO2, oxygen output space and light. Multiple diffusers share each plant's production budget.").defineInRange("mbPerPlantUnitPerSecond",1.0,0.0,1000.0);
        PHOTO_LIGHT=b.comment("Minimum raw light for photosynthesis; artificial lamps also work.").defineInRange("minimumLight",9,0,15);
        PHOTO_SCAN_BUDGET=b.comment("Maximum room-cell/neighbor samples per server-level tick for shared incremental plant scans; also limited to 2 ms. No chunks are forced to load.").defineInRange("scanSamplesPerTick",2048,64,32768);
        PHOTO_PLANTS=b.comment("Block ID or #block_tag = effective units. Explicit IDs override tags, first matching tag wins. Crops scale from 25% when planted to 100% when mature. Leaves are counted only where exposed to the room.").defineListAllowEmpty("plantUnits",io.github.astelev.around_planet.carbon.PlantDefaults.current(),()->"minecraft:wheat=1",io.github.astelev.around_planet.carbon.PlantWeights::valid);
        b.pop();
        b.push("stationaryRooms");
        STATIONARY_AIR=b.comment("Deep Seas oxygenators also supply sealed rooms made from ordinary world blocks in vacuum. Uses native Deep Seas hull seals; never loads chunks.").define("enabled",true);
        AIR_ROOM_LIMIT=b.comment("Maximum connected passable cells per stationary room. Larger/open regions are treated as vacuum.").defineInRange("maxRoomCells",32768,64,262144);
        AIR_SCAN_RADIUS=b.comment("Maximum distance along each axis from an oxygenator to scan. Reaching the boundary while still connected to open air means unsealed.").defineInRange("scanRadius",64,8,256);
        AIR_SCAN_BUDGET=b.comment("Total cells processed per server level tick across all stationary oxygenators, also limited to a soft 2 ms budget. Scans continue on following ticks.").defineInRange("cellsPerTick",4096,64,65536);
        b.pop();b.pop();SPEC = b.build();
    }
    private PlanetConfig() {}
}
