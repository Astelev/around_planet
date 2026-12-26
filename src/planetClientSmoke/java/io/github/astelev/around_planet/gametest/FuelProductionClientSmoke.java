package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.*;
import io.github.astelev.around_planet.fuel.*;
import io.github.astelev.around_planet.client.LiquefierScreen;
import io.github.astelev.around_planet.compat.jei.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;

@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class FuelProductionClientSmoke {
 private static int ticks,phase,start;private static volatile Throwable failure;private static volatile boolean ready;
 private static final BlockPos POS=new BlockPos(30,201,30);
 @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event){
   var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
   if(mc.screen!=null&&(mc.screen.getClass().getName().contains("pondus")||mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen))for(var w:mc.screen.children())if(w instanceof net.minecraft.client.gui.components.Button b&&(b.getMessage().getString().equals("Skip")||b.getMessage().getString().contains("I know"))){b.onPress();return;}
   if(failure!=null)throw new AssertionError("Fuel production fixture",failure);if(++ticks>2200)throw new AssertionError("Fuel production timeout phase="+phase);
   if(mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
   if(phase==0){phase=1;start=ticks;mc.options.renderDistance().set(4);mc.options.hideGui=false;server(mc,()->{
     var l=mc.getSingleplayerServer().overworld();var p=l.getServer().getPlayerList().getPlayers().getFirst();p.setGameMode(GameType.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();
     for(int x=27;x<=34;x++)for(int z=27;z<=34;z++)l.setBlockAndUpdate(new BlockPos(x,200,z),Blocks.IRON_BLOCK.defaultBlockState());
     l.removeBlock(POS,false);l.setBlockAndUpdate(POS,LiquefactionRegistry.BLOCK.get().defaultBlockState());l.setBlockAndUpdate(POS.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());var be=(LiquefierBlockEntity)l.getBlockEntity(POS);
     be.energy.receiveEnergy(200000,false);be.input.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),8000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);be.output.fill(new FluidStack(CryogenicFluids.HYDROGEN.get(),1000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
     p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,new ItemStack(CryogenicFluids.HYDROGEN_GAS_BUCKET.get()));p.teleportTo(l,30.5,203,34.5,java.util.Set.of(),180,25);l.setDayTime(6000);ready=true;
   });return;}
   if(!ready)return;
   if(phase==1&&ticks-start>100){shot(mc,"fuel90-machine.png");phase=2;start=ticks;server(mc,()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();p.openMenu((LiquefierBlockEntity)p.serverLevel().getBlockEntity(POS),POS);});}
   if(phase==2&&mc.screen instanceof LiquefierScreen&&ticks-start>60){
     var menu=(LiquefierMenu)mc.player.containerMenu;if(menu.value(4)!=200000||menu.data.get(1)!=8000||menu.data.get(3)!=1000)throw new AssertionError("Menu counters: FE="+menu.value(4)+" input="+menu.data.get(1)+" output="+menu.data.get(3));shot(mc,"fuel90-menu.png");
     if(ManufacturingJei.runtime==null)return;var manager=ManufacturingJei.runtime.getRecipeManager();if(manager.createRecipeLookup(LiquefactionJei.TYPE).get().count()!=2)throw new AssertionError("JEI liquefaction recipes missing");
     ManufacturingJei.runtime.getRecipesGui().showTypes(java.util.List.of(LiquefactionJei.TYPE));phase=3;start=ticks;
   }
   if(phase==3&&ticks-start>60){shot(mc,"fuel90-jei.png");AroundPlanet.LOGGER.info("FUEL_PRODUCTION_CLIENT_PASS gas bucket, block model, fluid menu, 200000 FE sync and two JEI recipes");phase=4;start=ticks;mc.player.closeContainer();}
   if(phase==4&&ticks-start>20)mc.stop();
 }
 private static void server(Minecraft mc,Runnable r){mc.getSingleplayerServer().execute(()->{try{r.run();}catch(Throwable t){failure=t;}});}
 private static void shot(Minecraft mc,String name){net.minecraft.client.Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),m->{});}
}
