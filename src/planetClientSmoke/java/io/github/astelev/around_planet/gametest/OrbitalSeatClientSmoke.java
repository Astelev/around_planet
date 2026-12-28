package io.github.astelev.around_planet.gametest;

import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.client.OrbitalPlayerTilt;
import io.github.astelev.around_planet.space.*;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3f;

@EventBusSubscriber(modid="around_planet",value=Dist.CLIENT)
public final class OrbitalSeatClientSmoke {
    private static final UUID CELL=UUID.fromString("00000000-0000-0000-1111-000000000154");
    private static volatile ServerSubLevel ship;
    private static volatile BlockPos seat;
    private static volatile Throwable failure;
    private static volatile boolean clearExit;
    private static int ticks, phase, started;

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if(!Boolean.getBoolean("around_planet.orbitalSeatSmoke"))return;
        if(failure!=null)throw new AssertionError("Orbital seat fixture failed",failure);
        var mc=Minecraft.getInstance();
        if(mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen){
            for(var widget:mc.screen.children())if(widget instanceof net.minecraft.client.gui.components.Button button
                    && button.getMessage().getString().contains("I know")){button.onPress();return;}
        }
        if(mc.player==null || mc.level==null || mc.getSingleplayerServer()==null)return;
        if(++ticks>1000)throw new AssertionError("Orbital seat timeout phase="+phase);
        if(phase==0 && ticks>70){
            phase=1;
            start(mc,OrbitalSeatClientSmoke::assemble);
        }else if(phase==1 && ship!=null && mc.player.isPassenger() && SpaceCells.contains(mc.player)){
            phase=2;started=ticks;
            start(mc,p->rotate(p,Math.PI/2));
        }else if(phase==2 && ticks-started>30 && mc.player.isPassenger()){
            checkTilt(mc,new Vector3f(-1,0,0));
            phase=3;started=ticks;
            start(mc,p->rotate(p,Math.PI));
        }else if(phase==3 && ticks-started>30 && mc.player.isPassenger()){
            checkTilt(mc,new Vector3f(0,-1,0));
            phase=4;started=ticks;
            start(mc,OrbitalSeatClientSmoke::leave);
        }else if(phase==4 && clearExit && !mc.player.isPassenger()){
            var direction=OrbitalPlayerTilt.orientation(mc.player,1);
            if(direction==null && ticks-started<60)return;
            require(direction!=null && direction.transform(new Vector3f(0,1,0)).y<-.95f,"Camera lost the inverted deck on exit");
            checkTilt(mc,new Vector3f(0,-1,0));
            AroundPlanet.LOGGER.info("ORBITAL_SEAT_PASS blocked exit retained passenger, clear exit stayed above inverted seat, camera retained ship up");
            phase=5;
            mc.stop();
        }
    }

    private static void assemble(ServerPlayer player){
        PlanetConfig.ENABLED.set(true);
        PlanetConfig.SPACE_GRAVITY.set(0.0);
        PlanetConfig.VACUUM.set(false);
        var level=player.serverLevel();
        var container=SubLevelContainer.getContainer(level);
        container.physicsSystem().setPaused(true);
        player.setGameMode(GameType.CREATIVE);
        player.setNoGravity(true);
        player.getAbilities().flying=true;
        player.onUpdateAbilities();

        var pos=BlockPos.containing(player.getX(),280,player.getZ());
        var floor=pos.below();
        level.setBlockAndUpdate(floor,Blocks.IRON_BLOCK.defaultBlockState());
        var seatState=net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .get(net.minecraft.resources.ResourceLocation.parse("create:white_seat")).defaultBlockState();
        level.setBlockAndUpdate(pos,seatState);
        var body=SubLevelAssemblyHelper.assembleBlocks(level,pos,List.of(pos,floor),new BoundingBox3i(pos.getX(),floor.getY(),pos.getZ(),pos.getX(),pos.getY(),pos.getZ()));
        var b=body.getPlot().getBoundingBox();
        seat=new BlockPos(b.minX(),b.maxY(),b.minZ());
        require(level.getBlockState(seat).getBlock() instanceof SeatBlock,"Expected Create seat in sublevel");
        var cells=SpaceCells.get(level);
        for(var cell:cells.all())cells.remove(level,cell);
        cells.add(level,new SpaceCells.Cell(CELL,73,40000,6144,0,0,2200,0,List.of(body.getUniqueId())));
        var data=SpaceOrbitData.get(level.getServer());
        var planet=new PlanetScale(PlanetConfig.PLANET_SIZE.get()).geometry();
        var system=new CelestialSystem(planet.radius(),9.81*planet.radius()*planet.radius(),0);
        data.system(system);
        data.put(CELL,new SpaceTrajectory(CelestialSystem.EARTH,level.getGameTime(),
                new SpaceState(new SpaceVector(0,planet.radius()+12000,0),SpaceVector.ZERO),0));
        data.navigate(CELL,new SpaceNavigation(planet,SpaceFrame.IDENTITY));
        container.physicsSystem().getPipeline().teleport(body,new Vector3d(40000,6144,0),new Quaterniond());
        body.updateBoundingBox();body.updateLastPose();
        container.addForceLoadTicket(body,dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType.COMMAND_FORCED,net.minecraft.util.Unit.INSTANCE);
        ship=body;
        player.teleportTo(40000,6144,0);
        SeatBlock.sitDown(level,seat,player);
        require(player.isPassenger(),"Create failed to seat the player");
    }

    private static void rotate(ServerPlayer player,double angle){
        var physics=SubLevelContainer.getContainer(player.serverLevel()).physicsSystem();
        physics.getPipeline().teleport(ship,new Vector3d(ship.logicalPose().position()),new Quaterniond().rotationZ(angle));
        ship.updateBoundingBox();ship.updateLastPose();
        player.getVehicle().positionRider(player);
    }

    private static void leave(ServerPlayer player){
        var level=player.serverLevel();
        var vehicle=player.getVehicle();
        level.setBlockAndUpdate(seat.above(),Blocks.IRON_BLOCK.defaultBlockState());
        player.setShiftKeyDown(true);
        player.rideTick();
        require(player.getVehicle()==vehicle,"Player dismounted into a blocked local headroom");
        level.setBlockAndUpdate(seat.above(),Blocks.AIR.defaultBlockState());
        double top=level.getBlockState(seat).getCollisionShape(level,seat,CollisionContext.empty()).max(Direction.Axis.Y);
        player.setShiftKeyDown(true);
        player.rideTick();
        require(!player.isPassenger(),"Clear seat exit was blocked");
        var local=ship.logicalPose().transformPositionInverse(player.position());
        require(Math.abs(local.x-seat.getX()-.5)<.02 && Math.abs(local.z-seat.getZ()-.5)<.02
                && Math.abs(local.y-seat.getY()-top-.02)<.025,"Dismounted somewhere other than above the local seat: "+local);
        clearExit=true;
    }

    private static void checkTilt(Minecraft mc,Vector3f expected){
        var camera=mc.gameRenderer.getMainCamera();
        var look=camera.getLookVector();
        var projected=new Vector3f(expected).fma(-expected.dot(look),look).normalize();
        var up=camera.getUpVector();
        require(up.dot(projected)>.9f,"Camera did not use orbital deck up: "+up+" expected "+projected);
    }

    private static void start(Minecraft mc,java.util.function.Consumer<ServerPlayer> action){
        var server=mc.getSingleplayerServer();
        server.execute(()->{
            try{action.accept(server.getPlayerList().getPlayers().getFirst());}
            catch(Throwable error){failure=error;}
        });
    }

    private static void require(boolean valid,String message){if(!valid)throw new AssertionError(message);}
}
