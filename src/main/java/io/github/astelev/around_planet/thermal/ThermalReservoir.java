package io.github.astelev.around_planet.thermal;
import java.util.List;
/** One ideal connected component. Pipes store no heat; every machine pays its share. */
public record ThermalReservoir(List<ThermalContact> contacts,Runnable afterBurn) {
 public ThermalReservoir(List<ThermalContact> contacts){this(contacts,()->{});}
 public double capacity(){return contacts.stream().mapToDouble(ThermalContact::capacity).sum();}
 public double temperature(){double sum=0;for(var c:contacts)sum+=c.value()*c.capacity();return sum/capacity();}
 public void set(double temperature){for(var c:contacts)c.set(temperature);}
 public void equalize(){set(temperature());}
 public double burn(double mass,double specificHeat,double efficiency,double heatCost){var buffer=new HeatBuffer();buffer.set(temperature());double impulse=buffer.exhaustImpulse(mass,specificHeat,efficiency,heatCost/capacity());set(buffer.value());afterBurn.run();return impulse;}
}
