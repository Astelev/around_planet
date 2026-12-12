package io.github.astelev.around_planet.thermal;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
public final class ThermalAccumulatorBlock extends BaseEntityBlock {
 public ThermalAccumulatorBlock(Properties p){super(p);}
 @Override protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec(){return simpleCodec(ThermalAccumulatorBlock::new);}
 @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
 @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new ThermalAccumulatorBlockEntity(p,s);}
 @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide?null:createTickerHelper(t,ThermalRegistry.ACCUMULATOR_TYPE.get(),ThermalAccumulatorBlockEntity::tick);}
 @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,net.minecraft.world.phys.shapes.CollisionContext c){return box(0,0,0,16,16,16);}
 @Override protected void neighborChanged(BlockState s,Level l,BlockPos p,Block b,BlockPos q,boolean moving){ThermalNetworks.invalidate(l);super.neighborChanged(s,l,p,b,q,moving);}
 @Override protected java.util.List<net.minecraft.world.item.ItemStack> getDrops(BlockState s,net.minecraft.world.level.storage.loot.LootParams.Builder params){var drops=super.getDrops(s,params);if(params.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY) instanceof ThermalAccumulatorBlockEntity be)for(var stack:drops)if(stack.is(asItem()))stack.applyComponents(be.stack().getComponentsPatch());return drops;}
 @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){if(!l.isClientSide&&l.getBlockEntity(p) instanceof ThermalAccumulatorBlockEntity be)player.displayClientMessage(net.minecraft.network.chat.Component.translatable("around_planet.thermal.accumulator_status",String.format(java.util.Locale.ROOT,"%.1f",be.port.value()),String.format(java.util.Locale.ROOT,"%.1f",Math.max(0,be.heat.value()-23)*be.storageCapacity()*ThermalConfig.unitJoules()/1000000),be.energy.getEnergyStored(),net.minecraft.network.chat.Component.translatable("around_planet.thermal.accumulator_limit."+be.status)),true);return net.minecraft.world.InteractionResult.sidedSuccess(l.isClientSide);}
}
