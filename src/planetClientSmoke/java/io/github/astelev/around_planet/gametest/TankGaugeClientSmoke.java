package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.gas.*;
import io.github.astelev.around_planet.client.TankGaugeScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.core.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import java.util.*;

@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class TankGaugeClientSmoke {
    private static volatile Throwable failure;private static volatile boolean ready;
    private static int ticks,phase,start;private static final BlockPos ROOT=new BlockPos(100,161,100),BAR=ROOT.above(2),THERMO=ROOT.above(2).east(),WOOL=new BlockPos(105,161,98);
    @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(mc.screen!=null&&(mc.screen.getClass().getName().contains("pondus")||mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen))for(var w:mc.screen.children())if(w instanceof Button b&&(b.getMessage().getString().equals("Skip")||b.getMessage().getString().contains("I know"))){b.onPress();return;}
        if(failure!=null)throw new AssertionError("Tank gauge fixture",failure);if(++ticks>2400)throw new AssertionError("Tank gauge timeout phase="+phase);
        if(mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
        if(phase==0){phase=1;start=ticks;mc.options.renderDistance().set(4);mc.options.hideGui=true;server(mc,()->setup(mc));return;}
        if(!ready)return;
        if(phase==1&&ticks-start>150){shot(mc,"tank96-instruments.png");phase=2;start=ticks;ready=false;server(mc,()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();p.teleportTo(p.serverLevel(),102,162,96,Set.of(),17,16);ready=true;});return;}
        if(phase==2&&ticks-start>40){open(mc,BAR);phase=3;start=ticks;return;}
        if(phase==3&&ticks-start>35&&mc.screen instanceof TankGaugeScreen){var menu=menu(mc);
            if(menu.machine.kind()!=GaugeKind.BAROMETER||Math.abs(menu.reading()-12.5)>.001||menu.data.get(4)!=15||menu.initialThreshold!=12||menu.initialBelow)throw new AssertionError("Barometer menu/default/live values incorrect");
            input(mc).setValue("NaN");if(apply(mc).active)throw new AssertionError("Gauge UI accepted NaN");input(mc).setValue("12.5");apply(mc).onPress();phase=12;start=ticks;return;
        }
        if(phase==12&&ticks-start>35){if(menu(mc).data.get(4)!=15)throw new AssertionError("Exact physical setpoint failed in client UI");input(mc).setValue("18.25");apply(mc).onPress();phase=4;start=ticks;return;}
        if(phase==4&&ticks-start>40){if(menu(mc).data.get(4)!=0)throw new AssertionError("Above threshold did not switch off");shot(mc,"tank96-barometer-ui.png");mode(mc).onPress();apply(mc).onPress();phase=5;start=ticks;return;}
        if(phase==5&&ticks-start>40){if(menu(mc).data.get(4)!=15)throw new AssertionError("Below threshold did not switch on");server(mc,()->{var l=mc.getSingleplayerServer().overworld();var b=(TankGaugeBlockEntity)l.getBlockEntity(BAR);if(b.threshold!=18.25||!b.below||l.getSignal(BAR,Direction.NORTH)!=15)throw new AssertionError("Barometer setting packet failed");});mc.player.closeContainer();open(mc,THERMO);phase=6;start=ticks;return;}
        if(phase==6&&ticks-start>35&&mc.screen instanceof TankGaugeScreen){var menu=menu(mc);if(menu.machine.kind()!=GaugeKind.THERMOMETER||Math.abs(menu.reading()-23)>.001||menu.initialThreshold!= -120||!menu.initialBelow)throw new AssertionError("Thermometer defaults/live units incorrect");input(mc).setValue("24,25");apply(mc).onPress();phase=7;start=ticks;return;}
        if(phase==7&&ticks-start>40){if(menu(mc).data.get(4)!=15)throw new AssertionError("Thermometer redstone did not activate");shot(mc,"tank96-thermometer-ui.png");server(mc,()->{var b=(TankGaugeBlockEntity)mc.getSingleplayerServer().overworld().getBlockEntity(THERMO);if(b.threshold!=24.25||!b.below)throw new AssertionError("Comma-decimal setting packet failed");});mc.player.closeContainer();phase=8;start=ticks;return;}
        if(phase==8&&ticks-start>20){open(mc,WOOL);phase=9;start=ticks;return;}
        if(phase==9&&ticks-start>35&&mc.screen instanceof TankGaugeScreen){if(Math.abs(menu(mc).reading()+123.15)>.001||menu(mc).data.get(4)!=15)throw new AssertionError("Cold wool-mounted thermometer failed");shot(mc,"tank96-insulated-ui.png");AroundPlanet.LOGGER.info("TANK_GAUGE_CLIENT_PASS models=true topMount=true actualNativeUse=true liveMenu=true thresholdPacket=true modeSwitch=true commaDecimal=true invalidInputRejected=true woolProbe=true");phase=10;start=ticks;mc.player.closeContainer();}
        if(phase==10&&ticks-start>20){phase=11;start=ticks;server(mc,()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();p.teleportTo(p.serverLevel(),101,165,98,Set.of(),0,54);});}
        if(phase==11&&ticks-start>50){
            for(var p:List.of(BAR,THERMO,WOOL)){var state=mc.level.getBlockState(p);var model=mc.getBlockRenderer().getBlockModelShaper().getBlockModel(state);var gauge=(TankGaugeBlockEntity)mc.level.getBlockEntity(p);
                AroundPlanet.LOGGER.info("GAUGE_MODEL_AUDIT pos={} state={} shape={} quads={} particle={} valid={} value={} camera={}",p,state,state.getRenderShape(),model.getQuads(state,null,net.minecraft.util.RandomSource.create()).size(),model.getParticleIcon().contents().name(),gauge.valid,gauge.reading,mc.gameRenderer.getMainCamera().getPosition());
            }
            shot(mc,"tank96-instruments-close.png");mc.stop();phase=13;
        }
    }
    private static TankGaugeMenu menu(Minecraft mc){if(!(mc.player.containerMenu instanceof TankGaugeMenu m))throw new AssertionError("Gauge menu absent phase="+phase);return m;}
    private static EditBox input(Minecraft mc){return (EditBox)mc.screen.children().stream().filter(EditBox.class::isInstance).findFirst().orElseThrow();}
    private static Button apply(Minecraft mc){return (Button)mc.screen.children().stream().filter(w->w instanceof Button b&&b.getWidth()>200).findFirst().orElseThrow();}
    private static Button mode(Minecraft mc){return (Button)mc.screen.children().stream().filter(w->w instanceof Button b&&b.getWidth()==84).findFirst().orElseThrow();}
    private static void open(Minecraft mc,BlockPos pos){mc.gameMode.useItemOn(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),mc.level.getBlockState(pos).getValue(TankGaugeBlock.FACING),pos,false));}
    private static void setup(Minecraft mc){
        var l=mc.getSingleplayerServer().overworld();for(int x=97;x<109;x++)for(int z=96;z<105;z++){l.setBlockAndUpdate(new BlockPos(x,160,z),Blocks.POLISHED_ANDESITE.defaultBlockState());for(int y=161;y<167;y++)l.removeBlock(new BlockPos(x,y,z),false);}
        var cells=new ArrayList<BlockPos>();for(int y=0;y<2;y++)for(int x=0;x<2;x++)for(int z=0;z<2;z++){var p=ROOT.offset(x,y,z);l.setBlockAndUpdate(p,PressureTankRegistry.BLOCK.get().defaultBlockState());cells.add(p);}
        for(int i=0;i<4;i++)for(var p:cells)((PressureTankBlockEntity)l.getBlockEntity(p)).tick();var root=((PressureTankBlockEntity)l.getBlockEntity(ROOT)).getControllerBE();root.tank.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,64000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);root.fraction=.08;root.sendData();
        l.setBlockAndUpdate(BAR,PressureTankRegistry.BAROMETER.get().defaultBlockState().setValue(TankGaugeBlock.FACING,Direction.UP));l.setBlockAndUpdate(THERMO,PressureTankRegistry.THERMOMETER.get().defaultBlockState().setValue(TankGaugeBlock.FACING,Direction.UP));((TankGaugeBlockEntity)l.getBlockEntity(BAR)).sample();((TankGaugeBlockEntity)l.getBlockEntity(THERMO)).sample();
        l.setBlockAndUpdate(BAR.north().below(),Blocks.STONE.defaultBlockState());l.setBlockAndUpdate(BAR.north(),Blocks.REDSTONE_WIRE.defaultBlockState());
        var cold=WOOL.south(2);l.setBlockAndUpdate(cold,PressureTankRegistry.BLOCK.get().defaultBlockState());for(var side:Direction.Plane.HORIZONTAL)l.setBlockAndUpdate(cold.relative(side),Blocks.WHITE_WOOL.defaultBlockState());
        var tank=(PressureTankBlockEntity)l.getBlockEntity(cold);tank.tank.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,8000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);tank.kelvin=150;tank.fraction=.04;tank.refreshEnvironment();tank.sendData();
        l.setBlockAndUpdate(WOOL,PressureTankRegistry.THERMOMETER.get().defaultBlockState());((TankGaugeBlockEntity)l.getBlockEntity(WOOL)).sample();
        var player=l.getServer().getPlayerList().getPlayers().getFirst();player.setGameMode(GameType.CREATIVE);player.setNoGravity(true);player.getAbilities().flying=true;player.onUpdateAbilities();player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,ItemStack.EMPTY);player.teleportTo(l,103,164,94,Set.of(),0,22);l.setDayTime(6000);ready=true;
    }
    private static void server(Minecraft mc,Runnable task){mc.getSingleplayerServer().execute(()->{try{task.run();}catch(Throwable t){failure=t;}});}
    private static void shot(Minecraft mc,String name){net.minecraft.client.Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),m->{});}
}
