package io.github.astelev.around_planet.client;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.compat.SablePassengers;
import io.github.astelev.around_planet.space.SpaceCells;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Quaternionf;
import org.joml.Vector3d;

/** Supplies orbital deck orientation to the camera system used by Player Tilt. */
@EventBusSubscriber(modid="around_planet",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class OrbitalPlayerTilt {
    private static final String ACS_API="com.playsi.aero_cam_sync.api.";

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        var mods=ModList.get();
        if(mods.isLoaded("aero_player_tilt") && mods.isLoaded("aero_cam_sync") && mods.isLoaded("sable"))
            event.enqueueWork(OrbitalPlayerTilt::register);
    }

    private static void register() {
        try {
            var api=Class.forName(ACS_API+"AeroCamSyncApi");
            var handle=api.getMethod("forMod",String.class).invoke(null,"around_planet");
            var sourceType=Class.forName(ACS_API+"TiltSource");
            var contextType=Class.forName(ACS_API+"TiltContext");
            var player=contextType.getMethod("player");
            var partial=contextType.getMethod("partialTick");
            var tiltClient=Class.forName("com.mlh.aero_player_tilt.client.tilt.ClientPlayerTilt");
            var settings=tiltClient.getMethod("settings");
            var rotateCamera=settings.getReturnType().getMethod("rotateCamera");
            var source=Proxy.newProxyInstance(sourceType.getClassLoader(),new Class<?>[]{sourceType},(instance,method,args)->switch(method.getName()){
                case "appliesTo" -> (boolean)rotateCamera.invoke(settings.invoke(null))
                        && orientation((Player)player.invoke(args[0]),(float)partial.invoke(args[0]))!=null;
                case "tilt" -> orientation((Player)player.invoke(args[0]),(float)partial.invoke(args[0]));
                case "toString" -> "Around Planet orbital deck tilt";
                case "hashCode" -> System.identityHashCode(instance);
                case "equals" -> instance==args[0];
                default -> InvocationHandler.invokeDefault(instance,method,args);
            });
            // Player Tilt's standard source delegates mounted players to its own seat logic.
            Class.forName(ACS_API+"AcsHandle").getMethod("addTiltSource",int.class,sourceType).invoke(handle,110,source);
            AroundPlanet.LOGGER.info("Orbital deck orientation registered with Aero Camera Sync");
        } catch(ReflectiveOperationException | LinkageError error) {
            AroundPlanet.LOGGER.warn("Aero Camera Sync API is unavailable for orbital deck orientation",error);
        }
    }

    public static Quaternionf orientation(Player player,float partial) {
        var level=player.level();
        if(!SpaceCells.hasCells(level) || player.isSpectator())return null;
        if(SablePassengers.ship(player) instanceof ClientSubLevel ship && SpaceCells.containsShip(level,ship.getUniqueId())){
            return new Quaternionf(ship.renderPose(partial).orientation());
        }
        // During the dismount hand-off the feet can touch the deck before Sable reports tracking.
        if(!SpaceCells.contains(level,player.getX(),player.getY(),player.getZ()))return null;
        Vec3 feet=player.position();
        var nearby=new BoundingBox3d(feet.x-.4,feet.y-.4,feet.z-.4,feet.x+.4,feet.y+.4,feet.z+.4);
        for(var candidate:Sable.HELPER.getAllIntersecting(level,nearby)){
            if(candidate instanceof ClientSubLevel ship && !ship.isRemoved() && SpaceCells.containsShip(level,ship.getUniqueId())){
                var local=ship.logicalPose().transformPositionInverse(new Vector3d(feet.x,feet.y,feet.z));
                var below=BlockPos.containing(local.x,local.y-.38,local.z);
                for(var pos: new BlockPos[]{below,below.above()}){
                    if(Sable.HELPER.getContaining(level,pos)!=ship || !level.hasChunkAt(pos))continue;
                    var shape=level.getBlockState(pos).getCollisionShape(level,pos,CollisionContext.empty());
                    for(var box:shape.toAabbs()){
                        double gap=local.y-pos.getY()-box.maxY;
                        if(gap>=-.06 && gap<=.38 && local.x>=pos.getX()+box.minX && local.x<=pos.getX()+box.maxX
                                && local.z>=pos.getZ()+box.minZ && local.z<=pos.getZ()+box.maxZ)
                            return new Quaternionf(ship.renderPose(partial).orientation());
                    }
                }
            }
        }
        return null;
    }

    private OrbitalPlayerTilt() {}
}
