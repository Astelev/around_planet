package io.github.astelev.around_planet.chlorella;

import com.mojang.serialization.MapCodec;
import io.github.astelev.around_planet.carbon.PhotosynthesisLight;
import io.github.astelev.around_planet.lifesupport.VacuumPlantGrowth;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.*;
import java.util.*;

/** A suspended aquatic colony: no seabed support, no dry form or passive duplication. */
public final class ChlorellaBlock extends BushBlock implements BonemealableBlock, BucketPickup, LiquidBlockContainer {
    public static final MapCodec<ChlorellaBlock> CODEC=simpleCodec(ChlorellaBlock::new);
    public ChlorellaBlock(BlockBehaviour.Properties properties){super(properties);}
    @Override public MapCodec<ChlorellaBlock> codec(){return CODEC;}
    @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos){return true;}
    @Override protected FluidState getFluidState(BlockState state){return Fluids.WATER.getSource(false);}
    @Override protected BlockState updateShape(BlockState state,Direction face,BlockState other,LevelAccessor level,BlockPos pos,BlockPos neighbor){level.scheduleTick(pos,Fluids.WATER,Fluids.WATER.getTickDelay(level));return state;}
    @Override public boolean canPlaceLiquid(Player player,BlockGetter level,BlockPos pos,BlockState state,Fluid fluid){return false;}
    @Override public boolean placeLiquid(LevelAccessor level,BlockPos pos,BlockState state,FluidState fluid){return false;}
    public static boolean water(LevelReader level,BlockPos pos){var state=level.getBlockState(pos);return state.is(Blocks.WATER)&&state.getFluidState().isSource();}
    /** Incident light at the top face, before the water cell attenuates it by one level. */
    public static int reproductionLight(LevelReader level,BlockPos pos){
        if(level instanceof ServerLevel server)return Math.max(PhotosynthesisLight.at(server,pos),PhotosynthesisLight.at(server,pos.above()));
        return Math.max(level.getMaxLocalRawBrightness(pos),level.getMaxLocalRawBrightness(pos.above()));
    }
    private static boolean lit(LevelReader level,BlockPos pos){return reproductionLight(level,pos)==15;}
    private static List<BlockPos> targets(LevelReader level,BlockPos pos){
        var targets=new ArrayList<BlockPos>(6);
        for(var direction:Direction.values()){var target=pos.relative(direction);if(level.hasChunkAt(target)&&water(level,target)&&(!(level instanceof ServerLevel server)||!VacuumPlantGrowth.blocked(server,target)))targets.add(target);}
        return targets;
    }
    @Override public boolean isValidBonemealTarget(LevelReader level,BlockPos pos,BlockState state){return lit(level,pos)&&(!(level instanceof ServerLevel server)||!VacuumPlantGrowth.blocked(server,pos))&&!targets(level,pos).isEmpty();}
    @Override public boolean isBonemealSuccess(Level level,RandomSource random,BlockPos pos,BlockState state){return random.nextFloat()<.5f;}
    @Override public void performBonemeal(ServerLevel level,RandomSource random,BlockPos pos,BlockState state){
        if(!isValidBonemealTarget(level,pos,state))return;
        var targets=targets(level,pos);if(!targets.isEmpty())level.setBlockAndUpdate(targets.get(random.nextInt(targets.size())),defaultBlockState());
    }
    @Override public ItemStack pickupBlock(Player player,LevelAccessor level,BlockPos pos,BlockState state){return level.setBlock(pos,Blocks.WATER.defaultBlockState(),3)?new ItemStack(ChlorellaRegistry.BUCKET.get()):ItemStack.EMPTY;}
    @Override public Optional<SoundEvent> getPickupSound(){return Optional.of(SoundEvents.BUCKET_FILL);}
    @Override public ItemStack getCloneItemStack(LevelReader level,BlockPos pos,BlockState state){return new ItemStack(ChlorellaRegistry.BUCKET.get());}
}
