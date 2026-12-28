package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.client.PropulsionSounds;
import io.github.astelev.around_planet.fuel.CryogenicFluids;
import io.github.astelev.around_planet.propulsion.PropulsionBlockEntity;
import io.github.astelev.around_planet.propulsion.PropulsionRegistry;
import io.github.astelev.around_planet.turbopump.TurbopumpBlockEntity;
import io.github.astelev.around_planet.turbopump.TurbopumpRegistry;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@EventBusSubscriber(modid="around_planet",value=Dist.CLIENT)
public final class PropulsionAudioSmoke {
    private static final Map<String,SoundInstance> PLAYED=new ConcurrentHashMap<>();
    private static BlockPos enginePos, pumpPos;
    private static int ticks, phase;
    private static boolean sawIgnition;

    @SubscribeEvent public static void sound(PlaySoundSourceEvent event) {
        if (!Boolean.getBoolean("around_planet.propulsionAudioSmoke")) return;
        var id=event.getSound().getLocation();
        if(id.getNamespace().equals("around_planet")) PLAYED.put(id.getPath(),event.getSound());
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if(!Boolean.getBoolean("around_planet.propulsionAudioSmoke")) return;
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.level==null || mc.getSingleplayerServer()==null)return;
        if(++ticks>600)throw new AssertionError("Audio smoke timed out in phase "+phase+" with "+PLAYED.keySet());
        var server=mc.getSingleplayerServer();
        if(phase==0){
            if(ticks<50)return;
            var player=mc.player.blockPosition();
            enginePos=player.offset(2,0,-2);
            pumpPos=player.offset(-2,0,-2);
            phase=1;
            server.execute(()->{
                var level=server.getPlayerList().getPlayers().getFirst().serverLevel();
                level.setBlockAndUpdate(enginePos.below(),Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(enginePos,PropulsionRegistry.ENGINE.get().defaultBlockState());
                level.setBlockAndUpdate(pumpPos,TurbopumpRegistry.BLOCK.get().defaultBlockState());
            });
        }else if(phase==1 && mc.level.getBlockEntity(enginePos) instanceof PropulsionBlockEntity
                && mc.level.getBlockEntity(pumpPos) instanceof TurbopumpBlockEntity){
            phase=2;
            server.execute(()->{
                var level=server.getPlayerList().getPlayers().getFirst().serverLevel();
                level.setBlockAndUpdate(enginePos.below(),Blocks.REDSTONE_BLOCK.defaultBlockState());

            });
        }else if(phase==2 && mc.level.getBlockEntity(enginePos) instanceof PropulsionBlockEntity engine && engine.firing()){
            float progress=PropulsionSounds.ignition(engine,.5f);
            sawIgnition|=progress>0 && progress<1;
            if(!PLAYED.containsKey("turbopump_loop"))server.execute(()->{
                var level=server.getPlayerList().getPlayers().getFirst().serverLevel();
                var pump=(TurbopumpBlockEntity)level.getBlockEntity(pumpPos);
                pump.output.drain(4000,FluidAction.EXECUTE);
                pump.main.fill(new FluidStack(CryogenicFluids.HYDROGEN.get(),4000),FluidAction.EXECUTE);
                pump.secondary.fill(new FluidStack(CryogenicFluids.OXYGEN.get(),1000),FluidAction.EXECUTE);
            });
            if(progress>=1 && PLAYED.containsKey("rocket_loop") && PLAYED.containsKey("turbopump_loop")){
                if(!sawIgnition)throw new AssertionError("Ignition jumped to the steady flame");
                phase=3;
                server.execute(()->server.getPlayerList().getPlayers().getFirst().serverLevel()
                        .setBlockAndUpdate(enginePos.below(),Blocks.AIR.defaultBlockState()));
            }
        }else if(phase==3 && PLAYED.containsKey("rocket_stop") && PLAYED.containsKey("turbopump_stop")){
            for(var machine:new String[]{"rocket","turbopump"})for(var name:new String[]{"start","loop","stop"}){
                if(!PLAYED.containsKey(machine+"_"+name))throw new AssertionError("Missing "+machine+" "+name+" "+PLAYED.keySet());
            }
            if(mc.getSoundManager().isActive(PLAYED.get("rocket_loop")) ||
                    mc.getSoundManager().isActive(PLAYED.get("turbopump_loop")))return;
            AroundPlanet.LOGGER.info("PROPULSION_AUDIO_PASS six clips played, ignition ramp completed, both loops stopped");
            phase=4;
            mc.stop();
        }
    }
}
