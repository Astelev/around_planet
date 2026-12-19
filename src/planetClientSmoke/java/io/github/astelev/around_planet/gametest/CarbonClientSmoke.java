package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.carbon.*;
import io.github.astelev.around_planet.fuel.CryogenicFluids;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.*;
import java.util.*;

@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class CarbonClientSmoke {
    private static volatile Throwable failure;private static volatile boolean ready;private static int ticks,phase,start;private static final BlockPos ROOT=new BlockPos(100,280,100),SOURCE=ROOT.offset(2,1,2);
    @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(mc.screen!=null&&(mc.screen.getClass().getName().contains("pondus")||mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen))for(var w:mc.screen.children())if(w instanceof Button b&&(b.getMessage().getString().equals("Skip")||b.getMessage().getString().contains("I know"))){b.onPress();return;}
        if(failure!=null)throw new AssertionError("Carbon client fixture",failure);if(++ticks>2400)throw new AssertionError("Carbon timeout phase="+phase);if(mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
        if(phase==0){phase=1;start=ticks;mc.options.renderDistance().set(4);mc.options.hideGui=false;server(mc,()->setup(mc));return;}if(!ready)return;
        if(mc.level.dimension().equals(io.github.astelev.around_planet.space.MoonSurface.dimension()))mc.hitResult=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(SOURCE),Direction.NORTH,SOURCE,false);
        if(phase==1&&ticks-start>200){var be=mc.level.getBlockEntity(SOURCE);if(!(be instanceof CarbonCycle gas))return;var c=gas.around_planet$carbon();if(c.volume<=0||c.units<=0||c.consumed!=60)return;
            var lines=new ArrayList<net.minecraft.network.chat.Component>();((com.maxenonyme.createsubmarine.submarine.block.entity.OxygeneDiffuserBlockEntity)be).addToGoggleTooltip(lines,true);var text=lines.stream().map(net.minecraft.network.chat.Component::getString).toList().toString();
            if(c.consumed<=0||!text.contains("O₂ → CO₂ consumption: "+c.consumed+" mB/s")||c.carbon.getFluidAmount()==0||!text.contains("CO₂")||text.contains("translation{"))throw new AssertionError("Carbon tank/tooltips did not synchronize "+text);
            AroundPlanet.LOGGER.info("CARBON_CLIENT_PASS nativeDiffuser=true consumption={} oxygen={} co2={} units={} litUnits={} volume={} concentration={} tooltip={}",c.consumed,c.oxygen.getFluidAmount(),c.carbon.getFluidAmount(),c.units,c.litUnits,c.volume,c.concentration(),text);shot(mc,"carbon108-stable-rate.png");phase=2;start=ticks;return;}
        if(phase==2){var c=((CarbonCycle)mc.level.getBlockEntity(SOURCE)).around_planet$carbon();if(c.consumed!=60)throw new AssertionError("Steady consumption flickered: "+c.consumed+" at sample "+(ticks-start));if(ticks-start>100){AroundPlanet.LOGGER.info("CARBON_CLIENT_STABLE_PASS consumption=60 samples={}",ticks-start);server(mc,()->{var level=mc.getSingleplayerServer().getLevel(io.github.astelev.around_planet.space.MoonSurface.dimension());level.removeBlock(SOURCE.west(),false);});phase=3;start=ticks;}return;}
        if(phase==3&&ticks-start>50){var c=((CarbonCycle)mc.level.getBlockEntity(SOURCE)).around_planet$carbon();if(c.consumed!=0)throw new AssertionError("Idle client retained consumption "+c.consumed);AroundPlanet.LOGGER.info("CARBON_CLIENT_IDLE_PASS consumption=0");mc.stop();phase=4;}
    }
    private static void setup(Minecraft mc){var l=mc.getSingleplayerServer().getLevel(io.github.astelev.around_planet.space.MoonSurface.dimension());
        for(int x=-16;x<=24;x+=16)for(int z=-16;z<=24;z+=16){var chunk=new net.minecraft.world.level.ChunkPos(ROOT.offset(x,0,z));l.setChunkForced(chunk.x,chunk.z,true);l.getChunk(chunk.x,chunk.z);}
        for(int x=0;x<=4;x++)for(int y=0;y<=4;y++)for(int z=0;z<=4;z++){var p=ROOT.offset(x,y,z);l.setBlockAndUpdate(p,(y==0?Blocks.IRON_BLOCK:x==0||x==4||y==4||z==0||z==4?Blocks.GLASS:Blocks.AIR).defaultBlockState());}
        l.setBlockAndUpdate(SOURCE,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create_submarine:oxygene_diffuser")).defaultBlockState());l.setBlockAndUpdate(SOURCE.west(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        var cycle=((CarbonCycle)l.getBlockEntity(SOURCE)).around_planet$carbon();cycle.oxygen.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.core.registries.BuiltInRegistries.FLUID.get(net.minecraft.resources.ResourceLocation.parse("create_submarine:oxygen")),1000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);cycle.carbon.fill(new net.neoforged.neoforge.fluids.FluidStack(CryogenicFluids.CARBON_DIOXIDE.get(),3000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        var plant=SOURCE.east().above();l.setBlockAndUpdate(plant.below(),Blocks.FARMLAND.defaultBlockState());l.setBlockAndUpdate(plant,Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE,7));l.setBlockAndUpdate(plant.above(2),Blocks.GLOWSTONE.defaultBlockState());
        var furnace=SOURCE.south();l.setBlockAndUpdate(furnace,Blocks.FURNACE.defaultBlockState());var oven=(net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity)l.getBlockEntity(furnace);oven.setItem(0,new ItemStack(net.minecraft.world.item.Items.RAW_IRON,64));oven.setItem(1,new ItemStack(net.minecraft.world.item.Items.COAL,64));
        var player=l.getServer().getPlayerList().getPlayers().getFirst();player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.setNoGravity(true);player.getAbilities().flying=true;player.onUpdateAbilities();player.setItemSlot(EquipmentSlot.HEAD,new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("create:goggles"))));player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(CryogenicFluids.CARBON_DIOXIDE_BUCKET.get()));player.teleportTo(l,SOURCE.getX()+.5,SOURCE.getY()+1,SOURCE.getZ()-1.5,Set.of(),0,45);l.setDayTime(6000);ready=true;
    }
    private static void server(Minecraft mc,Runnable task){mc.getSingleplayerServer().execute(()->{try{task.run();}catch(Throwable t){failure=t;}});}
    private static void shot(Minecraft mc,String name){net.minecraft.client.Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),m->{});}
}
