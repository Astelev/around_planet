package io.github.astelev.around_planet.compat;
import io.github.astelev.around_planet.thermal.ThermalContact;
import net.minecraft.world.level.block.entity.BlockEntity;
/** Class-loading boundary: no Crowns classes are resolved on the standalone path. */
public final class CrownsIntegration {
 public static boolean enabled(){return net.neoforged.fml.ModList.get().isLoaded("crowns");}
 public static ThermalContact contact(BlockEntity be){return enabled()&&be!=null?CrownsHeatBridge.contact(be):null;}
 public static double activityBq(net.minecraft.world.level.Level level,net.minecraft.world.phys.Vec3 center,double radius){return enabled()?CrownsRadiationBridge.activityBq(level,center,radius):0;}
 private CrownsIntegration(){}
}
