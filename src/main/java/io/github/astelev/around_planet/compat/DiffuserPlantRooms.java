package io.github.astelev.around_planet.compat;

import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Room geometry is owned by existing hull detection; this adapter never flood-fills or loads chunks. */
public final class DiffuserPlantRooms {
    public record Geometry(Object token,long revision,int volume,Iterable<BlockPos> cells){}
    public static Geometry find(BlockEntity source){
        if(!(source.getLevel() instanceof ServerLevel level))return null;
        var ship=Sable.HELPER.getContaining(level,source.getBlockPos());
        if(ship==null)return StationaryAir.plantRoom(source);
        for(var room:CompartmentTracker.getCompartments(ship.getUniqueId())){
            if(!room.sealed()||(!room.internal().contains(source.getBlockPos())&&!room.internal().contains(source.getBlockPos().above()))||CompartmentTracker.isBreached(ship.getUniqueId(),room))continue;
            return new Geometry(room.internal(),0,room.internal().size(),room.internal());
        }
        return null;
    }
    private DiffuserPlantRooms(){}
}
