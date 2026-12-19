package io.github.astelev.around_planet.compat;
import com.maxenonyme.createsubmarine.submarine.config.*;
import com.maxenonyme.createsubmarine.submarine.system.SubmarinePressureSystem;
import io.github.astelev.around_planet.lifesupport.HullPressureRules;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;
/** Ordinary-world room adapter: native material strengths, multipliers and crack probabilities. */
public final class StationaryHullPressure {
 private record Crack(BlockState state,int level){}
 private static final class Work {long revision;long[] walls;int cursor;Work(long revision,long[] walls){this.revision=revision;this.walls=walls;}}
 private static final class Data {long tick=Long.MIN_VALUE;int budget;final Set<Long> seen=new HashSet<>();final Map<BlockPos,Work> sources=new HashMap<>();final Map<Long,Crack> cracks=new HashMap<>();}
 private static final Map<ServerLevel,Data> DATA=new WeakHashMap<>();
 private static int animation(BlockPos p){return p.hashCode()|Integer.MIN_VALUE;}
 public static void clear(ServerLevel level){var d=DATA.remove(level);if(d!=null)for(var key:d.cracks.keySet())level.destroyBlockProgress(animation(BlockPos.of(key)),BlockPos.of(key),-1);}
 public static void forget(ServerLevel level,BlockPos source){var d=DATA.get(level);if(d==null)return;var work=d.sources.remove(source);if(work!=null)for(long key:work.walls)if(d.cracks.remove(key)!=null){var p=BlockPos.of(key);level.destroyBlockProgress(animation(p),p,-1);}}
 public static void tick(ServerLevel level,BlockPos source,long revision,LongOpenHashSet walls,boolean live){
  int depth=VacuumHullPressure.depth(level,source.getX()+.5,source.getY()+.5,source.getZ()+.5);
  if(!live||depth<=0||SubmarineConfig.DISABLE_IMPLOSION.get()){forget(level,source);return;}if(level.getGameTime()%20!=0||walls.isEmpty())return;
  var d=DATA.computeIfAbsent(level,k->new Data());if(d.tick!=level.getGameTime()){d.tick=level.getGameTime();d.budget=512;d.seen.clear();}
  var work=d.sources.get(source);if(work==null||work.revision!=revision){forget(level,source);work=new Work(revision,walls.toLongArray());d.sources.put(source,work);}int count=Math.min(32,work.walls.length);
  for(int i=0;i<count&&d.budget>0;i++){long key=work.walls[work.cursor];work.cursor=(work.cursor+1)%work.walls.length;if(!d.seen.add(key))continue;d.budget--;var p=BlockPos.of(key);if(!level.hasChunkAt(p))continue;var state=level.getBlockState(p);if(state.isAir()||!state.getFluidState().isEmpty())continue;var actual=SubmarinePressureSystem.getActualBlockState(level,p,state);var property=HullStrengthConfig.getFor(actual).orElse(null);if(property==null||level.random.nextDouble()>=HullPressureRules.chance(depth,property.maxWaterDepth(),property.implosionChance()))continue;
   var old=d.cracks.get(key);int crack=old!=null&&old.state()==state?old.level()+1:1;if(crack>=4){if(!HullPressureRules.canBreak(depth,property.maxWaterDepth()))continue;d.cracks.remove(key);level.destroyBlockProgress(animation(p),p,-1);level.destroyBlock(p,true);return;}
   d.cracks.put(key,new Crack(state,crack));level.destroyBlockProgress(animation(p),p,crack*3-1);
  }
 }
 private StationaryHullPressure(){}
}
