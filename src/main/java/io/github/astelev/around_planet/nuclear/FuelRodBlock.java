package io.github.astelev.around_planet.nuclear;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
public final class FuelRodBlock extends BaseEntityBlock {
 public FuelRodBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.POWERED,false));}
 @Override protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec(){return simpleCodec(FuelRodBlock::new);}
 @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.POWERED);}
 @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
 @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new FuelRodBlockEntity(p,s);}
 @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide?null:createTickerHelper(t,NuclearRegistry.ROD_TYPE.get(),FuelRodBlockEntity::tick);}
 @Override protected java.util.List<net.minecraft.world.item.ItemStack> getDrops(BlockState s,net.minecraft.world.level.storage.loot.LootParams.Builder params){var be=params.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY);return be instanceof FuelRodBlockEntity rod&&rod.decay()<1?java.util.List.of(rod.stack()):java.util.List.of();}
 @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){if(!l.isClientSide&&l.getBlockEntity(p) instanceof FuelRodBlockEntity be){var supply=be.supply();player.displayClientMessage(net.minecraft.network.chat.Component.translatable("around_planet.nuclear.rod_status",String.format(java.util.Locale.ROOT,"%.3f",be.decay()*100),String.format(java.util.Locale.ROOT,"%.0f",supply.target()),String.format(java.util.Locale.ROOT,"%.1f",supply.power())),true);}return net.minecraft.world.InteractionResult.sidedSuccess(l.isClientSide);}
 @Override protected void neighborChanged(BlockState s,Level l,BlockPos p,Block b,BlockPos q,boolean moving){io.github.astelev.around_planet.thermal.ThermalNetworks.invalidate(l);super.neighborChanged(s,l,p,b,q,moving);}
}
