package io.github.astelev.around_planet.mars;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.*;
import java.util.stream.Stream;
public final class MarsBiomeSource extends BiomeSource {
 public static final MapCodec<MarsBiomeSource> CODEC=RecordCodecBuilder.mapCodec(i->i.group(Biome.CODEC.fieldOf("dunes").forGetter((MarsBiomeSource s)->s.dunes),Biome.CODEC.fieldOf("craters").forGetter((MarsBiomeSource s)->s.craters),Biome.CODEC.fieldOf("mountains").forGetter((MarsBiomeSource s)->s.mountains),Biome.CODEC.fieldOf("lake").forGetter((MarsBiomeSource s)->s.lake),Biome.CODEC.fieldOf("river").forGetter((MarsBiomeSource s)->s.river),Biome.CODEC.fieldOf("polar").forGetter((MarsBiomeSource s)->s.polar)).apply(i,MarsBiomeSource::new));
 private final Holder<Biome> dunes,craters,mountains,lake,river,polar;private volatile long seed;
 public MarsBiomeSource(Holder<Biome> dunes,Holder<Biome> craters,Holder<Biome> mountains,Holder<Biome> lake,Holder<Biome> river,Holder<Biome> polar){this.dunes=dunes;this.craters=craters;this.mountains=mountains;this.lake=lake;this.river=river;this.polar=polar;}
 public void seed(long value){seed=value;}
 public MarsTerrain terrain(){double earth=io.github.astelev.around_planet.PlanetConfig.SPEC.isLoaded()?io.github.astelev.around_planet.PlanetConfig.PLANET_SIZE.get():131072;return new MarsTerrain(io.github.astelev.around_planet.space.MarsSurface.circumference(earth),seed);}
 @Override protected MapCodec<? extends BiomeSource> codec(){return CODEC;}
 @Override protected Stream<Holder<Biome>> collectPossibleBiomes(){return Stream.of(dunes,craters,mountains,lake,river,polar);}
 @Override public Holder<Biome> getNoiseBiome(int x,int y,int z,Climate.Sampler sampler){return switch(terrain().sample(x*4.0,z*4.0).region()){case DUNES->dunes;case CRATERS->craters;case MOUNTAINS->mountains;case LAKE->lake;case RIVER->river;case POLAR->polar;};}
}
