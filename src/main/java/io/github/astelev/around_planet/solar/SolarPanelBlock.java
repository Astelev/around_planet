package io.github.astelev.around_planet.solar;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.*;

public final class SolarPanelBlock extends BaseEntityBlock {
    public SolarPanelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING,Direction.UP)
                .setValue(BlockStateProperties.ATTACHED,false));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return simpleCodec(SolarPanelBlock::new);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){
        builder.add(BlockStateProperties.FACING,BlockStateProperties.ATTACHED);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context){
        var face=context.getClickedFace();
        var support=context.getLevel().getBlockState(context.getClickedPos().relative(face.getOpposite()));
        if(!context.isSecondaryUseActive() && support.is(this) && facing(support).getAxis()!=face.getAxis())return support;
        return defaultBlockState().setValue(BlockStateProperties.FACING,face)
                .setValue(BlockStateProperties.ATTACHED,context.isSecondaryUseActive());
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,
            BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(player.isShiftKeyDown() || !player.mayBuild() || !stack.is(SolarPanelRegistry.ITEM.get()))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        var offset=hit.getLocation().subtract(Vec3.atCenterOf(pos));
        Direction closest=null;
        double best=-Double.MAX_VALUE;
        for(var edge:Direction.values()){
            if(edge.getAxis()==facing(state).getAxis() || !level.getBlockState(pos.relative(edge)).canBeReplaced())continue;
            double score=offset.dot(Vec3.atLowerCornerOf(edge.getNormal()));
            if(score>best){best=score;closest=edge;}
        }
        if(closest==null)return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        var result=((BlockItem)stack.getItem()).place(new BlockPlaceContext(player,hand,stack,
                new BlockHitResult(hit.getLocation(),closest,pos,false)));
        return result.consumesAction()?ItemInteractionResult.sidedSuccess(level.isClientSide):ItemInteractionResult.FAIL;
    }

    static Direction facing(BlockState state){return state.getValue(BlockStateProperties.FACING);}

    // Two pixels thick, with one shared coordinate along the normal for all panels in a sheet.
    static int thicknessStart(BlockState state){
        if(!state.getValue(BlockStateProperties.ATTACHED))return 7;
        return facing(state).getAxisDirection()==Direction.AxisDirection.POSITIVE?0:14;
    }

    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){
        int start=thicknessStart(state);
        return switch(facing(state).getAxis()){
            case X->box(start,0,0,start+2,16,16);
            case Y->box(0,start,0,16,start+2,16);
            case Z->box(0,0,start,16,16,start+2);
        };
    }

    @Override protected BlockState rotate(BlockState state,Rotation rotation){
        return state.setValue(BlockStateProperties.FACING,rotation.rotate(facing(state)));
    }
    @Override protected BlockState mirror(BlockState state,Mirror mirror){
        return state.rotate(mirror.getRotation(facing(state)));
    }
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new SolarPanelEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){
        return level.isClientSide?null:createTickerHelper(type,SolarPanelRegistry.TYPE.get(),SolarPanelEntity::tick);
    }
}
