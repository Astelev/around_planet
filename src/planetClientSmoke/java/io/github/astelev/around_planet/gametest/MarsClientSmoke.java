package io.github.astelev.around_planet.gametest;
import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.space.*;
import io.github.astelev.around_planet.intake.*;
import io.github.astelev.around_planet.mars.*;
import io.github.astelev.around_planet.client.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import java.util.*;
@net.neoforged.fml.common.EventBusSubscriber(modid="around_planet",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class MarsClientSmoke {
 private static volatile Throwable failure;private static volatile boolean ready;private static volatile BlockPos source;private static int ticks,phase,start;
 @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  if(mc.screen!=null&&(mc.screen.getClass().getName().contains("pondus")||mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen))for(var w:mc.screen.children())if(w instanceof Button b&&(b.getMessage().getString().equals("Skip")||b.getMessage().getString().contains("I know"))){b.onPress();return;}
  if(failure!=null)throw new AssertionError("Mars client fixture",failure);if(++ticks>2400)throw new AssertionError("Mars timeout phase="+phase);if(mc.player==null||mc.getSingleplayerServer()==null||ticks<100)return;
  if(phase==0){phase=1;start=ticks;mc.options.renderDistance().set(5);mc.options.hideGui=false;mc.getSingleplayerServer().execute(()->{try{setup(mc);}catch(Throwable t){failure=t;}});return;}if(!ready||!mc.level.dimension().equals(MarsSurface.dimension()))return;
  mc.hitResult=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(source),Direction.NORTH,source,false);
  if(phase==1&&ticks-start>240){var be=mc.level.getBlockEntity(source);if(!(be instanceof AtmosphericIntakeBlockEntity intake))return;var hud=SpaceHud.current();if(intake.tank.isEmpty()||hud==null||!CelestialSystem.MARS.equals(hud.primary())||!MarsAtlasTexture.ready())return;
   if(!(intake.pressure>0&&intake.pressure<1)||intake.getSpeed()==0)throw new AssertionError("Mars intake pressure/kinetics");
   for(var block:List.of(MarsRegistry.STONE.get(),MarsRegistry.DRY_ICE.get(),AtmosphericIntakeRegistry.BLOCK.get()))if(mc.getBlockRenderer().getBlockModel(block.defaultBlockState()).getParticleIcon().contents().name().getPath().contains("missing"))throw new AssertionError("Missing model "+block);
   AroundPlanet.LOGGER.info("MARS_CLIENT_PASS pressure={} production={} gas={} amount={} rpm={} skyFrames={} atlas=true primary={}",intake.pressure,intake.production,intake.tank.getFluid().getFluid(),intake.tank.getFluidAmount(),intake.getSpeed(),SpaceSkyRenderer.frames,hud.primary());net.minecraft.client.Screenshot.grab(mc.gameDirectory,"mars109-intake-terrain.png",mc.getMainRenderTarget(),m->{});phase=2;start=ticks;
  }else if(phase==2&&ticks-start>20){phase=3;start=ticks;mc.getSingleplayerServer().execute(()->{try{var level=mc.getSingleplayerServer().getLevel(MarsSurface.dimension());var telescope=source.north(3);level.setBlockAndUpdate(telescope,io.github.astelev.around_planet.maneuver.ManeuverRegistry.TELESCOPE.get().defaultBlockState());io.github.astelev.around_planet.compat.TelescopeAccess.open(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst(),telescope);}catch(Throwable t){failure=t;}});
  }else if(phase==3&&ticks-start>30&&mc.screen instanceof OrbitMapScreen){for(var widget:mc.screen.children())if(widget instanceof Button button&&button.getMessage().getString().equals("System: Mars")){button.onPress();phase=4;start=ticks;return;}}
  else if(phase==4&&ticks-start>40){if(!(mc.screen instanceof OrbitMapScreen))throw new AssertionError("Solar chart closed");AroundPlanet.LOGGER.info("MARS_CLIENT_MAP_PASS telescope=true solarChart=true");net.minecraft.client.Screenshot.grab(mc.gameDirectory,"mars109-solar-chart.png",mc.getMainRenderTarget(),m->{});phase=5;start=ticks;}
  else if(phase==5&&ticks-start>20){mc.stop();phase=6;}
 }
 private static void setup(Minecraft mc){var server=mc.getSingleplayerServer();var level=server.getLevel(MarsSurface.dimension());var data=SpaceOrbitData.get(server);var sys=data.system();if(sys==null){var g=new PlanetScale(io.github.astelev.around_planet.PlanetConfig.PLANET_SIZE.get()).geometry();sys=new CelestialSystem(g.radius(),io.github.astelev.around_planet.PlanetConfig.SPACE_GRAVITY.get()*g.radius()*g.radius(),level.getGameTime());data.system(sys);}
  var geometry=MarsSurface.geometry(sys);var sun=sys.sunlight(CelestialSystem.MARS,SpaceVector.ZERO,level.getGameTime());var coords=geometry.surface(sun.scale(geometry.radius()));int x=(int)coords.x()+400,z=(int)coords.z()+300;
  for(int dx=-32;dx<=32;dx+=16)for(int dz=-32;dz<=32;dz+=16){var chunk=new net.minecraft.world.level.ChunkPos(new BlockPos(x+dx,0,z+dz));level.setChunkForced(chunk.x,chunk.z,true);level.getChunk(chunk.x,chunk.z);}
  int y=level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,x,z)+2;source=new BlockPos(x,y,z);
  for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++)level.setBlockAndUpdate(source.offset(dx,-1,dz),MarsRegistry.STONE.get().defaultBlockState());
  level.setBlockAndUpdate(source.east(2),MarsRegistry.DRY_ICE.get().defaultBlockState());level.setBlockAndUpdate(source,AtmosphericIntakeRegistry.BLOCK.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
  var motor=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:creative_motor"));level.setBlockAndUpdate(source.above(),motor.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,Direction.DOWN));var be=(com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity)level.getBlockEntity(source.above());be.initialize();be.generatedSpeed.setValue(64);
  var player=server.getPlayerList().getPlayers().getFirst();player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.setNoGravity(true);player.getAbilities().flying=true;player.onUpdateAbilities();player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("create:goggles"))));player.teleportTo(level,x+.5,y+1,z-5,Set.of(),0,10);ready=true;
 }
}
