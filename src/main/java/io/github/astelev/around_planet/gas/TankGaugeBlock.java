package io.github.astelev.around_planet.gas;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class TankGaugeBlock extends BaseEntityBlock implements com.simibubi.create.content.equipment.wrench.IWrenchable {
    public static final DirectionProperty FACING=DirectionProperty.create("facing",direction->direction!=Direction.DOWN);
    public static final BooleanProperty POWERED=BlockStateProperties.POWERED;
    public final GaugeKind kind;
    public TankGaugeBlock(Properties properties,GaugeKind kind){super(properties);this.kind=kind;registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(POWERED,false));}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return simpleCodec(p->new TankGaugeBlock(p,kind));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING,POWERED);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new TankGaugeBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return level.isClientSide?null:createTickerHelper(type,PressureTankRegistry.GAUGE_TYPE.get(),TankGaugeBlockEntity::tick);}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){
        double lo=kind==GaugeKind.THERMOMETER?5:3,hi=16-lo;
        return switch(state.getValue(FACING)){
            case NORTH->Block.box(lo,2,11,hi,14,16);
            case SOUTH->Block.box(lo,2,0,hi,14,5);
            case WEST->Block.box(11,2,lo,16,14,hi);
            case EAST->Block.box(0,2,lo,5,14,hi);
            case UP->Block.box(lo,0,2,hi,5,14);
            default->Shapes.empty();
        };
    }
    /** A probe can pass through one block of the tank's wool jacket. No extra heat leak. */
    public static BlockPos tankPosition(BlockGetter level,BlockPos pos,Direction face){
        var support=pos.relative(face.getOpposite());if(level instanceof LevelReader reader&&!reader.hasChunkAt(support))return null;var state=level.getBlockState(support);
        if(state.is(PressureTankRegistry.BLOCK.get()))return support;
        if(state.is(BlockTags.WOOL)){
            var behind=support.relative(face.getOpposite());
            if(level instanceof LevelReader reader&&!reader.hasChunkAt(behind))return null;
            if(level.getBlockState(behind).is(PressureTankRegistry.BLOCK.get()))return behind;
        }
        return null;
    }
    public static BlockPos probePosition(BlockGetter level,BlockPos pos,Direction face,GaugeKind kind){
        var support=pos.relative(face.getOpposite());if(level instanceof LevelReader reader&&!reader.hasChunkAt(support))return null;
        if(kind==GaugeKind.DOSIMETER){var state=level.getBlockState(support);return state.isFaceSturdy(level,support,face)||state.is(PressureTankRegistry.BLOCK.get())||state.is(io.github.astelev.around_planet.thermal.ThermalRegistry.CONDUCTOR.get())?support:null;}
        var tank=tankPosition(level,pos,face);if(tank!=null)return tank;if(kind!=GaugeKind.THERMOMETER)return null;
        if(level.getBlockState(support).is(BlockTags.WOOL)){support=support.relative(face.getOpposite());if(level instanceof LevelReader reader&&!reader.hasChunkAt(support))return null;}
        return level.getBlockState(support).is(io.github.astelev.around_planet.thermal.ThermalRegistry.CONDUCTOR.get())?support:null;
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){
        var face=context.getClickedFace();if(face==Direction.DOWN)return null;
        return probePosition(context.getLevel(),context.getClickedPos(),face,kind)==null?null:defaultBlockState().setValue(FACING,face);
    }
    @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
        var support=pos.relative(state.getValue(FACING).getOpposite());
        if(!level.hasChunkAt(support))return true;
        var behind=level.getBlockState(support);if(kind==GaugeKind.DOSIMETER)return probePosition(level,pos,state.getValue(FACING),kind)!=null;return behind.is(PressureTankRegistry.BLOCK.get())||behind.is(BlockTags.WOOL)||kind==GaugeKind.THERMOMETER&&behind.is(io.github.astelev.around_planet.thermal.ThermalRegistry.CONDUCTOR.get());
    }
    @Override protected BlockState updateShape(BlockState state,Direction side,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos other){
        if(side==state.getValue(FACING).getOpposite()&&!canSurvive(state,level,pos))return Blocks.AIR.defaultBlockState();
        return super.updateShape(state,side,neighbor,level,pos,other);
    }
    @Override public BlockState getRotatedBlockState(BlockState state,Direction face){
        var direction=state.getValue(FACING);
        if(direction.getAxis()==face.getAxis())return state;
        var rotated=direction.getClockWise(face.getAxis());
        return rotated==Direction.DOWN?state:state.setValue(FACING,rotated);
    }
    @Override protected BlockState rotate(BlockState state,Rotation rotation){return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState state,Mirror mirror){return rotate(state,mirror.getRotation(state.getValue(FACING)));}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(!level.isClientSide&&level.getBlockEntity(pos) instanceof TankGaugeBlockEntity be&&!player.isSpectator())
            player.openMenu(be,b->{b.writeBlockPos(pos);b.writeDouble(be.threshold);b.writeBoolean(be.below);if(kind==GaugeKind.DOSIMETER){b.writeDouble(be.rangeZero);b.writeDouble(be.rangeFull);}});
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected boolean isSignalSource(BlockState state){return true;}
    @Override protected int getSignal(BlockState state,BlockGetter level,BlockPos pos,Direction side){return kind==GaugeKind.DOSIMETER?level.getBlockEntity(pos) instanceof TankGaugeBlockEntity be?be.signal():0:state.getValue(POWERED)?15:0;}
    @Override protected int getDirectSignal(BlockState state,BlockGetter level,BlockPos pos,Direction side){return getSignal(state,level,pos,side);}
    public static void notifyPower(Level level,BlockPos pos,BlockState state){
        level.updateNeighborsAt(pos,state.getBlock());level.updateNeighborsAt(pos.relative(state.getValue(FACING).getOpposite()),state.getBlock());
    }
    @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState replacement,boolean moving){
        super.onRemove(state,level,pos,replacement,moving);
        if(!state.is(replacement.getBlock())&&state.getValue(POWERED))notifyPower(level,pos,state);
    }
}
