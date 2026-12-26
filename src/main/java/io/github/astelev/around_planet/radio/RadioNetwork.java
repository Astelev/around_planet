package io.github.astelev.around_planet.radio;
import java.util.*;
import com.simibubi.create.Create;
import com.simibubi.create.content.redstone.link.*;
import net.createmod.catnip.data.Couple;
import net.minecraft.server.level.ServerLevel;
/** Pairwise native receivers avoid relay feedback loops and anchor-dependent signal leakage. */
public final class RadioNetwork {
 private record Pending(ServerLevel level,Couple<RedstoneLinkNetworkHandler.Frequency> key){}
 private record Actor(IRedstoneLinkable link,RadioRuntime.Site site,int boost,int power){}
 private static final Set<Pending> UPDATING=new HashSet<>(),DEFERRED=new HashSet<>();
 public static void flush(){var work=List.copyOf(DEFERRED);DEFERRED.clear();for(var p:work)refresh(p.level(),p.key());}
 public static void clear(){UPDATING.clear();DEFERRED.clear();}
 public static void refresh(ServerLevel l,Couple<RedstoneLinkNetworkHandler.Frequency> key){var set=Create.REDSTONE_LINK_NETWORK_HANDLER.networksIn(l).get(key);if(set!=null&&!set.isEmpty())update(l,key,set,null);}
 public static void update(ServerLevel l,IRedstoneLinkable changed){var handler=Create.REDSTONE_LINK_NETWORK_HANDLER;update(l,changed.getNetworkKey(),handler.getNetworkOf(l,changed),changed);}
 private static void update(ServerLevel l,Couple<RedstoneLinkNetworkHandler.Frequency> key,Set<IRedstoneLinkable> network,IRedstoneLinkable changed){var pending=new Pending(l,key);if(!UPDATING.add(pending)){DEFERRED.add(pending);return;}
  try{Create.REDSTONE_LINK_NETWORK_HANDLER.globalPowerVersion.incrementAndGet();network.removeIf(link->!link.isAlive());var actors=new ArrayList<Actor>();for(var link:List.copyOf(network)){var site=RadioRuntime.site(l,link.getLocation());actors.add(new Actor(link,site,RadioRuntime.boost(l,key,site),Math.clamp(link.getTransmittedStrength(),0,15)));}
   double normal=com.simibubi.create.infrastructure.config.AllConfigs.server().logistics.linkRange.get();
   if(changed instanceof LinkBehaviour link&&link.isListening())link.newPosition=true;
   for(var receiver:actors)if(receiver.link().isAlive()&&receiver.link().isListening()){int signal=0;for(var source:actors)if(source.link().isAlive()&&source.power()>signal){double range=RadioMath.effectiveRange(normal,source.boost(),receiver.boost(),Objects.equals(source.site().frame(),receiver.site().frame()));if(RadioMath.reaches(RadioRuntime.distanceSquared(l,source.site(),receiver.site()),range))signal=source.power();}receiver.link().setReceivedStrength(signal);}
  }finally{UPDATING.remove(pending);}
 }
 private RadioNetwork(){}
}
