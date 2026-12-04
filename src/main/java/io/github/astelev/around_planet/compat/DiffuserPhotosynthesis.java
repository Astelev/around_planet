package io.github.astelev.around_planet.compat;

import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.carbon.*;
import it.unimi.dsi.fastutil.longs.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;

/** Incremental round-robin room sampling plus a shared per-plant production allowance. */
public final class DiffuserPhotosynthesis {
    private static final Map<ServerLevel,Work> LEVELS=new WeakHashMap<>();
    private static final class Work {final ArrayDeque<Scan> queue=new ArrayDeque<>();final Long2DoubleOpenHashMap used=new Long2DoubleOpenHashMap();long second=Long.MIN_VALUE,allocationTick=Long.MIN_VALUE,allocationDeadline;int allocationBudget;}
    public static final class Scan {
        final DiffuserCarbon cycle;
        DiffuserPlantRooms.Geometry geometry;
        public LongOpenHashSet plants=new LongOpenHashSet(),machines=new LongOpenHashSet();
        public double units,litUnits;
        private Iterator<BlockPos> cursor;
        private BlockPos cell;
        private int neighbor;
        private LongOpenHashSet seen,next,nextMachines;
        private double nextUnits,nextLitUnits;
        private long finished=Long.MIN_VALUE;
        private boolean queued;
        public Scan(DiffuserCarbon cycle){this.cycle=cycle;}
        public void geometry(DiffuserPlantRooms.Geometry fresh,long now){
            boolean changed=geometry==null?fresh!=null:fresh==null||geometry.token()!=fresh.token()||geometry.revision()!=fresh.revision();
            geometry=fresh;if(changed){plants.clear();machines.clear();units=0;litUnits=0;cursor=null;finished=Long.MIN_VALUE;}
            if(fresh==null)return;
            if(cursor==null&&(finished==Long.MIN_VALUE||now-finished>=100)){cursor=fresh.cells().iterator();cell=null;neighbor=0;seen=new LongOpenHashSet();next=new LongOpenHashSet();nextMachines=new LongOpenHashSet();nextUnits=0;nextLitUnits=0;}
            if(cursor!=null&&!queued){queued=true;LEVELS.computeIfAbsent((ServerLevel)cycle.owner.getLevel(),l->new Work()).queue.addLast(this);}
        }
        private int step(ServerLevel level,int budget,long deadline){int samples=0;while(samples<budget&&System.nanoTime()<deadline){
            if(cell==null){if(!cursor.hasNext()){plants=next;machines=nextMachines;units=nextUnits;litUnits=nextLitUnits;cursor=null;seen=null;next=null;finished=level.getGameTime();break;}cell=cursor.next();neighbor=0;}
            var pos=neighbor==0?cell:cell.relative(Direction.values()[neighbor-1]);if(++neighbor==7)cell=null;samples++;
            if(!seen.add(pos.asLong())||!level.hasChunkAt(pos))continue;
            var state=CompartmentTracker.realBlockState(level,pos);if(io.github.astelev.around_planet.lifesupport.VacuumBlocks.requiresOxygen(state))nextMachines.add(pos.asLong());double value=PlantWeights.units(state);if(value<=0)continue;next.add(pos.asLong());nextUnits+=value;if(PhotosynthesisLight.at(level,pos)>=PlanetConfig.PHOTO_LIGHT.get())nextLitUnits+=value;
        }return samples;}
    }
    public static void tick(ServerLevel level){var work=LEVELS.get(level);if(work==null)return;int budget=PlanetConfig.PHOTO_SCAN_BUDGET.get();long deadline=System.nanoTime()+2_000_000;while(budget>0&&!work.queue.isEmpty()&&System.nanoTime()<deadline){var job=work.queue.removeFirst();job.queued=false;if(!job.cycle.present()||job.geometry==null||job.cursor==null)continue;budget-=job.step(level,Math.min(128,budget),deadline);if(job.cursor!=null){job.queued=true;work.queue.addLast(job);}}}
    public static double allocate(ServerLevel level,LongSet plants,double limit){if(limit<=0)return 0;var work=LEVELS.computeIfAbsent(level,l->new Work());long second=level.getGameTime()/20;if(work.second!=second){work.second=second;work.used.clear();}if(work.allocationTick!=level.getGameTime()){work.allocationTick=level.getGameTime();work.allocationBudget=PlanetConfig.PHOTO_SCAN_BUDGET.get();work.allocationDeadline=System.nanoTime()+2_000_000;}double granted=0;for(long key:plants){if(granted>=limit||work.allocationBudget--<=0||System.nanoTime()>=work.allocationDeadline)break;var pos=BlockPos.of(key);if(!level.hasChunkAt(pos)||PhotosynthesisLight.at(level,pos)<PlanetConfig.PHOTO_LIGHT.get())continue;double rate=PlantWeights.units(CompartmentTracker.realBlockState(level,pos))*PlanetConfig.PHOTO_RATE.get();double available=Math.max(0,rate-work.used.get(key));double take=Math.min(available,limit-granted);if(take>0){work.used.put(key,work.used.get(key)+take);granted+=take;}}return granted;}
    public static void clear(ServerLevel level){LEVELS.remove(level);}
    private DiffuserPhotosynthesis(){}
}
