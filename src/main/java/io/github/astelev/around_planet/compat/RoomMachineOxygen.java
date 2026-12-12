package io.github.astelev.around_planet.compat;

import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.carbon.*;
import io.github.astelev.around_planet.lifesupport.VacuumEnvironment;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import it.unimi.dsi.fastutil.longs.*;
import java.util.*;

/** Reuse the room scan's candidates. Bounded shared billing, no chunk loads or repeated terrain scans. */
public final class RoomMachineOxygen {
    private record Job(DiffuserCarbon cycle,DiffuserPlantRooms.Geometry geometry,LongIterator positions){}
    private static final class Work {
        final ArrayDeque<Job> jobs=new ArrayDeque<>();
        final Set<DiffuserCarbon> queued=Collections.newSetFromMap(new IdentityHashMap<>());
        final Long2IntOpenHashMap paid=new Long2IntOpenHashMap();long second=Long.MIN_VALUE;
    }
    private static final Map<ServerLevel,Work> LEVELS=new WeakHashMap<>();
    public static void enqueue(DiffuserCarbon cycle,DiffuserPlantRooms.Geometry geometry){
        if(!PlanetConfig.MACHINE_OXYGEN.get()||geometry==null||cycle.scan.machines.isEmpty()||cycle.oxygen.isEmpty())return;
        var level=(ServerLevel)cycle.owner.getLevel();var work=LEVELS.computeIfAbsent(level,l->new Work());
        if(work.queued.add(cycle))work.jobs.addLast(new Job(cycle,geometry,cycle.scan.machines.iterator()));
    }
    private static boolean valid(Job job){
        var c=job.cycle;if(!c.present()||c.oxygen.isEmpty()||!c.owner.getLevel().hasNeighborSignal(c.owner.getBlockPos()))return false;
        var fresh=DiffuserPlantRooms.find(c.owner);
        return fresh!=null&&fresh.token()==job.geometry.token()&&fresh.revision()==job.geometry.revision();
    }
    public static void tick(ServerLevel level){
        var work=LEVELS.get(level);if(work==null)return;
        if(!PlanetConfig.MACHINE_OXYGEN.get()){work.jobs.clear();work.queued.clear();work.paid.clear();return;}
        long second=level.getGameTime()/20;if(work.second!=second){work.second=second;work.paid.clear();}
        int budget=PlanetConfig.PHOTO_SCAN_BUDGET.get();long deadline=System.nanoTime()+2_000_000;
        while(budget>0&&!work.jobs.isEmpty()&&System.nanoTime()<deadline){
            var job=work.jobs.removeFirst();if(!valid(job)){work.queued.remove(job.cycle);continue;}
            int batch=Math.min(128,budget);while(batch-->0&&job.positions.hasNext()&&System.nanoTime()<deadline){budget--;
                var pos=BlockPos.of(job.positions.nextLong());if(!level.hasChunkAt(pos)||!VacuumEnvironment.outside(level,pos))continue;
                var state=CompartmentTracker.realBlockState(level,pos);int required=MachineOxygenRules.rate(state);if(required<=0||!MachineOxygenRules.active(level,pos,state))continue;
                int left=required-work.paid.get(pos.asLong());if(left<=0)continue;
                int actual=job.cycle.consume(left,FluidAction.EXECUTE).getAmount();if(actual>0)work.paid.addTo(pos.asLong(),actual);
                if(job.cycle.oxygen.isEmpty())break;
            }
            if(job.positions.hasNext()&&!job.cycle.oxygen.isEmpty())work.jobs.addLast(job);else work.queued.remove(job.cycle);
        }
    }
    public static void clear(ServerLevel level){LEVELS.remove(level);}
    private RoomMachineOxygen(){}
}
