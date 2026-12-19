package io.github.astelev.around_planet.compat;
import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.space.*;
import io.github.astelev.around_planet.lifesupport.HullPressureRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import java.util.*;
public final class VacuumHullPressure {
 public record Context(int depth,Set<BlockPos> supplied){}
 private static final ThreadLocal<Context> ACTIVE=new ThreadLocal<>();
 public static Context current(){return ACTIVE.get();}
 public static int depth(Level level,double x,double y,double z){if(!PlanetConfig.HULL_PRESSURE.get())return 0;if(level.dimension().equals(Level.OVERWORLD)&&(y>=PlanetConfig.SPACE_ENTRY.get()||SpaceCells.contains(level,x,y,z)))return PlanetConfig.SPACE_HULL_DEPTH.get();return HullPressureRules.dimension(PlanetConfig.HULL_DEPTHS.get(),level.dimension().location().toString());}
 public static Context enter(dev.ryanhcode.sable.sublevel.ServerSubLevel ship){var old=ACTIVE.get();var level=ship.getLevel();var p=ship.logicalPose().position();int depth=depth(level,p.x(),p.y(),p.z());if(depth<=0){ACTIVE.remove();return old;}var rooms=new HashSet<BlockPos>();if(level instanceof ServerLevel server)for(var room:com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker.getCompartments(ship.getUniqueId()))if(DeepSeasAir.supplied(server,ship,room))rooms.add(room.anchor());ACTIVE.set(new Context(rooms.isEmpty()?0:depth,Set.copyOf(rooms)));return old;}
 public static void restore(Context old){if(old==null)ACTIVE.remove();else ACTIVE.set(old);}
 private VacuumHullPressure(){}
}
