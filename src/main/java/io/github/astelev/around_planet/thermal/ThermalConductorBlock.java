package io.github.astelev.around_planet.thermal;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;
public final class ThermalConductorBlock extends Block {
 public static final java.util.Map<Direction,BooleanProperty> CONNECTIONS=java.util.Map.of(Direction.NORTH,BlockStateProperties.NORTH,Direction.SOUTH,BlockStateProperties.SOUTH,Direction.EAST,BlockStateProperties.EAST,Direction.WEST,BlockStateProperties.WEST,Direction.UP,BlockStateProperties.UP,Direction.DOWN,BlockStateProperties.DOWN);
 public ThermalConductorBlock(Properties p){super(p);var state=stateDefinition.any();for(var property:CONNECTIONS.values())state=state.setValue(property,false);registerDefaultState(state);}
 @Override protected com.mojang.serialization.MapCodec<? extends Block> codec(){return simpleCodec(ThermalConductorBlock::new);}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){CONNECTIONS.values().forEach(b::add);}
 private boolean connects(LevelAccessor l,BlockPos p,Direction d){var n=p.relative(d);if(!l.hasChunkAt(n))return false;var s=l.getBlockState(n);return l instanceof Level world&&io.github.astelev.around_planet.compat.CrownsIntegration.contact(world.getBlockEntity(n))!=null||s.is(this)||s.getBlock() instanceof io.github.astelev.around_planet.gas.TankGaugeBlock gauge&&gauge.kind!=io.github.astelev.around_planet.gas.GaugeKind.BAROMETER&&s.getValue(io.github.astelev.around_planet.gas.TankGaugeBlock.FACING)==d||s.getBlock() instanceof io.github.astelev.around_planet.nuclear.FuelRodBlock||s.getBlock() instanceof RadiatorBlock||s.getBlock() instanceof PeltierBlock&&s.getValue(BlockStateProperties.FACING).getAxis()==d.getAxis()||s.is(io.github.astelev.around_planet.propulsion.PropulsionRegistry.THERMAL.get())||ThermalSources.cooling(s)>0||net.neoforged.fml.ModList.get().isLoaded("create")&&l instanceof Level level&&ThermalSources.heat(level,n)>0;}
 @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c){var s=defaultBlockState();for(var d:Direction.values())s=s.setValue(CONNECTIONS.get(d),connects(c.getLevel(),c.getClickedPos(),d));return s;}
 @Override protected BlockState updateShape(BlockState s,Direction d,BlockState n,LevelAccessor l,BlockPos p,BlockPos q){if(l instanceof Level level)ThermalNetworks.invalidate(level);return s.setValue(CONNECTIONS.get(d),connects(l,p,d));}
 @Override protected void neighborChanged(BlockState s,Level l,BlockPos p,Block block,BlockPos from,boolean moving){ThermalNetworks.invalidate(l);super.neighborChanged(s,l,p,block,from,moving);}
 @Override protected void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving){if(!s.is(next.getBlock()))ThermalNetworks.invalidate(l);super.onRemove(s,l,p,next,moving);}
 @Override protected void onPlace(BlockState s,Level l,BlockPos p,BlockState previous,boolean moving){super.onPlace(s,l,p,previous,moving);if(!s.is(previous.getBlock()))ThermalNetworks.invalidate(l);}
 @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){VoxelShape shape=box(4,4,4,12,12,12);for(var d:Direction.values())if(s.getValue(CONNECTIONS.get(d)))shape=Shapes.or(shape,box(d==Direction.WEST?0:5,d==Direction.DOWN?0:5,d==Direction.NORTH?0:5,d==Direction.EAST?16:11,d==Direction.UP?16:11,d==Direction.SOUTH?16:11));return shape;}
 @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){if(!l.isClientSide)player.displayClientMessage(net.minecraft.network.chat.Component.translatable("around_planet.thermal.temperature",String.format(java.util.Locale.ROOT,"%.1f",ThermalNetworks.temperature(l,p))),true);return net.minecraft.world.InteractionResult.sidedSuccess(l.isClientSide);}
 @Override protected void randomTick(BlockState s,net.minecraft.server.level.ServerLevel level,BlockPos p,net.minecraft.util.RandomSource random){if(!ThermalNetworks.hasMachines(level,p))return;double t=ThermalNetworks.loadTemperature(level,p);for(var d:Direction.values())ThermalNetworks.consumeIce(level,p.relative(d),t,random);}
 @Override protected BlockState rotate(BlockState s,Rotation r){var result=s;for(var d:Direction.values())result=result.setValue(CONNECTIONS.get(r.rotate(d)),s.getValue(CONNECTIONS.get(d)));return result;}
 @Override protected BlockState mirror(BlockState s,Mirror m){var result=s;for(var d:Direction.values())result=result.setValue(CONNECTIONS.get(m.mirror(d)),s.getValue(CONNECTIONS.get(d)));return result;}
}
