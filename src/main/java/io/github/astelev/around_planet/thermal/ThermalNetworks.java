package io.github.astelev.around_planet.thermal;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import io.github.astelev.around_planet.propulsion.*;
/** Topology stores buffer identities/positions only. Pipes have no energy and loaded chunks alone are read. */
public final class ThermalNetworks {
 private record Node(BlockPos pos,ThermalContact heat,List<Direction> faces){}
 private record Component(List<Node> nodes,Set<BlockPos> pipes,Set<BlockPos> sources){}
 private record Cache(long epoch,List<Component> components){}
 private static final Map<Level,Cache> CACHES=new WeakHashMap<>();
 public static void invalidate(Level level){if(!level.isClientSide)CACHES.remove(level);}
 private static List<Node> nodes(List<BlockEntity> machines){var list=new ArrayList<Node>();for(var be:machines){if(be instanceof PropulsionBlockEntity p&&p.kind()==PropulsionRegistry.Kind.THERMAL)list.add(new Node(be.getBlockPos(),p.thermal.heat,List.of(Direction.values())));else if(be instanceof ThermalAccumulatorBlockEntity a)list.add(new Node(be.getBlockPos(),a.contact,List.of(Direction.values())));else if(be instanceof RadiatorBlockEntity r)list.add(new Node(be.getBlockPos(),r.heat,List.of(Direction.values())));else if(be instanceof PeltierBlockEntity p){var d=be.getBlockState().getValue(BlockStateProperties.FACING);list.add(new Node(be.getBlockPos(),p.hot,List.of(d)));list.add(new Node(be.getBlockPos(),p.cold,List.of(d.getOpposite())));}else{var contact=io.github.astelev.around_planet.compat.CrownsIntegration.contact(be);if(contact!=null)list.add(new Node(be.getBlockPos(),contact,List.of(Direction.values())));}}return list;}
 private static List<Component> topology(Level level,List<BlockEntity> machines){var cached=CACHES.get(level);long epoch=level.getGameTime()/20;if(cached!=null&&cached.epoch()==epoch)return cached.components();var nodes=nodes(machines);var byPosition=new HashMap<BlockPos,List<Node>>();for(var n:nodes)byPosition.computeIfAbsent(n.pos(),k->new ArrayList<>()).add(n);var visited=Collections.newSetFromMap(new IdentityHashMap<Object,Boolean>());var result=new ArrayList<Component>();int budget=32768;
  for(var root:nodes){if(!visited.add(root.heat().identity()))continue;var component=new ArrayList<Node>();var queue=new ArrayDeque<Node>();var pipes=new HashSet<BlockPos>();var sources=new HashSet<BlockPos>();queue.add(root);
   while(!queue.isEmpty()){var node=queue.removeFirst();component.add(node);var wire=new ArrayDeque<BlockPos>();for(var face:node.faces())inspect(level,node.pos().relative(face),face,node.heat().foreign(),byPosition,visited,queue,pipes,sources,wire);
    while(!wire.isEmpty()&&budget>0){var pos=wire.removeFirst();budget--;for(var face:Direction.values())inspect(level,pos.relative(face),face,false,byPosition,visited,queue,pipes,sources,wire);}}
   if(!pipes.isEmpty()||component.stream().anyMatch(n->!n.heat().foreign()))result.add(new Component(List.copyOf(component),Set.copyOf(pipes),Set.copyOf(sources)));
  }
  var all=List.copyOf(result);CACHES.put(level,new Cache(epoch,all));return all;
 }
 private static void inspect(Level level,BlockPos p,Direction from,boolean foreignContact,Map<BlockPos,List<Node>> all,Set<Object> visited,ArrayDeque<Node> queue,Set<BlockPos> pipes,Set<BlockPos> sources,ArrayDeque<BlockPos> wire){if(!level.hasChunkAt(p))return;var endpoints=all.get(p);if(endpoints!=null){for(var n:endpoints)if((!foreignContact||!n.heat().foreign())&&n.faces().contains(from.getOpposite())&&visited.add(n.heat().identity()))queue.add(n);return;}var state=level.getBlockState(p);if(state.is(ThermalRegistry.CONDUCTOR.get())){if(pipes.size()<ThermalConfig.NETWORK_LIMIT.get()&&pipes.add(p))wire.add(p);}else if(!state.isAir())sources.add(p);}
 private static double capacity(Component c){double sum=0;for(var n:c.nodes())sum+=n.heat().capacity();return sum;}
 private static void stabilize(Component c){
  var reservoir=new ThermalReservoir(c.nodes().stream().map(Node::heat).toList());double raw=reservoir.temperature(),cap=reservoir.capacity();reservoir.set(raw);
  var stabilizers=c.nodes().stream().map(Node::heat).filter(h->h instanceof AccumulatorContact).map(h->((AccumulatorContact)h).owner()).toList();if(stabilizers.isEmpty())return;
  var ids=new HashSet<Object>();for(var n:c.nodes())ids.add(n.heat().identity());double correction=0,previous=Double.NaN;var ready=new ArrayList<ThermalAccumulatorBlockEntity>();
  for(var a:stabilizers){double observed=a.previous(ids);if(Double.isFinite(observed)){ready.add(a);previous=observed;}}
  if(Double.isFinite(previous)){double delta=(raw-previous)*cap;boolean outward=delta<0;var available=new IdentityHashMap<ThermalAccumulatorBlockEntity,Double>();double total=0;for(var a:ready){double amount=a.availableTransfer(outward);if(amount>0){available.put(a,amount);total+=amount;}else if(Math.abs(delta)>1e-9)a.transfer(-delta);}if(total>0&&Math.abs(delta)>1e-9){double gain=1-Math.pow(1-ThermalConfig.ACCUMULATOR_DAMPING.get(),available.size()),wanted=ThermalDamping.correction(delta,gain),magnitude=Math.min(Math.abs(wanted),total);for(var e:available.entrySet())correction+=e.getKey().transfer(Math.copySign(magnitude*e.getValue()/total,wanted));}}
  double result=raw+correction/cap;reservoir.set(result);for(var a:stabilizers)a.observe(result);
 }
 public static void balance(Level level,List<BlockEntity> machines){var components=topology(level,machines);var averages=new IdentityHashMap<Component,Double>();var supplies=new HashMap<BlockPos,ThermalSources.Supply>();var demand=new HashMap<BlockPos,Double>();for(var c:components)stabilize(c);
  for(var c:components){double sum=0;for(var n:c.nodes())sum+=n.heat().value()*n.heat().capacity();double average=sum/capacity(c);averages.put(c,average);for(var p:c.sources())if(level.hasChunkAt(p)){var source=supplies.computeIfAbsent(p,k->ThermalSources.supply(level,k));if(source.power()>0)demand.merge(p,Math.max(0,source.target()-average)*capacity(c),Double::sum);}}
  for(var c:components){double average=averages.get(c),incoming=0,ceiling=average;double count=capacity(c);for(var p:c.sources()){var source=supplies.get(p);if(source==null||source.power()<=0)continue;double total=demand.getOrDefault(p,0d),needed=Math.max(0,source.target()-average)*count;if(total>0)incoming+=Math.min(source.power(),total)*needed/total;ceiling=Math.max(ceiling,source.target());}average+=Math.min(incoming,Math.max(0,ceiling-average)*count)/count;
   double cold=0;for(var p:c.sources())if(level.hasChunkAt(p))cold=Math.max(cold,ThermalSources.cooling(level.getBlockState(p)));if(cold>0)average=Math.min(average,23-cold);for(var n:c.nodes())n.heat().set(average);stabilize(c);
  }}
 public static ThermalReservoir reservoir(Level level,HeatBuffer buffer){if(level!=null&&!level.isClientSide)for(var c:topology(level,ThermalRuntime.loaded(level)))if(c.nodes().stream().anyMatch(n->n.heat().identity()==buffer.identity())){stabilize(c);return new ThermalReservoir(c.nodes().stream().map(Node::heat).toList(),()->stabilize(c));}return new ThermalReservoir(List.of(buffer));}
 public static void equalize(Level level,List<BlockEntity> machines){for(var c:topology(level,machines))stabilize(c);}
 public static double temperature(Level level,BlockPos pipe){if(level==null||level.isClientSide)return 23;for(var c:topology(level,ThermalRuntime.loaded(level)))if(c.pipes().contains(pipe)){double t=0;for(var n:c.nodes())t+=n.heat().value()*n.heat().capacity();return t/capacity(c);}return 23;}
 public static boolean hasMachines(Level level,BlockPos pipe){for(var c:topology(level,ThermalRuntime.loaded(level)))if(c.pipes().contains(pipe))return true;return false;}
 public static double loadTemperature(Level level,BlockPos pipe){double t=temperature(level,pipe);for(var c:topology(level,ThermalRuntime.loaded(level)))if(c.pipes().contains(pipe)){for(var n:c.nodes())if(level.getBlockEntity(n.pos()) instanceof PeltierBlockEntity p)t=Math.max(t,Math.max(p.hot.value(),p.cold.value()));for(var p:c.sources()){var source=ThermalSources.supply(level,p);if(source.power()>0)t=Math.max(t,source.target());}}return t;}
 public static double engineTemperature(Level level,BlockPos p){return level.getBlockEntity(p) instanceof PropulsionBlockEntity be?be.thermal.temperature():23;}
 public static void consumeIce(net.minecraft.server.level.ServerLevel level,BlockPos ice,double other,net.minecraft.util.RandomSource random){if(!level.hasChunkAt(ice))return;double cold=ThermalSources.cooling(level.getBlockState(ice));if(cold>0&&Math.abs(other-(23-cold))>30&&random.nextDouble()<ThermalConfig.ICE_CHANCE.get()){level.removeBlock(ice,false);invalidate(level);}}
 private ThermalNetworks(){}
}
