package io.github.astelev.around_planet.compat;
import com.rae.crowns.content.thermodynamics.IHaveTemperature;
import io.github.astelev.around_planet.thermal.*;
import net.minecraft.world.level.block.entity.BlockEntity;
/** Crowns owns nuclear power, decay, water enthalpy and temperature persistence. */
final class CrownsHeatBridge {
 static ThermalContact contact(BlockEntity be){
  if(!(be instanceof IHaveTemperature port)||!net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).getNamespace().equals("crowns"))return null;
  if(!Float.isFinite(port.getTemperature())||!Float.isFinite(port.getThermalCapacity())||port.getThermalCapacity()<=0||port.getThermalConductivity()<=0)return null;
  return new ThermalContact(){
   public Object identity(){return be;}
   public boolean foreign(){return true;}
   public double value(){double t=port.getTemperature()-273.15;return Math.abs(t-ThermalMath.AMBIENT)<.0001?ThermalMath.AMBIENT:t;}
   public double capacity(){return port.getThermalCapacity()/ThermalConfig.unitJoules();}
   public void set(double celsius){double kelvin=celsius+273.15;if(!Double.isFinite(kelvin))return;port.addTemperature((float)(kelvin-port.getTemperature()));be.setChanged();if(be.getLevel()!=null&&be.getLevel().getGameTime()%10==0)be.getLevel().sendBlockUpdated(be.getBlockPos(),be.getBlockState(),be.getBlockState(),2);}
  };
 }
 private CrownsHeatBridge(){}
}
