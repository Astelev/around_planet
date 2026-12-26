package io.github.astelev.around_planet;
import com.electronwill.nightconfig.core.*;
import net.neoforged.fml.config.*;
/** Run migration before the normal spec corrector removes obsolete keys. Delegate all actual config storage. */
public final class PlanetConfigMigration implements IConfigSpec {
    public static boolean needsAtmosphericMigration(UnmodifiableCommentedConfig config,boolean petrochem){
        return io.github.astelev.around_planet.compat.petrochem.AtmosphericGasMigration.needed(config.get("lifeSupport.atmosphericIntake.gases"),petrochem);
    }
    public static void migrateAtmosphericGases(CommentedConfig config,boolean petrochem){
        Object entries=config.get("lifeSupport.atmosphericIntake.gases");
        if(entries instanceof java.util.List<?> list){var updated=io.github.astelev.around_planet.compat.petrochem.AtmosphericGasMigration.migrate(list,petrochem);if(updated!=list)config.set("lifeSupport.atmosphericIntake.gases",updated);}
    }
    public static void migrate(CommentedConfig config){
        migrateAtmosphericGases(config,io.github.astelev.around_planet.compat.petrochem.BreathingGases.installed());
        if(!config.contains("lifeSupport.marsWaterRevision")){
            Object list=config.get("lifeSupport.finiteWaterDimensions");if(java.util.List.of("around_planet:moon").equals(list))config.set("lifeSupport.finiteWaterDimensions",java.util.List.of("around_planet:moon","around_planet:mars"));
            config.set("lifeSupport.marsWaterRevision",1);
        }

        if(!config.contains("lifeSupport.carbonCycle.chlorellaRevision")){
            Object plants=config.get("lifeSupport.carbonCycle.plantUnits");
            if(plants instanceof java.util.List<?> list&&list.equals(io.github.astelev.around_planet.carbon.PlantDefaults.LEGACY))
                config.set("lifeSupport.carbonCycle.plantUnits",io.github.astelev.around_planet.carbon.PlantDefaults.current());
            config.set("lifeSupport.carbonCycle.chlorellaRevision",1);
        }

        if(!config.contains("lifeSupport.backtankOxygenRevision")){
            Object list=config.get("lifeSupport.oxygenDependentBlocks");
            if(list instanceof java.util.List<?> ids && ids.size()==12 && ids.containsAll(java.util.List.of("minecraft:furnace","minecraft:blast_furnace","minecraft:smoker","minecraft:campfire","minecraft:soul_campfire","minecraft:fire","minecraft:soul_fire","create:blaze_burner","create:lit_blaze_burner","aeroengineering:engine_combustor","aeroengineering:engine_afterburner","aeroengineering:airflow_engine_afterburner"))){
                var updated=new java.util.ArrayList<Object>(ids);updated.add("create:copper_backtank");updated.add("create:netherite_backtank");config.set("lifeSupport.oxygenDependentBlocks",updated);
            }
            config.set("lifeSupport.backtankOxygenRevision",1);
        }
        // Upgrade the old shipped default once, while retaining custom ascent thresholds.
        if(!config.contains("space.atmosphereTop") && config.get("space.entryY") instanceof Number n && n.intValue()==768)
            config.set("space.entryY",2208);
        if(!config.contains("space.cloudCeilingRevision")){
            if(config.get("space.entryY") instanceof Number n && n.intValue()==3000)config.set("space.entryY",2208);
            config.set("space.cloudCeilingRevision",1);
        }
        if(!config.contains("space.atmosphereProfileRevision")){
            if(config.get("space.atmosphereTop") instanceof Number n && n.intValue()==6000)config.set("space.atmosphereTop",4000);
            if(config.get("space.atmosphereDrag") instanceof Number n && Math.abs(n.doubleValue()-.02)<1e-9)config.set("space.atmosphereDrag",.012);
            if(config.get("space.reentryMaxSpeed") instanceof Number n && n.doubleValue()==20)config.set("space.reentryMaxSpeed",50.0);
            config.set("space.atmosphereProfileRevision",1);
        }
        int heightRevision=config.get("space.heightLayoutRevision") instanceof Number n?n.intValue():0;
        if(heightRevision<io.github.astelev.around_planet.space.SpaceHeightPolicy.REVISION){if(config.get("space.cellY") instanceof Number n)config.set("space.cellY",io.github.astelev.around_planet.space.SpaceHeightPolicy.migrate(n.intValue(),heightRevision));config.set("space.heightLayoutRevision",io.github.astelev.around_planet.space.SpaceHeightPolicy.REVISION);}
        if(!config.contains("planet.circumferenceBlocks")){
            Object old=config.get("eastWest.boundaryX");
            if(old instanceof Number n && n.longValue()>=128 && n.longValue()<=29_500_000){long size=(n.longValue()*2+16)/32*32;config.set("planet.circumferenceBlocks",(int)size);}
        }
    }
    @Override public boolean isEmpty(){return PlanetConfig.SPEC.isEmpty();}
    @Override public void validateSpec(ModConfig config){PlanetConfig.SPEC.validateSpec(config);}
    @Override public boolean isCorrect(UnmodifiableCommentedConfig config){return !needsAtmosphericMigration(config,io.github.astelev.around_planet.compat.petrochem.BreathingGases.installed())&&PlanetConfig.SPEC.isCorrect(config);}
    @Override public void correct(CommentedConfig config){migrate(config);PlanetConfig.SPEC.correct(config);}
    @Override public void acceptConfig(ILoadedConfig config){if(config!=null){migrate(config.config());}PlanetConfig.SPEC.acceptConfig(config);}
}
