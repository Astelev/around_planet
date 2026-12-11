package io.github.astelev.around_planet.thermal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ThermalReservoirTest {
 private static ThermalContact capacity(HeatBuffer buffer,double capacity){return new ThermalContact(){public double value(){return buffer.value();}public void set(double t){buffer.set(t);}public double capacity(){return capacity;}};}
 @Test void idealNetworkSharesCoolingAndConservesHeat(){var source=new HeatBuffer();var engine=new HeatBuffer();source.set(2300);engine.set(2000);var load=new ThermalReservoir(List.of(capacity(source,20),engine));double before=20*source.value()+engine.value(),start=before/21;load.equalize();double impulse=load.burn(.5,1050,.5,2),expected=23+(start-23)*Math.exp(-1d/21);assertEquals(expected,engine.value(),1e-9);assertEquals(expected,source.value(),1e-9);assertTrue(engine.value()>2100);assertEquals(before-21*expected,(start-23)*21*(-Math.expm1(-1d/21)),1e-8);assertTrue(impulse*impulse/(2*.5)<=(before-21*expected)*30000*.5);}
 @Test void substepsAndMultipleEnginesCannotDuplicateSharedHeat(){var a=new HeatBuffer();var b=new HeatBuffer();a.set(2000);b.set(2000);var one=new ThermalReservoir(List.of(a,b));double impulse=one.burn(1,1050,.5,2);var x=new HeatBuffer();var y=new HeatBuffer();x.set(2000);y.set(2000);var many=new ThermalReservoir(List.of(x,y));double sum=0;for(int i=0;i<200;i++)sum+=many.burn(.005,1050,.5,2);assertEquals(impulse,sum,1e-7);assertEquals(a.value(),x.value(),1e-8);assertEquals(y.value(),x.value(),1e-9);}
 @Test void fixedImpulseUsesTotalCapacity(){var a=new HeatBuffer();var b=new HeatBuffer();a.set(2000);b.set(2000);var load=new ThermalReservoir(List.of(a,b));double speed=ThermalMath.exhaust(load.temperature(),1050,.5),mass=ThermalMath.massForImpulse(speed,500,2/load.capacity(),.5);assertEquals(500,load.burn(mass,1050,.5,2),1e-7);assertEquals(a.value(),b.value());}
}
