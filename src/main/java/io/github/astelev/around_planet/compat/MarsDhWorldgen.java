package io.github.astelev.around_planet.compat;
import io.github.astelev.around_planet.mars.*;
import io.github.astelev.around_planet.space.MarsSurface;
import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.interfaces.override.worldGenerator.AbstractDhApiChunkWorldGenerator;
import com.seibel.distanthorizons.api.interfaces.world.IDhApiLevelWrapper;
import com.seibel.distanthorizons.api.interfaces.block.*;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiLevelLoadEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiEventParam;
import com.seibel.distanthorizons.api.objects.data.*;
import com.seibel.distanthorizons.api.enums.worldGeneration.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import java.util.*;
/** Direct, exact height-field LOD columns. No temporary Minecraft chunks or worldgen pipeline. */
public final class MarsDhWorldgen extends AbstractDhApiChunkWorldGenerator {
 private final MarsTerrain terrain;private final Map<MarsTerrain.Region,IDhApiBiomeWrapper> biomes=new EnumMap<>(MarsTerrain.Region.class);
 private final IDhApiBlockStateWrapper sand,ice,dry,stone,bedrock;private volatile boolean closed;
 public static final java.util.concurrent.atomic.AtomicLong generated=new java.util.concurrent.atomic.AtomicLong();
 public static void init(){DhApi.events.bind(DhApiLevelLoadEvent.class,new DhApiLevelLoadEvent(){@Override public void onLevelLoad(DhApiEventParam<DhApiLevelLoadEvent.EventParam> e){var wrapper=e.value.levelWrapper;if(wrapper.getWrappedMcObject() instanceof ServerLevel level&&level.dimension().equals(MarsSurface.dimension())&&level.getChunkSource().getGenerator() instanceof MarsChunkGenerator){var result=DhApi.worldGenOverrides.registerWorldGeneratorOverride(wrapper,new MarsDhWorldgen(level,wrapper));io.github.astelev.around_planet.AroundPlanet.LOGGER.info("MARS_DH_GENERATOR registered={} message={}",result.success,result.message);}}});}
 public MarsDhWorldgen(ServerLevel level,IDhApiLevelWrapper wrapper){terrain=((MarsChunkGenerator)level.getChunkSource().getGenerator()).terrain();var f=DhApi.Delayed.wrapperFactory;sand=f.getBlockStateWrapper(new Object[]{Blocks.RED_SAND.defaultBlockState()},wrapper);ice=f.getBlockStateWrapper(new Object[]{Blocks.PACKED_ICE.defaultBlockState()},wrapper);dry=f.getBlockStateWrapper(new Object[]{MarsRegistry.DRY_ICE.get().defaultBlockState()},wrapper);stone=f.getBlockStateWrapper(new Object[]{MarsRegistry.STONE.get().defaultBlockState()},wrapper);bedrock=f.getBlockStateWrapper(new Object[]{Blocks.BEDROCK.defaultBlockState()},wrapper);for(var region:MarsTerrain.Region.values()){String path="mars_"+region.name().toLowerCase(java.util.Locale.ROOT);var holder=level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("around_planet",path)));biomes.put(region,f.getBiomeWrapper(new Object[]{holder},wrapper));}}
 @Override public EDhApiWorldGeneratorReturnType getReturnType(){return EDhApiWorldGeneratorReturnType.API_CHUNKS;}
 @Override public int getPriority(){return 100;}
 @Override public Object[] generateChunk(int x,int z,EDhApiDistantGeneratorMode mode){throw new UnsupportedOperationException("Mars uses API_CHUNKS");}
 @Override public DhApiChunk generateApiChunk(int chunkX,int chunkZ,EDhApiDistantGeneratorMode mode){if(closed)throw new java.util.concurrent.CancellationException("Martian generator closed");var chunk=DhApiChunk.create(chunkX,chunkZ,-64,320);for(int z=0;z<16;z++)for(int x=0;x<16;x++){var sample=terrain.sample(chunkX*16+x,chunkZ*16+z);var biome=biomes.get(sample.region());int top=sample.groundHeight()+1;var points=new ArrayList<DhApiTerrainDataPoint>(6);points.add(point(-64,-60,bedrock,biome));int bottom=-60;if(sample.buriedIce()){points.add(point(bottom,top-17,stone,biome));points.add(point(top-17,top-9,ice,biome));bottom=top-9;}int depth=sample.region()==MarsTerrain.Region.POLAR?4:sample.sandDepth();if(bottom<top-depth)points.add(point(bottom,top-depth,stone,biome));if(depth>0)points.add(point(top-depth,top,sample.region()==MarsTerrain.Region.POLAR?(sample.dryIce()?dry:ice):sand,biome));if(sample.boulderHeight()>0)points.add(point(top,sample.height()+1,stone,biome));chunk.setDataPoints(x,z,points);}generated.incrementAndGet();return chunk;}
 private static DhApiTerrainDataPoint point(int bottom,int top,IDhApiBlockStateWrapper block,IDhApiBiomeWrapper biome){return DhApiTerrainDataPoint.create((byte)0,0,15,bottom,top,block,biome);}
 @Override public void preGeneratorTaskStart(){}@Override public void close(){closed=true;}
}
