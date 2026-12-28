package io.github.astelev.around_planet.compat;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import io.github.astelev.around_planet.space.SpaceCells;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Create seat exits in the native plot, then transformed once into the flight cell. */
public final class OrbitalSeatExit {
    private static final ResourceLocation CREATE_SEAT=ResourceLocation.fromNamespaceAndPath("create","seat");
    private static final double CLEARANCE=.02;

    public static boolean canLeave(ServerPlayer player,Entity vehicle) {
        var ship=ship(vehicle);
        if(ship==null || !player.isAlive() || destination(player,vehicle,ship)!=null)return true;
        player.displayClientMessage(Component.translatable("around_planet.space.seat_exit_blocked"),true);
        return false;
    }

    public static boolean place(ServerPlayer player,Entity vehicle) {
        var ship=ship(vehicle);
        if(ship==null || !player.isAlive())return false;
        var target=destination(player,vehicle,ship);
        if(target==null)return false;
        var tracking=(EntityMovementExtension)player;
        tracking.sable$setTrackingSubLevel(ship);
        tracking.sable$setLastTrackingSubLevelID(ship.getUniqueId());
        player.teleportTo(target.x,target.y,target.z);
        player.resetFallDistance();
        return true;
    }

    private static SubLevel ship(Entity vehicle) {
        if(vehicle==null || vehicle.isRemoved() || !SpaceCells.hasCells(vehicle.level())
                || !CREATE_SEAT.equals(BuiltInRegistries.ENTITY_TYPE.getKey(vehicle.getType())))return null;
        var ship=SablePassengers.ship(vehicle);
        return ship!=null && SpaceCells.containsShip(vehicle.level(),ship.getUniqueId())?ship:null;
    }

    private static Vec3 destination(ServerPlayer player,Entity vehicle,SubLevel ship) {
        var level=player.serverLevel();
        var local=Sable.HELPER.getContaining(vehicle)==ship?vehicle.position():ship.logicalPose().transformPositionInverse(vehicle.position());
        var seat=BlockPos.containing(local);
        var bounds=level.getBlockState(seat).getCollisionShape(level,seat,CollisionContext.empty());
        double top=bounds.isEmpty()?0:bounds.max(Direction.Axis.Y);
        var feet=new Vec3(local.x,seat.getY()+top+CLEARANCE,local.z);
        var body=player.getDimensions(Pose.STANDING).makeBoundingBox(feet);
        var min=BlockPos.containing(body.minX,body.minY,body.minZ);
        var max=BlockPos.containing(body.maxX,body.maxY,body.maxZ);
        for(var pos:BlockPos.betweenClosed(min,max)){
            if(Sable.HELPER.getContaining(level,pos)!=ship || !level.hasChunkAt(pos))return null;
            var shape=level.getBlockState(pos).getCollisionShape(level,pos,CollisionContext.empty());
            if(intersects(body,shape.toAabbs(),pos))return null;
        }
        return ship.logicalPose().transformPosition(feet);
    }

    private static boolean intersects(AABB body,Iterable<AABB> shapes,BlockPos pos) {
        for(var shape:shapes)if(body.intersects(shape.move(pos)))return true;
        return false;
    }

    private OrbitalSeatExit() {}
}
