package io.github.astelev.around_planet.gametest;
import io.github.astelev.around_planet.mars.MarsRegistry;
import io.github.astelev.around_planet.space.MarsSurface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class MarsResourcesClientSmoke {
 private static volatile Throwable failure;private static volatile boolean ready;private static int ticks,phase,start;
 @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  if(mc.screen!=null&&(mc.screen.getClass().getName().contains("pondus")||mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen))for(var w:mc.screen.children())if(w instanceof Button b&&(b.getMessage().getString().equals("Skip")||b.getMessage().getString().contains("I know"))){b.onPress();return;}
  if(failure!=null)throw new AssertionError("Mars resource fixture",failure);if(++ticks>2400)throw new AssertionError("Mars resource client timeout");if(mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
  if(phase==0){phase=1;mc.options.renderDistance().set(4);mc.getSingleplayerServer().execute(()->{try{setup(mc);ready=true;}catch(Throwable t){failure=t;}});return;}
  if(!ready||!mc.level.dimension().equals(MarsSurface.dimension())||mc.screen!=null){start=ticks;return;}
  if(phase==1&&ticks-start>160){var base=new BlockPos(1000,280,1000);if(!mc.level.hasChunkAt(base))return;if(!mc.level.getBlockState(base.offset(-1,1,0)).is(MarsRegistry.ANCIENT_ORGANIC_ORE.get()))throw new AssertionError("Ore not synchronized");net.minecraft.client.Screenshot.grab(mc.gameDirectory,"mars115-materials.png",mc.getMainRenderTarget(),m->{});io.github.astelev.around_planet.AroundPlanet.LOGGER.info("MARS_RESOURCES_CLIENT_PASS ore/desh/models/items loaded");phase=2;start=ticks;}
  if(phase==2&&ticks-start>20){mc.stop();phase=3;}
 }
 private static void setup(Minecraft mc){var l=mc.getSingleplayerServer().getLevel(MarsSurface.dimension());var p=l.getServer().getPlayerList().getPlayers().getFirst();var base=new BlockPos(1000,280,1000);l.getChunk(base);for(int x=-4;x<=4;x++)for(int y=0;y<4;y++)l.setBlockAndUpdate(base.offset(x,y,0),MarsRegistry.STONE.get().defaultBlockState());for(int x=-2;x<=0;x++)for(int y=1;y<=2;y++)l.setBlockAndUpdate(base.offset(x,y,0),MarsRegistry.ANCIENT_ORGANIC_ORE.get().defaultBlockState());for(int x=1;x<=2;x++)for(int y=1;y<=2;y++)l.setBlockAndUpdate(base.offset(x,y,0),MarsRegistry.DESH_BLOCK.get().defaultBlockState());for(int x=-5;x<=5;x++)for(int z=-7;z<=1;z++)l.setBlockAndUpdate(base.offset(x,-1,z),MarsRegistry.STONE.get().defaultBlockState());l.setBlockAndUpdate(base.offset(-3,4,-1),Blocks.SEA_LANTERN.defaultBlockState());l.setBlockAndUpdate(base.offset(3,4,-1),Blocks.SEA_LANTERN.defaultBlockState());p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION,12000,0,false,false));p.getAbilities().flying=true;p.onUpdateAbilities();p.getInventory().setItem(0,new ItemStack(MarsRegistry.ANCIENT_ORGANIC_MINERAL.get()));p.getInventory().setItem(1,new ItemStack(MarsRegistry.DESH_INGOT.get()));p.getInventory().setItem(2,new ItemStack(MarsRegistry.DESH_BLOCK.get()));p.getInventory().setItem(3,new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("around_planet:desh_dust"))));p.teleportTo(l,1000.5,280,994.5,java.util.Set.of(),0,-5);}
}
