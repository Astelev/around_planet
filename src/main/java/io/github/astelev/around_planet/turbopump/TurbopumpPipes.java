package io.github.astelev.around_planet.turbopump;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
/** Loaded Create pipe paths only. No chunk loads, world-fluid generation or traversal through pumps. */
public final class TurbopumpPipes {
 public record End(BlockPos pos,Direction face){}
 private record Node(BlockPos pos,Direction from,int depth){}
 public static List<End> find(Level level,BlockPos pump,Direction port,FluidStack fluid,boolean pulling){
  var queue=new ArrayDeque<Node>();var seen=new HashSet<BlockPos>();var out=new java.util.LinkedHashSet<End>();queue.add(new Node(pump.relative(port),port.getOpposite(),0));seen.add(pump);
  int work=0;while(!queue.isEmpty()&&work++<128){var n=queue.removeFirst();if(n.pos.equals(pump)||!level.hasChunkAt(n.pos))continue;
   var state=level.getBlockState(n.pos);if(state.getBlock() instanceof TurbopumpBlock||PumpBlock.isPump(state))continue;
   var flow=BlockEntityBehaviour.get(level,n.pos,FluidTransportBehaviour.TYPE);
   if(flow!=null){if(n.depth>=16||!flow.canHaveFlowToward(state,n.from)||!flow.canPullFluidFrom(fluid,state,n.from)||!seen.add(n.pos))continue;
    for(var side:Direction.values())if(side!=n.from&&flow.canHaveFlowToward(state,side)&&flow.canPullFluidFrom(fluid,state,side))queue.addLast(new Node(n.pos.relative(side),side.getOpposite(),n.depth+1));
   }else if(level.getCapability(Capabilities.FluidHandler.BLOCK,n.pos,n.from)!=null)out.add(new End(n.pos,n.from));
  }
  return new ArrayList<>(out);
 }
 public static IFluidHandler handler(Level level,End end){return level.hasChunkAt(end.pos)?level.getCapability(Capabilities.FluidHandler.BLOCK,end.pos,end.face):null;}
 private TurbopumpPipes(){}
}
