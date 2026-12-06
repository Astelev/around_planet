package io.github.astelev.around_planet.thermal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ThermalMathTest {
 @Test void sourcesAgreeWithTankScale(){assertEquals(23,ThermalMath.source(0,0));assertEquals(1500,ThermalMath.source(18,0),1e-10);assertEquals(-10,ThermalMath.source(0,33));assertEquals(-30,ThermalMath.source(0,53));assertEquals(-60,ThermalMath.source(0,83));}
 @Test void ambientCannotProduceFreeThrust(){assertEquals(0,ThermalMath.exhaust(23,4200,.5));assertEquals(0,ThermalMath.exhaust(-60,4200,.5));assertEquals(0,ThermalMath.exhaust(Double.NaN,4200,.5));}
 @Test void exhaustEnergyAndTemperatureAreLinked(){double v=ThermalMath.exhaust(1500,4200,.5);assertEquals(4200*.5*(1500-23),v*v/2,1e-6);assertEquals(2,ThermalMath.exhaust(423,4200,.5)/ThermalMath.exhaust(123,4200,.5),1e-10);}
 @Test void generatorIsSymmetricAndBounded(){assertEquals(0,ThermalMath.generation(23,23,.5,2000));assertEquals(16.5,ThermalMath.generation(23,-10,.5,2000));assertEquals(16.5,ThermalMath.generation(-10,23,.5,2000));assertEquals(2000,ThermalMath.generation(10000,-10,.5,2000));}
}
