package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.precision.*;
import io.github.astelev.around_planet.manufacturing.*;
import io.github.astelev.around_planet.carbon.*;
import com.simibubi.create.content.redstone.thresholdSwitch.*;
import com.simibubi.create.content.redstone.DirectedDirectionalBlock;
import com.simibubi.create.foundation.gui.widget.ScrollInput;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.*;
import net.minecraft.world.phys.*;
import java.util.*;

@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class ThresholdClientSmoke {
    private static volatile Throwable failure;private static volatile boolean ready,verified;private static int ticks,phase,start;private static final BlockPos POS=new BlockPos(100,280,100);
    @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(mc.screen!=null&&(mc.screen.getClass().getName().contains("pondus")||mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen))for(var w:mc.screen.children())if(w instanceof Button b&&(b.getMessage().getString().equals("Skip")||b.getMessage().getString().contains("I know"))){b.onPress();return;}
        if(failure!=null)throw new AssertionError("Threshold client fixture",failure);if(++ticks>1800)throw new AssertionError("Threshold timeout phase="+phase);if(mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
        if(phase==0){phase=1;start=ticks;mc.options.renderDistance().set(4);server(mc,()->setup(mc));return;}if(!ready)return;
        if(phase==1&&ticks-start>80){var raw=mc.level.getBlockEntity(POS);if(!(raw instanceof ThresholdSwitchBlockEntity be)||!((ThresholdPrecision)be).around_planet$precise())return;
            if(be.getTypeOfCurrentTarget()!=ThresholdSwitchBlockEntity.ThresholdType.FLUID)throw new AssertionError("Client did not discover fluid tank");
            // Open the unmodified native UI, with synchronized upgrade data.
            mc.setScreen(new ThresholdSwitchScreen(be));phase=2;start=ticks;return;}
        if(phase==2&&ticks-start>10){try{var screen=(ThresholdSwitchScreen)mc.screen;var off=input(screen,"offBelow");var on=input(screen,"onAbove");
            if(off.getState()!=249||on.getState()!=749)throw new AssertionError("Native UI rounded exact thresholds "+off.getState()+"/"+on.getState());
            off.mouseScrolled(off.getX()+2,off.getY()+2,0,1);on.mouseScrolled(on.getX()+2,on.getY()+2,0,1);
            if(off.getState()!=250||on.getState()!=750)throw new AssertionError("Native scroll was not 1 mB: "+off.getState()+"/"+on.getState());
            phase=3;start=ticks;
        }catch(ReflectiveOperationException ex){throw new AssertionError(ex);}return;}
        if(phase==3&&ticks-start>30){net.minecraft.client.Screenshot.grab(mc.gameDirectory,"threshold104-millibuckets.png",mc.getMainRenderTarget(),m->{});mc.setScreen(null);phase=4;start=ticks;return;}
        if(phase==4&&ticks-start>30){phase=5;server(mc,()->{var be=(ThresholdSwitchBlockEntity)mc.getSingleplayerServer().overworld().getBlockEntity(POS);if(be.offWhenBelow!=250||be.onWhenAbove!=750)throw new AssertionError("Native configuration packet lost precision "+be.offWhenBelow+"/"+be.onWhenAbove);verified=true;io.github.astelev.around_planet.AroundPlanet.LOGGER.info("THRESHOLD_CLIENT_PASS synchronizedUpgrade=true nativeUi=true scrollStep=1 thresholds=250/750 packet=true");});return;}
        if(phase==5&&verified){mc.stop();phase=6;}
    }
    private static ScrollInput input(Object screen,String name)throws ReflectiveOperationException{var f=ThresholdSwitchScreen.class.getDeclaredField(name);f.setAccessible(true);return (ScrollInput)f.get(screen);}
    private static void setup(Minecraft mc){var l=mc.getSingleplayerServer().overworld();l.getChunk(POS);l.setBlockAndUpdate(POS.below(),Blocks.IRON_BLOCK.defaultBlockState());l.setBlockAndUpdate(POS.south(),BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create_submarine:oxygene_diffuser")).defaultBlockState());
        var c=((CarbonCycle)l.getBlockEntity(POS.south())).around_planet$carbon();var oxygen=BuiltInRegistries.FLUID.get(ResourceLocation.parse("create_submarine:oxygen"));c.oxygen.fill(new net.neoforged.neoforge.fluids.FluidStack(oxygen,500),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        l.setBlockAndUpdate(POS,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:stockpile_switch")).defaultBlockState().setValue(DirectedDirectionalBlock.TARGET,AttachFace.WALL).setValue(DirectedDirectionalBlock.FACING,Direction.SOUTH));var be=(ThresholdSwitchBlockEntity)l.getBlockEntity(POS);be.initialize();be.getBehaviour(FilteringBehaviour.TYPE).setFilter(new ItemStack(oxygen.getBucket()));((ThresholdPrecision)be).around_planet$precise(true);be.offWhenBelow=249;be.onWhenAbove=749;be.updateCurrentLevel();be.sendData();
        var p=l.getServer().getPlayerList().getPlayers().getFirst();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.teleportTo(l,POS.getX()+.5,POS.getY(),POS.getZ()-2,Set.of(),0,20);ready=true;
    }
    private static void server(Minecraft mc,Runnable task){mc.getSingleplayerServer().execute(()->{try{task.run();}catch(Throwable t){failure=t;}});}
}
