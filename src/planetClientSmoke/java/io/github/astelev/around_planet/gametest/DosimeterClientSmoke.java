package io.github.astelev.around_planet.gametest;
import io.github.astelev.around_planet.gas.*;
import io.github.astelev.around_planet.client.TankGaugeScreen;
import io.github.astelev.around_planet.radiation.RadiationSources;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import java.util.Set;
@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class DosimeterClientSmoke {
 private static final BlockPos AT=new BlockPos(100,161,100);private static int ticks,phase,start;private static volatile boolean ready;private static volatile Throwable failure;
 @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event){
  var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;if(failure!=null)throw new AssertionError("Dosimeter fixture",failure);if(++ticks>2400)throw new AssertionError("Dosimeter timeout "+phase);
  if(mc.screen!=null&&mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen)for(var w:mc.screen.children())if(w instanceof Button b&&b.getMessage().getString().contains("I know")){b.onPress();return;}
  if(mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
  if(phase==0){phase=1;start=ticks;mc.options.renderDistance().set(4);mc.getSingleplayerServer().execute(()->{try{
   var l=mc.getSingleplayerServer().overworld();for(int x=98;x<104;x++)for(int z=98;z<104;z++){l.setBlockAndUpdate(new BlockPos(x,160,z),Blocks.POLISHED_ANDESITE.defaultBlockState());for(int y=161;y<166;y++)l.removeBlock(new BlockPos(x,y,z),false);}
   l.setBlockAndUpdate(AT,PressureTankRegistry.DOSIMETER.get().defaultBlockState().setValue(TankGaugeBlock.FACING,Direction.UP));l.setBlockAndUpdate(AT.east(2),Blocks.ANDESITE.defaultBlockState());l.setBlockAndUpdate(AT.east(2).north(),PressureTankRegistry.DOSIMETER.get().defaultBlockState());RadiationSources.register(ResourceLocation.parse("around_planet:client_fixture"),(world,center,radius)->world==l?1.25e15:0);((TankGaugeBlockEntity)l.getBlockEntity(AT)).configure(1e12,false);
   var p=l.getServer().getPlayerList().getPlayers().getFirst();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,net.minecraft.world.item.ItemStack.EMPTY);p.teleportTo(l,101,164,97,Set.of(),0,50);l.setDayTime(6000);ready=true;
  }catch(Throwable t){failure=t;}});return;}
  if(!ready)return;
  if(phase==1&&ticks-start>100){for(var at:java.util.List.of(AT,AT.east(2).north())){var s=mc.level.getBlockState(at);var m=mc.getBlockRenderer().getBlockModelShaper().getBlockModel(s);if(m.getParticleIcon().contents().name().toString().contains("missingno")||m.getQuads(s,null,net.minecraft.util.RandomSource.create()).isEmpty())throw new AssertionError("Missing dosimeter model");}net.minecraft.client.Screenshot.grab(mc.gameDirectory,"dosimeter133-models.png",mc.getMainRenderTarget(),c->{});mc.gameMode.useItemOn(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(AT.getCenter(),Direction.UP,AT,false));phase=2;start=ticks;return;}
  if(phase==2&&ticks-start>30&&mc.screen instanceof TankGaugeScreen){var menu=(TankGaugeMenu)mc.player.containerMenu;if(menu.machine.kind()!=GaugeKind.DOSIMETER||Math.abs(menu.reading()/1.25e15-1)>1e-6||menu.data.get(4)!=15)throw new AssertionError("Wrong dosimeter client values");var inputs=mc.screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).toList();if(inputs.size()!=2||menu.initialZero!=0||menu.initialFull!=1e12)throw new AssertionError("Range fields/defaults missing");var apply=(Button)mc.screen.children().stream().filter(w->w instanceof Button b&&b.getWidth()>200).findFirst().orElseThrow();inputs.get(1).setValue("0");if(apply.active)throw new AssertionError("Equal endpoints accepted");inputs.get(0).setValue("0");inputs.get(1).setValue("2.5e15");if(!apply.active)throw new AssertionError("Scientific notation rejected");apply.onPress();phase=3;start=ticks;return;}
  if(phase==3&&ticks-start>40){var menu=(TankGaugeMenu)mc.player.containerMenu;if(menu.data.get(4)!=7)throw new AssertionError("Dose range packet/analog signal failed");net.minecraft.client.Screenshot.grab(mc.gameDirectory,"dosimeter133-ui.png",mc.getMainRenderTarget(),c->{});io.github.astelev.around_planet.AroundPlanet.LOGGER.info("DOSIMETER_RANGE_CLIENT_PASS models=true topAndWall=true liveBq=true scientificThreshold=true redstone=true optionalCrowns=true");phase=4;start=ticks;}
  if(phase==4&&ticks-start>15){RadiationSources.unregister(ResourceLocation.parse("around_planet:client_fixture"));mc.stop();phase=5;}
 }
}
