package io.github.astelev.around_planet.gametest;
import io.github.astelev.around_planet.moon.*;
import io.github.astelev.around_planet.space.MoonSurface;
import net.minecraft.gametest.framework.*;
import net.minecraft.core.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import java.util.*;
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class LunarTerrainGameTests {
 @GameTest(template="empty",templateNamespace="around_planet",batch="moonTerrain",timeoutTicks=400)
 public static void generatedColumnsBiomesAndPolarIceMatchSharedModel(GameTestHelper h){
  var moon=h.getLevel().getServer().getLevel(MoonSurface.dimension());h.assertTrue(moon!=null&&moon.getChunkSource().getGenerator() instanceof MoonChunkGenerator,"Moon did not load new generator");var gen=(MoonChunkGenerator)moon.getChunkSource().getGenerator();var terrain=gen.terrain();h.assertTrue(gen.getBiomeSource().possibleBiomes().size()==4,"Expected exactly four lunar biomes");
  var chosen=new EnumMap<MoonTerrain.Region,BlockPos>(MoonTerrain.Region.class);BlockPos ice=null;
  for(int z=0;z<80&&(chosen.size()<4||ice==null);z++)for(int x=0;x<100;x++){int wx=((int)((x/100.0-.5)*terrain.circumference())>>2)<<2,wz=((int)((z/80.0-.5)*terrain.circumference()/2)>>2)<<2;var s=terrain.sample(wx,wz);chosen.putIfAbsent(s.region(),new BlockPos(wx,s.height(),wz));if(s.ice()&&ice==null)ice=new BlockPos(wx,s.height(),wz);}
  h.assertTrue(chosen.size()==4&&ice!=null,"Missing terrain classes or polar ice");var points=new ArrayList<>(chosen.values());points.add(ice);
  for(var p:points){var s=terrain.sample(p.getX(),p.getZ());moon.getChunkAt(p);h.assertTrue(moon.getHeight(Heightmap.Types.WORLD_SURFACE,p.getX(),p.getZ())==s.height()+1,"Actual column height differs from atlas model at "+p);h.assertTrue(moon.getBlockState(p).is(s.ice()?Blocks.PACKED_ICE:s.rock()?Blocks.STONE:MoonRegistry.REGOLITH.get()),"Wrong lunar surface block");h.assertTrue(moon.getBlockState(p.above()).isAir(),"Unexpected fluid or vegetation");String expected=switch(s.region()){case PLAINS->"moon_plains";case MARE->"moon_mare";case RIM->"moon_crater_mountains";case BASIN->"moon_crater_basin";};var biome=moon.getNoiseBiome(p.getX()>>2,p.getY()>>2,p.getZ()>>2);h.assertTrue(biome.unwrapKey().orElseThrow().location().getPath().equals(expected),"Biome differs from crater geometry");}
  var packet=new io.github.astelev.around_planet.network.MoonTerrainPayload(terrain.circumference(),terrain.seed());var buf=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),moon.registryAccess());try{var codec=io.github.astelev.around_planet.network.MoonTerrainPayload.CODEC;codec.encode(buf,packet);h.assertTrue(codec.decode(buf).equals(packet)&&buf.readableBytes()==0,"Atlas descriptor lost world seed/scale");}finally{buf.release();}h.succeed();
 }

 @GameTest(template="empty",templateNamespace="around_planet",batch="moonOres",timeoutTicks=600)
 public static void nativeOreDecorationGeneratesRequestedMetalsAndNoGems(GameTestHelper h){
   var moon=h.getLevel().getServer().getLevel(MoonSurface.dimension());var generator=(MoonChunkGenerator)moon.getChunkSource().getGenerator();
   for(var biome:generator.getBiomeSource().possibleBiomes()){
     var features=biome.value().getGenerationSettings().features();var keys=new HashSet<String>();
     for(var group:features)for(var holder:group)holder.unwrapKey().ifPresent(key->keys.add(key.location().toString()));
     h.assertTrue(keys.equals(Set.of("around_planet:moon_iron","around_planet:moon_copper","around_planet:moon_ancient_debris")),"Unexpected lunar biome feature: "+keys);
   }
   int iron=0,copper=0,debris=0,rocks=0;
   for(int cz=180;cz<184;cz++)for(int cx=180;cx<184;cx++){
     var chunk=moon.getChunk(cx,cz);
     for(var section:chunk.getSections())if(!section.hasOnlyAir())for(int y=0;y<16;y++)for(int z=0;z<16;z++)for(int x=0;x<16;x++){
       var b=section.getBlockState(x,y,z);if(b.is(Blocks.IRON_ORE)||b.is(Blocks.DEEPSLATE_IRON_ORE))iron++;
       if(b.is(Blocks.COPPER_ORE)||b.is(Blocks.DEEPSLATE_COPPER_ORE))copper++;
       if(b.is(Blocks.ANCIENT_DEBRIS))debris++;
       h.assertTrue(!b.is(Blocks.DIAMOND_ORE)&&!b.is(Blocks.DEEPSLATE_DIAMOND_ORE)&&!b.is(Blocks.EMERALD_ORE)&&!b.is(Blocks.DEEPSLATE_EMERALD_ORE)&&!b.is(Blocks.REDSTONE_ORE)&&!b.is(Blocks.DEEPSLATE_REDSTONE_ORE),"Gem ore generated on Moon");
     }
     for(int z=0;z<16;z++)for(int x=0;x<16;x++){
       int wx=cx*16+x,wz=cz*16+z;var sample=generator.terrain().sample(wx,wz);
       if(sample.rock()){var state=moon.getBlockState(new BlockPos(wx,sample.height(),wz));h.assertTrue(state.is(Blocks.STONE)||state.is(Blocks.IRON_ORE)||state.is(Blocks.COPPER_ORE),"Boulder is covered in regolith");rocks++;}
     }
   }
   h.assertTrue(iron>100&&copper>100&&debris>0,"Missing lunar ores: iron="+iron+" copper="+copper+" debris="+debris);
   h.assertTrue(rocks>0,"Native generation produced no exposed boulders");
   io.github.astelev.around_planet.AroundPlanet.LOGGER.info("MOON_ORES_PASS iron={} copper={} ancient_debris={} boulderColumns={}",iron,copper,debris,rocks);h.succeed();
 }
}
