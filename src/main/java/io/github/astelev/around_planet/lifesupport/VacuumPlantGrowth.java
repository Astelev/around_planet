package io.github.astelev.around_planet.lifesupport;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;
import net.neoforged.neoforge.event.level.BlockGrowFeatureEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

/** Reuse the same oxygenated-room query as breathing and machines, without scanning terrain. */
@EventBusSubscriber(modid="around_planet")
public final class VacuumPlantGrowth {
    public static boolean blocked(ServerLevel level,BlockPos pos){return VacuumEnvironment.vacuum(level,pos,true);}
    public static boolean plant(BlockState state){var b=state.getBlock();return !(b instanceof LeavesBlock)&&(b instanceof BonemealableBlock||b instanceof BushBlock||b instanceof GrowingPlantBlock||b instanceof CactusBlock||b instanceof SugarCaneBlock||b instanceof ChorusFlowerBlock||b instanceof VineBlock);}
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void bonemeal(BonemealEvent event){if(event.getLevel() instanceof ServerLevel level&&blocked(level,event.getPos()))event.setSuccessful(false);}
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void crop(CropGrowEvent.Pre event){if(event.getLevel() instanceof ServerLevel level&&blocked(level,event.getPos()))event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);}
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void tree(BlockGrowFeatureEvent event){if(event.getLevel() instanceof ServerLevel level&&blocked(level,event.getPos()))event.setCanceled(true);}
    private VacuumPlantGrowth(){}
}
