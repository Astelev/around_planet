package io.github.astelev.around_planet.thermal;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Loaded-only component sampling once per second; values never retain worlds or block entities. */
public final class ThermalNetworks {
 private record Sample(double temperature,List<BlockPos> loads){}
 private static final class Cache {
  long epoch;
  final Map<BlockPos,Sample> values=new HashMap<>();
  Cache(long epoch){this.epoch=epoch;}
 }
 private static final Map<Level,Cache> CACHES=new WeakHashMap<>();
 public static void invalidate(Level level){if(!level.isClientSide)CACHES.remove(level);}
 public static double temperature(Level level,BlockPos start){
  if(level==null||level.isClientSide||!level.hasChunkAt(start))return ThermalMath.AMBIENT;
  long epoch=level.getGameTime()/20;
  var cache=CACHES.computeIfAbsent(level,k->new Cache(epoch));
  if(cache.epoch!=epoch){cache.values.clear();cache.epoch=epoch;}
  var value=cache.values.get(start);
  if(value!=null)return value.temperature();
  var queue=new ArrayDeque<BlockPos>();
  var nodes=new HashSet<BlockPos>();
  var sources=new HashSet<BlockPos>();
  var loads=new HashSet<BlockPos>();
  queue.add(start.immutable());nodes.add(start.immutable());
  double heat=0,cooling=0;int cold=0;
  while(!queue.isEmpty()){
   var p=queue.removeFirst();
   for(var face:Direction.values()){
    var n=p.relative(face);
    if(!level.hasChunkAt(n))continue;
    var state=level.getBlockState(n);
    if(state.is(ThermalRegistry.CONDUCTOR.get())){
     if(nodes.size()<ThermalConfig.NETWORK_LIMIT.get()&&nodes.add(n))queue.add(n);
    }else{
     if(state.getBlock() instanceof PeltierBlock&&state.getValue(BlockStateProperties.FACING).getAxis()==face.getAxis())loads.add(n.relative(face));
     if(sources.add(n)){
      heat+=ThermalSources.heat(level,n);
      double c=ThermalSources.cooling(state);
      if(c>0){cooling+=c;cold++;}
     }
    }
   }
  }
  double result=Math.min(ThermalConfig.MAX_TEMPERATURE.get(),ThermalMath.source(heat,cold==0?0:cooling/cold));
  if(cache.values.size()+nodes.size()>32768)cache.values.clear();
  var sample=new Sample(result,List.copyOf(loads));
  for(var p:nodes)cache.values.put(p,sample);
  return result;
 }
 /** A cold network sees the warm opposite faces of attached generators, without recursive load queries. */
 public static double loadTemperature(Level level,BlockPos pipe){
  double t=temperature(level,pipe);
  var cache=CACHES.get(level);
  var sample=cache==null?null:cache.values.get(pipe);
  if(sample!=null)for(var load:sample.loads())t=Math.max(t,ThermalSources.at(level,load));
  return t;
 }
 public static double engineTemperature(Level level,BlockPos engine){
  double heat=0,cooling=0,pipes=0;int count=0,n=0;
  for(var face:Direction.values()){
   var p=engine.relative(face);
   if(!level.hasChunkAt(p))continue;
   if(level.getBlockState(p).is(ThermalRegistry.CONDUCTOR.get())){pipes+=temperature(level,p);n++;}
   else{heat+=ThermalSources.heat(level,p);double c=ThermalSources.cooling(level.getBlockState(p));if(c>0){cooling+=c;count++;}}
  }
  return n>0?pipes/n:Math.min(ThermalConfig.MAX_TEMPERATURE.get(),ThermalMath.source(heat,count==0?0:cooling/count));
 }
 public static void consumeIce(net.minecraft.server.level.ServerLevel level,BlockPos ice,double other,net.minecraft.util.RandomSource random){
  if(!level.hasChunkAt(ice))return;
  double cold=ThermalSources.cooling(level.getBlockState(ice));
  if(cold>0&&Math.abs(other-(ThermalMath.AMBIENT-cold))>30&&random.nextDouble()<ThermalConfig.ICE_CHANCE.get()){
   level.removeBlock(ice,false);invalidate(level);
  }
 }
 private ThermalNetworks(){}
}
