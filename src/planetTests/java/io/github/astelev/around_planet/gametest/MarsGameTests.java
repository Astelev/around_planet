package io.github.astelev.around_planet.gametest;
import io.github.astelev.around_planet.mars.*;
import io.github.astelev.around_planet.space.*;
import io.github.astelev.around_planet.lifesupport.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.*;
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class MarsGameTests {
 @GameTest(template="empty",templateNamespace="around_planet",batch="marsTerrain",timeoutTicks=120)
 public static void dimensionGeneratesRedSandStoneBuriedWaterAndPolarDryIce(GameTestHelper h){var mars=h.getLevel().getServer().getLevel(MarsSurface.dimension());h.assertTrue(mars!=null&&mars.getChunkSource().getGenerator() instanceof MarsChunkGenerator,"Mars dimension/generator missing");var generator=(MarsChunkGenerator)mars.getChunkSource().getGenerator();var terrain=generator.terrain();
  var plain=terrain.sample(100,0);h.assertTrue(MarsChunkGenerator.block(plain,plain.height()).is(Blocks.RED_SAND),"Mars surface is not red sand");h.assertTrue(MarsChunkGenerator.block(plain,-30).is(MarsRegistry.STONE.get()),"Mars bedrock is not orange stone");
  boolean water=false,dry=false;for(int x=0;x<10000;x+=67){var sample=terrain.sample(x,0);if(sample.buriedIce()){water=true;h.assertTrue(MarsChunkGenerator.block(sample,sample.height()-12).is(Blocks.PACKED_ICE),"Buried water ice missing");}var polar=terrain.sample(x,terrain.circumference()*.245);if(polar.dryIce()){dry=true;h.assertTrue(MarsChunkGenerator.block(polar,polar.height()).is(MarsRegistry.DRY_ICE.get()),"Polar dry ice missing");}}
  h.assertTrue(water&&dry,"Ice deposits not generated");h.assertTrue(generator.getBiomeSource().possibleBiomes().size()==6,"Mars needs six distinguishable terrain biomes");h.succeed();
 }
 @GameTest(template="empty",templateNamespace="around_planet",batch="marsEnvironment",timeoutTicks=80)
 public static void thinAtmosphereSupportsAerodynamicsButNotBreathingOrCombustion(GameTestHelper h){var mars=h.getLevel().getServer().getLevel(MarsSurface.dimension());var p=new BlockPos(200,80,200);h.assertTrue(VacuumEnvironment.naturallyAirless(mars,p)&&VacuumBlocks.blocked(mars,p,Blocks.FURNACE.defaultBlockState()),"Mars CO2 allowed breathing/combustion");if(net.neoforged.fml.ModList.get().isLoaded("sable")){double pressure=io.github.astelev.around_planet.compat.AtmosphericIntakeEnvironment.pressure(mars,p),earth=io.github.astelev.around_planet.compat.AtmosphericIntakeEnvironment.pressure(h.getLevel(),p);h.assertTrue(pressure>0&&pressure<earth,"Native aerodynamic pressure is zero or terrestrial: "+pressure+" / "+earth);}h.succeed();}
}
