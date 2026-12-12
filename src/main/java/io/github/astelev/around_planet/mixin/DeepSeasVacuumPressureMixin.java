package io.github.astelev.around_planet.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.astelev.around_planet.compat.VacuumHullPressure;
import com.maxenonyme.createsubmarine.submarine.system.SubmarinePressureSystem;
import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentDetector;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.*;
@Pseudo @Mixin(targets="com.maxenonyme.createsubmarine.submarine.system.SubmarinePressureSystem",remap=false)
public abstract class DeepSeasVacuumPressureMixin {
 @Shadow private static Map<BlockPos,CompartmentDetector.Component> envelope(UUID id){throw new AssertionError();}
 @WrapMethod(method="processSubmarine") private static void pressure(UUID id,dev.ryanhcode.sable.companion.SubLevelAccess sub,Operation<Void> original){if(!(sub instanceof dev.ryanhcode.sable.sublevel.ServerSubLevel ship)){original.call(id,sub);return;}var old=VacuumHullPressure.enter(ship);try{original.call(id,sub);}finally{VacuumHullPressure.restore(old);}}
 @Inject(method="measureColumn",at=@At("HEAD"),cancellable=true) private static void column(Level level,org.joml.Vector3dc center,CallbackInfoReturnable<SubmarinePressureSystem.LiquidColumn> ci){var active=VacuumHullPressure.current();if(active!=null)ci.setReturnValue(new SubmarinePressureSystem.LiquidColumn(active.depth()>0?(int)Math.round(center.y())+active.depth():Integer.MIN_VALUE,1));}
 @WrapOperation(method={"applyPressure","crackWeakest"},at=@At(value="INVOKE",target="Ljava/lang/Math;floor(D)D")) private static double constantDepth(double y,Operation<Double> original,@Local(argsOnly=true,ordinal=0) int surface){var active=VacuumHullPressure.current();return active==null?original.call(y):surface-active.depth();}
 @Inject(method="applyPressure",at=@At("HEAD"),cancellable=true) private static void supplied(UUID id,Level plot,Level ocean,dev.ryanhcode.sable.companion.SubLevelAccess ship,BlockPos pos,net.minecraft.world.level.block.state.BlockState state,com.maxenonyme.createsubmarine.submarine.config.HullStrengthConfig.HullProperty property,int surface,boolean[] creak,CallbackInfo ci){var active=VacuumHullPressure.current();if(active==null)return;var room=envelope(id).get(pos);if(room==null||!active.supplied().contains(room.anchor()))ci.cancel();}
}
