package io.github.astelev.around_planet.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ryanhcode.sable.sublevel.SubLevel;
import io.github.astelev.around_planet.AroundPlanet;
import io.github.astelev.around_planet.compat.ShipSyncProbe;
import io.github.astelev.around_planet.diagnostics.SeamDiagnostics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import org.spongepowered.asm.mixin.*;

/** Trace the actual Simulated assembler path without replacing its removal/transfer logic. */
@Pseudo
@Mixin(targets="dev.simulated_team.simulated.util.SimAssemblyHelper",remap=false)
public abstract class ShipDisassemblyTraceMixin {
    @WrapMethod(method="disassembleSubLevel")
    private static void around_planet$disassembly(Level level,SubLevel ship,BlockPos from,BlockPos to,Rotation rotation,boolean sound,Operation<Void> original){
        boolean trace=!level.isClientSide&&SeamDiagnostics.enabled();
        if(trace)AroundPlanet.LOGGER.info("[AP-SHIP-DISASSEMBLY] stage=BEGIN dim={} ship={} from={} to={} rotation={} snapshot={}",level.dimension().location(),ship.getUniqueId(),from,to,rotation,summary(ship));
        try{original.call(level,ship,from,to,rotation,sound);}
        catch(RuntimeException|Error failure){if(trace)AroundPlanet.LOGGER.error("[AP-SHIP-DISASSEMBLY] stage=FAILED ship="+ship.getUniqueId(),failure);throw failure;}
        finally{if(trace)AroundPlanet.LOGGER.info("[AP-SHIP-DISASSEMBLY] stage=END ship={} removed={} snapshot={}",ship.getUniqueId(),ship.isRemoved(),summary(ship));}
    }
    private static String summary(SubLevel ship){
        if(ship.isRemoved())return "removed";
        try{var snapshot=ShipSyncProbe.capture(ship);
        return "complete="+snapshot.complete()+" sections="+snapshot.sections().size()+" rawBlocks="+snapshot.sections().stream().mapToInt(s->s.blocks()).sum();
        }catch(RuntimeException failure){return "unavailable="+failure.getClass().getSimpleName();}
    }
}
