package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.suit.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class SpacesuitStandaloneGameTests {
    @GameTest(template="empty",templateNamespace="around_planet",batch="suitRecipes",timeoutTicks=40)
    public static void equipmentAndHelmetRecipeWorkWithoutAeroEngines(GameTestHelper h){
        var recipes=h.getLevel().getRecipeManager();boolean aero=net.neoforged.fml.ModList.get().isLoaded("aeroengineering");
        h.assertTrue(recipes.byKey(ResourceLocation.parse("around_planet:spacesuit_helmet")).isPresent()!=aero,"Wrong standalone helmet recipe condition");
        h.assertTrue(recipes.byKey(ResourceLocation.parse("around_planet:spacesuit_helmet_from_monitor")).isPresent()==aero,"Wrong Aero monitor upgrade condition");
        for(var id:java.util.List.of("spacesuit_chestplate","spacesuit_leggings","spacesuit_boots","oxygen_cylinder"))h.assertTrue(recipes.byKey(ResourceLocation.parse("around_planet:"+id)).isPresent(),"Missing suit recipe "+id);
        var helmet=SpacesuitRegistry.HELMET.toStack();h.assertTrue(io.github.astelev.around_planet.compat.AeroHelmetBridge.targets(helmet).isEmpty()&&io.github.astelev.around_planet.compat.AeroHelmetBridge.scale(helmet)==1,"Native helmet requires Aero API");
        h.assertTrue(SpacesuitRegistry.CYLINDER.toStack().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM)!=null,"Cylinder requires Create registration");h.succeed();
    }
    @GameTest(template="empty",templateNamespace="around_planet",batch="suitRecipes",timeoutTicks=40)
    public static void migrationUpgradesStockOxygenListButRetainsCustomizedList(GameTestHelper h){
        var old=java.util.List.of("minecraft:furnace","minecraft:blast_furnace","minecraft:smoker","minecraft:campfire","minecraft:soul_campfire","minecraft:fire","minecraft:soul_fire","create:blaze_burner","create:lit_blaze_burner","aeroengineering:engine_combustor","aeroengineering:engine_afterburner","aeroengineering:airflow_engine_afterburner");
        var cfg=com.electronwill.nightconfig.core.CommentedConfig.inMemory();cfg.set("lifeSupport.oxygenDependentBlocks",old);io.github.astelev.around_planet.PlanetConfigMigration.migrate(cfg);
        java.util.List<String> values=cfg.get("lifeSupport.oxygenDependentBlocks");h.assertTrue(values.size()==14&&values.contains("create:copper_backtank")&&values.contains("create:netherite_backtank"),"Stock config did not gain backtanks");
        io.github.astelev.around_planet.PlanetConfigMigration.migrate(cfg);h.assertTrue(((java.util.List<?>)cfg.get("lifeSupport.oxygenDependentBlocks")).size()==14,"Migration duplicated entries");
        var custom=com.electronwill.nightconfig.core.CommentedConfig.inMemory();custom.set("lifeSupport.oxygenDependentBlocks",java.util.List.of("minecraft:furnace"));io.github.astelev.around_planet.PlanetConfigMigration.migrate(custom);h.assertTrue(custom.get("lifeSupport.oxygenDependentBlocks").equals(java.util.List.of("minecraft:furnace")),"Customized oxygen list overwritten");h.succeed();
    }
}
