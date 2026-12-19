package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.carbon.*;
import io.github.astelev.around_planet.chlorella.*;
import io.github.astelev.around_planet.fuel.CryogenicFluids;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.*;
import java.util.*;

@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class ChlorellaClientSmoke {
    private static volatile Throwable failure;private static volatile boolean ready;private static int ticks,phase,start;private static final BlockPos ROOT=new BlockPos(160,280,160),SOURCE=ROOT.offset(5,1,3);
    @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(mc.screen!=null&&(mc.screen.getClass().getName().contains("pondus")||mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen))for(var w:mc.screen.children())if(w instanceof Button b&&(b.getMessage().getString().equals("Skip")||b.getMessage().getString().contains("I know"))){b.onPress();return;}
        if(failure!=null)throw new AssertionError("Chlorella client fixture",failure);if(++ticks>1800)throw new AssertionError("Chlorella timeout phase="+phase);if(mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
        if(phase==0){phase=1;start=ticks;mc.options.renderDistance().set(4);mc.options.hideGui=false;server(mc,()->setup(mc));return;}if(!ready)return;
        mc.hitResult=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(SOURCE),Direction.NORTH,SOURCE,false);
        if(phase==1&&ticks-start>180){var be=mc.level.getBlockEntity(SOURCE);if(!(be instanceof CarbonCycle gas))return;var c=gas.around_planet$carbon();if(c.units<18||c.litUnits<18||c.converted<=0)return;
            if(mc.getBlockRenderer().getBlockModel(ChlorellaRegistry.BLOCK.get().defaultBlockState())==mc.getModelManager().getMissingModel()||mc.getItemRenderer().getModel(new ItemStack(ChlorellaRegistry.BUCKET.get()),mc.level,mc.player,0)==mc.getModelManager().getMissingModel())throw new AssertionError("Missing algae or bucket model");
            if(!new ItemStack(ChlorellaRegistry.BUCKET.get()).getHoverName().getString().equals("Bucket of Chlorella"))throw new AssertionError("Bucket translation missing");
            AroundPlanet.LOGGER.info("CHLORELLA_CLIENT_PASS colonies=9 units={} litUnits={} conversion={} bucketModel=true blockModel=true",c.units,c.litUnits,c.converted);net.minecraft.client.Screenshot.grab(mc.gameDirectory,"chlorella105-greenhouse.png",mc.getMainRenderTarget(),m->{});phase=2;start=ticks;return;}
        if(phase==2&&ticks-start>30){mc.stop();phase=3;}
    }
    private static void setup(Minecraft mc){var l=mc.getSingleplayerServer().overworld();
        for(int x=-16;x<=24;x+=16)for(int z=-16;z<=24;z+=16){var chunk=new net.minecraft.world.level.ChunkPos(ROOT.offset(x,0,z));l.setChunkForced(chunk.x,chunk.z,true);l.getChunk(chunk.x,chunk.z);}
        for(int x=0;x<=6;x++)for(int y=0;y<=5;y++)for(int z=0;z<=6;z++)l.setBlockAndUpdate(ROOT.offset(x,y,z),(y==0?Blocks.IRON_BLOCK:x==0||x==6||y==5||z==0||z==6?Blocks.GLASS:Blocks.AIR).defaultBlockState());
        for(int x=1;x<=4;x++)for(int z=1;z<=5;z++)if(x==4||z==1||z==5)l.setBlockAndUpdate(ROOT.offset(x,1,z),Blocks.GLASS.defaultBlockState());
        for(int x=1;x<=3;x++)for(int z=2;z<=4;z++)l.setBlockAndUpdate(ROOT.offset(x,1,z),ChlorellaRegistry.BLOCK.get().defaultBlockState());
        l.setBlockAndUpdate(SOURCE,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create_submarine:oxygene_diffuser")).defaultBlockState());l.setBlockAndUpdate(SOURCE.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        var c=((CarbonCycle)l.getBlockEntity(SOURCE)).around_planet$carbon();c.oxygen.fill(new net.neoforged.neoforge.fluids.FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse("create_submarine:oxygen")),500),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);c.carbon.fill(new net.neoforged.neoforge.fluids.FluidStack(CryogenicFluids.CARBON_DIOXIDE.get(),3000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        var p=l.getServer().getPlayerList().getPlayers().getFirst();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("create:goggles"))));p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(ChlorellaRegistry.BUCKET.get()));p.teleportTo(l,ROOT.getX()+3.5,ROOT.getY()+2,ROOT.getZ()-2.5,Set.of(),0,16);l.setDayTime(6000);ready=true;
    }
    private static void server(Minecraft mc,Runnable task){mc.getSingleplayerServer().execute(()->{try{task.run();}catch(Throwable t){failure=t;}});}
}
