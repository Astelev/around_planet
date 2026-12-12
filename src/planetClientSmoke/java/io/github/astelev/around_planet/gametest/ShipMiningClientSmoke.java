package io.github.astelev.around_planet.gametest;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.client.ShipMiningWatchClient;
import io.github.astelev.around_planet.client.PressureTankScreen;
import io.github.astelev.around_planet.fuel.CryogenicFluids;
import io.github.astelev.around_planet.gas.*;
import io.github.astelev.around_planet.space.MoonSurface;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;

@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class ShipMiningClientSmoke {
    private static volatile ServerSubLevel ship;private static volatile Throwable failure;private static volatile boolean ready;
    private static int ticks,phase,start;private static long reports,confirmed;private static BlockPos mine,base;
    private static final BlockPos TARGET=new BlockPos(40,290,40);
    @net.neoforged.bus.api.SubscribeEvent public static void pin(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){
        var s=ship;if(s==null||s.isRemoved())return;
        try{var pipe=SubLevelContainer.getContainer(s.getLevel()).physicsSystem().getPipeline();pipe.teleport(s,new org.joml.Vector3d(0,290,0),new org.joml.Quaterniond());pipe.resetVelocity(s);s.updateBoundingBox();s.updateLastPose();}catch(Throwable t){failure=t;}
    }
    @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(mc.screen!=null&&(mc.screen.getClass().getName().contains("pondus")||mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen))for(var w:mc.screen.children())if(w instanceof net.minecraft.client.gui.components.Button b&&(b.getMessage().getString().equals("Skip")||b.getMessage().getString().contains("I know"))){b.onPress();return;}
        if(failure!=null)throw new AssertionError("Ship mining fixture",failure);if(++ticks>2400)throw new AssertionError("Ship mining timeout phase="+phase);
        if(mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
        if(phase==0){phase=1;start=ticks;mc.options.renderDistance().set(3);server(mc,()->setup(mc));return;}
        if(!ready||!mc.level.dimension().equals(MoonSurface.dimension()))return;
        if(phase==1&&ticks-start>140){reports=ShipMiningWatchClient.reports;confirmed=ShipMiningWatchClient.confirmedMismatches;
            var at=base.above(2);mc.gameMode.useItemOn(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at),Direction.UP,at,false));phase=8;start=ticks;return;}
        if(phase==8&&ticks-start>50){
            if(!(mc.screen instanceof PressureTankScreen)||ShipMiningWatchClient.reports<=reports||!ShipMiningWatchClient.lastState.equals("MATCH"))throw new AssertionError("Physical tank USE diagnostics/menu failed");
            mc.player.closeContainer();reports=ShipMiningWatchClient.reports;
            if(!mc.gameMode.startDestroyBlock(mine,Direction.UP))throw new AssertionError("Native mining failed to start");phase=2;start=ticks;return;}

        if(phase==2&&ticks-start>80){
            if(ShipMiningWatchClient.reports<=reports||!ShipMiningWatchClient.lastState.equals("MATCH")||ShipMiningWatchClient.confirmedMismatches!=confirmed)throw new AssertionError("Automatic healthy mining comparison failed: "+ShipMiningWatchClient.lastState);
            server(mc,()->{if(!ship.getLevel().getBlockState(mine).isAir())throw new AssertionError("Server did not mine target");});
            var chunk=mc.level.getChunkAt(mine);chunk.getSection(chunk.getSectionIndex(mine.getY())).getStates().set(mine.getX()&15,mine.getY()&15,mine.getZ()&15,Blocks.DIAMOND_BLOCK.defaultBlockState());
            ShipMiningWatchClient.begin(mine);phase=3;start=ticks;return;
        }
        if(phase==3&&ticks-start>120){
            if(ShipMiningWatchClient.confirmedMismatches<=confirmed)throw new AssertionError("Automatic repeated ghost comparison missed mismatch");
            var chunk=mc.level.getChunkAt(mine);var section=chunk.getSection(chunk.getSectionIndex(mine.getY()));
            if(section.getBlockState(mine.getX()&15,mine.getY()&15,mine.getZ()&15)!=Blocks.DIAMOND_BLOCK.defaultBlockState())throw new AssertionError("Diagnostic modified ghost block");
            section.getStates().set(mine.getX()&15,mine.getY()&15,mine.getZ()&15,Blocks.AIR.defaultBlockState());
            phase=4;start=ticks;server(mc,()->{
                try{Class.forName("dev.simulated_team.simulated.util.SimAssemblyHelper").getMethod("disassembleSubLevel",net.minecraft.world.level.Level.class,dev.ryanhcode.sable.sublevel.SubLevel.class,BlockPos.class,BlockPos.class,net.minecraft.world.level.block.Rotation.class,boolean.class)
                    .invoke(null,ship.getLevel(),ship,base,TARGET,net.minecraft.world.level.block.Rotation.NONE,false);
                    var p=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();p.teleportTo(ship.getLevel(),TARGET.getX()+.5,TARGET.getY()+4-p.getEyeHeight(),TARGET.getZ()+.5,Set.of(),0,90);
                }catch(ReflectiveOperationException e){throw new AssertionError(e);}
            });return;
        }
        if(phase==4&&ticks-start>100){
            if(!ship.isRemoved()||SubLevelContainer.getContainer(mc.level).getSubLevel(ship.getUniqueId())!=null)throw new AssertionError("Disassembly left server/client ghost ship");
            var part=mc.level.getBlockEntity(TARGET.above(2));if(!(part instanceof PressureTankBlockEntity tank)||tank.getControllerBE()==null||tank.getControllerBE().tank.getFluidAmount()!=32000)throw new AssertionError("World client lost tank contents");
            var at=TARGET.above(2);mc.gameMode.useItemOn(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at),Direction.UP,at,false));phase=5;start=ticks;return;
        }
        if(phase==5&&ticks-start>40){
            if(!(mc.screen instanceof PressureTankScreen)||((PressureTankMenu)mc.player.containerMenu).integer(3)!=32000)throw new AssertionError("World tank inventory did not open after disassembly");
            mc.player.closeContainer();mc.gameMode.startDestroyBlock(TARGET,Direction.UP);phase=6;start=ticks;return;
        }
        if(phase==6&&ticks-start>50){phase=7;server(mc,()->{
            var l=mc.getSingleplayerServer().getLevel(MoonSurface.dimension());if(!l.getBlockState(TARGET).isAir())throw new AssertionError("World mining rejected after disassembly");
            AroundPlanet.LOGGER.info("SHIP_MINING_CLIENT_PASS nativeMiningAutomatic=true nativeUseAutomatic=true persistentGhostDetected=true diagnosticReadOnly=true pressureTankDisassembly=true sourceRemovedOnBothSides=true worldInventoryOpens=true worldMining=true");
        });start=ticks;return;}
        if(phase==7&&ticks-start>20)mc.stop();
    }
    private static void setup(Minecraft mc){
        var l=mc.getSingleplayerServer().getLevel(MoonSurface.dimension());var container=SubLevelContainer.getContainer(l);
        for(var old:List.copyOf(container.getAllSubLevels()))container.removeSubLevel(old,dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);
        for(int x=38;x<45;x++)for(int z=38;z<45;z++)for(int y=288;y<297;y++)l.removeBlock(new BlockPos(x,y,z),false);
        var p=new BlockPos(0,300,0);var positions=new ArrayList<BlockPos>();
        for(int x=0;x<2;x++)for(int z=0;z<2;z++)for(int y=0;y<3;y++){
            var at=p.offset(x,y,z);l.setBlockAndUpdate(at,y==0?Blocks.STONE.defaultBlockState():PressureTankRegistry.BLOCK.get().defaultBlockState());positions.add(at);
        }
        for(int i=0;i<4;i++)for(var at:positions)if(l.getBlockEntity(at) instanceof PressureTankBlockEntity tank)tank.tick();
        var tank=((PressureTankBlockEntity)l.getBlockEntity(p.above())).getControllerBE();tank.tank.fill(new net.neoforged.neoforge.fluids.FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),32000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);tank.fraction=.5;
        ship=SubLevelAssemblyHelper.assembleBlocks(l,p,positions,new BoundingBox3i(0,300,0,1,302,1));container.addForceLoadTicket(ship,dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,net.minecraft.util.Unit.INSTANCE);
        var pipe=container.physicsSystem().getPipeline();pipe.teleport(ship,new org.joml.Vector3d(0,290,0),new org.joml.Quaterniond());pipe.resetVelocity(ship);ship.updateBoundingBox();ship.updateLastPose();
        var bounds=ship.getPlot().getBoundingBox();base=new BlockPos(bounds.minX(),bounds.minY(),bounds.minZ());mine=base.offset(1,0,1);
        var world=ship.logicalPose().transformPosition(new org.joml.Vector3d(mine.getX()+.5,mine.getY()+.5,mine.getZ()+.5));
        var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();player.setGameMode(GameType.CREATIVE);player.setNoGravity(true);player.getAbilities().flying=true;player.onUpdateAbilities();player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        player.teleportTo(l,world.x,world.y+3-player.getEyeHeight(),world.z,Set.of(),0,90);ready=true;
    }
    private static void server(Minecraft mc,Runnable task){mc.getSingleplayerServer().execute(()->{try{task.run();}catch(Throwable t){failure=t;}});}
}
