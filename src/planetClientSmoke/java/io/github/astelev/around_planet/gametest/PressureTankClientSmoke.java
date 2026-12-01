package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.*;
import io.github.astelev.around_planet.gas.*;
import io.github.astelev.around_planet.fuel.CryogenicFluids;
import io.github.astelev.around_planet.client.PressureTankScreen;
import io.github.astelev.around_planet.compat.jei.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import java.util.*;

@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class PressureTankClientSmoke {
 private static int ticks,phase,start;private static volatile Throwable failure;private static volatile boolean ready;private static volatile double before;private static final BlockPos ROOT=new BlockPos(100,161,100),SMALL=new BlockPos(106,161,100);
 @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event){
   var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
   if(mc.screen!=null&&(mc.screen.getClass().getName().contains("pondus")||mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen))for(var w:mc.screen.children())if(w instanceof net.minecraft.client.gui.components.Button b&&(b.getMessage().getString().equals("Skip")||b.getMessage().getString().contains("I know"))){b.onPress();return;}
   if(failure!=null)throw new AssertionError("Pressure tank client fixture",failure);if(++ticks>3000)throw new AssertionError("Pressure tank timeout phase="+phase);
   if(mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
   if(phase==0){phase=1;start=ticks;mc.options.renderDistance().set(4);mc.options.hideGui=true;server(mc,()->setup(mc));return;}
   if(!ready)return;
   if(phase==1&&ticks-start>160){shot(mc,"pressure92-vessel.png");phase=2;start=ticks;server(mc,()->{
     var l=mc.getSingleplayerServer().overworld();var c=((PressureTankBlockEntity)l.getBlockEntity(ROOT)).getControllerBE();if(c.driveSpeed==0||c.fraction>=before-.01)throw new AssertionError("Real motor did not drive piston: RPM="+c.driveSpeed+" fraction="+c.fraction+" start="+before);var p=l.getServer().getPlayerList().getPlayers().getFirst();p.openMenu((PressureTankBlockEntity)l.getBlockEntity(ROOT.offset(2,1,2)),ROOT.offset(2,1,2));
   });}
   if(phase==2&&mc.screen instanceof PressureTankScreen&&ticks-start>60){var menu=(PressureTankMenu)mc.player.containerMenu;
     if(menu.integer(3)!=72000||menu.integer(5)!=144000||menu.data.get(1)!=3||menu.data.get(2)!=2||Math.abs(menu.number(7)-296.15)>.001||menu.data.get(21)==0)throw new AssertionError("Pressure menu values/large packet fields incorrect");shot(mc,"pressure92-menu-isothermal.png");
     phase=3;start=ticks;server(mc,()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();p.openMenu((PressureTankBlockEntity)p.serverLevel().getBlockEntity(SMALL),SMALL);});
   }
   if(phase==3&&mc.screen instanceof PressureTankScreen&&ticks-start>60){var menu=(PressureTankMenu)mc.player.containerMenu;if(menu.data.get(16)!=1||Math.abs(menu.number(7)-400)>.001)throw new AssertionError("Insulated menu reset thermodynamics");shot(mc,"pressure92-menu-adiabatic.png");
     var runtime=ManufacturingJei.runtime;if(runtime==null)return;if(runtime.getRecipeManager().createRecipeLookup(GasProcessingJei.TYPE).get().count()!=5)throw new AssertionError("JEI gas recipes missing");runtime.getRecipesGui().showTypes(List.of(GasProcessingJei.TYPE));phase=4;start=ticks;
   }
   if(phase==4&&ticks-start>60){shot(mc,"pressure92-jei.png");AroundPlanet.LOGGER.info("PRESSURE_TANK_CLIENT_PASS real Create motor, moving piston, multiblock rendering, controller-at-distance menu, large counters, iso/adiabat and five JEI recipes");phase=5;start=ticks;mc.player.closeContainer();}
   if(phase==5&&ticks-start>20)mc.stop();
 }
 private static void setup(Minecraft mc){
   var l=mc.getSingleplayerServer().overworld();PlanetConfig.GAS_RECIPES.set(true);PlanetConfig.LIQUEFIER_ENABLED.set(false);PlanetConfig.BUILTIN_LIQUEFACTION.set(false);
   for(int x=97;x<=110;x++)for(int z=97;z<=110;z++){l.setBlockAndUpdate(new BlockPos(x,160,z),Blocks.POLISHED_ANDESITE.defaultBlockState());for(int y=161;y<=166;y++)l.removeBlock(new BlockPos(x,y,z),false);}
   var cells=new ArrayList<BlockPos>();for(int y=0;y<2;y++)for(int x=0;x<3;x++)for(int z=0;z<3;z++){var p=ROOT.offset(x,y,z);l.setBlockAndUpdate(p,PressureTankRegistry.BLOCK.get().defaultBlockState());cells.add(p);}
   for(int i=0;i<4;i++)for(var p:cells)((PressureTankBlockEntity)l.getBlockEntity(p)).tick();var root=((PressureTankBlockEntity)l.getBlockEntity(ROOT)).getControllerBE();root.tank.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),72000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);root.fraction=.65;before=.65;root.sendData();
   var shaft=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:shaft"));l.setBlockAndUpdate(ROOT.offset(1,2,1),shaft.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS,Direction.Axis.Y));
   var motor=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:creative_motor"));l.setBlockAndUpdate(ROOT.offset(1,3,1),motor.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,Direction.DOWN));
   var engine=(com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity)l.getBlockEntity(ROOT.offset(1,3,1));engine.initialize();engine.generatedSpeed.setValue(-64);
   l.setBlockAndUpdate(SMALL,PressureTankRegistry.BLOCK.get().defaultBlockState());for(var d:Direction.Plane.HORIZONTAL)l.setBlockAndUpdate(SMALL.relative(d),Blocks.WHITE_WOOL.defaultBlockState());var insulated=(PressureTankBlockEntity)l.getBlockEntity(SMALL);insulated.tank.fill(new FluidStack(CryogenicFluids.HYDROGEN_GAS.get(),1000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);insulated.fraction=.4;insulated.kelvin=400;insulated.refreshEnvironment();insulated.sendData();
   var player=l.getServer().getPlayerList().getPlayers().getFirst();player.setGameMode(GameType.CREATIVE);player.setNoGravity(true);player.getAbilities().flying=true;player.onUpdateAbilities();player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,ItemStack.EMPTY);player.teleportTo(l,107,164,107,Set.of(),135,22);l.setDayTime(6000);ready=true;
 }
 private static void server(Minecraft mc,Runnable r){mc.getSingleplayerServer().execute(()->{try{r.run();}catch(Throwable t){failure=t;}});}
 private static void shot(Minecraft mc,String name){net.minecraft.client.Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),m->{});}
}
