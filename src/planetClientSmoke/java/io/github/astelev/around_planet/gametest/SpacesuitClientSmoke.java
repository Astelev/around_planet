package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.suit.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import java.util.*;

@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class SpacesuitClientSmoke {
    private static volatile Throwable failure;private static volatile boolean ready;private static int ticks,phase,start;private static final BlockPos ROOT=new BlockPos(100,161,100);
    @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(mc.screen!=null&&(mc.screen.getClass().getName().contains("pondus")||mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen))for(var w:mc.screen.children())if(w instanceof Button b&&(b.getMessage().getString().equals("Skip")||b.getMessage().getString().contains("I know"))){b.onPress();return;}
        if(failure!=null)throw new AssertionError("Spacesuit fixture",failure);if(++ticks>2000)throw new AssertionError("Spacesuit timeout phase="+phase);
        if(mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
        if(phase==0){phase=1;start=ticks;mc.options.renderDistance().set(4);server(mc,()->setup(mc));return;}if(!ready)return;
        if(phase==1&&ticks-start>100){if(!SpacesuitRegistry.sealed(mc.player)||!io.github.astelev.around_planet.client.OrbitalHelmetHud.handlesTelemetry()||io.github.astelev.around_planet.client.OrbitalHelmetHud.frames==0)throw new AssertionError("Native helmet did not render orbital HUD without Aero Engines");mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);phase=2;start=ticks;return;}
        if(phase==2&&ticks-start>40){shot(mc,"spacesuit99-worn.png");net.minecraft.client.KeyMapping.click(io.github.astelev.around_planet.client.SpacesuitClient.SETTINGS.getKey());phase=3;start=ticks;return;}
        if(phase==3&&ticks-start>25){if(!(mc.screen instanceof io.github.astelev.around_planet.client.SpacesuitScreen))throw new AssertionError("Helmet hotkey did not open settings");var fields=mc.screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).toList();fields.get(0).setValue("1.25");fields.get(1).setValue("-18");fields.get(2).setValue("-8");shot(mc,"spacesuit99-settings.png");var apply=(Button)mc.screen.children().stream().filter(w->w instanceof Button b&&b.getMessage().getString().equals(net.minecraft.network.chat.Component.translatable("around_planet.suit.apply").getString())).findFirst().orElseThrow();apply.onPress();phase=4;start=ticks;return;}
        if(phase==4&&ticks-start>35){ready=false;phase=5;start=ticks;server(mc,()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();var helmet=p.getItemBySlot(EquipmentSlot.HEAD);if(HelmetData.scale(helmet)!=1.25||HelmetData.offset(helmet,true)!=-18)throw new AssertionError("Native server settings packet not applied");ready=true;});return;}
        if(phase==5&&ticks-start>30){mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);AroundPlanet.LOGGER.info("SPACESUIT_CLIENT_PASS aeroAbsent={} wornArmor={} nativeBindings={} hudFrames={} settingsPacket=true",!net.neoforged.fml.ModList.get().isLoaded("aeroengineering"),SpacesuitRegistry.sealed(mc.player),HelmetData.targets(mc.player.getItemBySlot(EquipmentSlot.HEAD)).size(),io.github.astelev.around_planet.client.OrbitalHelmetHud.frames);shot(mc,"spacesuit99-hud.png");mc.stop();phase=6;}
    }
    private static void setup(Minecraft mc){var l=mc.getSingleplayerServer().overworld();for(int x=94;x<=108;x++)for(int z=94;z<=108;z++)l.setBlockAndUpdate(new BlockPos(x,160,z),Blocks.SMOOTH_STONE.defaultBlockState());l.setBlockAndUpdate(ROOT,io.github.astelev.around_planet.sensor.OrbitalSensorRegistry.BLOCK.get().defaultBlockState());l.setBlockAndUpdate(ROOT.east(2),io.github.astelev.around_planet.maneuver.ManeuverRegistry.PLANNER.get().defaultBlockState());l.setBlockAndUpdate(ROOT.east(4),io.github.astelev.around_planet.propulsion.PropulsionRegistry.LIQUID.get().defaultBlockState());
        var p=l.getServer().getPlayerList().getPlayers().getFirst();p.setGameMode(GameType.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(l,102,161,96,Set.of(),0,0);
        p.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);p.setShiftKeyDown(true);var helmet=SpacesuitRegistry.HELMET.toStack();p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,helmet);for(var pos:List.of(ROOT,ROOT.east(2),ROOT.east(4))){var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),Direction.NORTH,pos,false);var result=p.gameMode.useItemOn(p,l,helmet,net.minecraft.world.InteractionHand.MAIN_HAND,hit);if(!result.consumesAction())throw new AssertionError("Real helmet item binding failed "+result);}
        p.setShiftKeyDown(false);if(!p.getItemBySlot(EquipmentSlot.HEAD).isEmpty())throw new AssertionError("Sneak binding auto-equipped helmet");if(HelmetData.targets(helmet).size()!=3)throw new AssertionError("Bindings missing after native use");p.setItemSlot(EquipmentSlot.HEAD,helmet.copy());p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,SpacesuitRegistry.CYLINDER.toStack());OxygenCylinderItem.oxygen(p.getMainHandItem(),750);p.setItemSlot(EquipmentSlot.CHEST,SpacesuitRegistry.CHEST.toStack());p.setItemSlot(EquipmentSlot.LEGS,SpacesuitRegistry.LEGS.toStack());p.setItemSlot(EquipmentSlot.FEET,SpacesuitRegistry.BOOTS.toStack());l.setDayTime(6000);ready=true;
    }
    private static void server(Minecraft mc,Runnable task){mc.getSingleplayerServer().execute(()->{try{task.run();}catch(Throwable t){failure=t;}});}
    private static void shot(Minecraft mc,String name){net.minecraft.client.Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),m->{});}
}
