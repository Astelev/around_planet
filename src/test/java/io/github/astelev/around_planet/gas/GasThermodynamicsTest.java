package io.github.astelev.around_planet.gas;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class GasThermodynamicsTest{
 @Test void referenceBucketAndFullSingleBlockHaveAgreedPressure(){assertEquals(1,GasThermodynamics.pressure(1000,1,296.15),1e-12);assertEquals(1,GasThermodynamics.pressure(8000,8,296.15),1e-12);}
 @Test void isothermPreservesPVAndNumberOfBuckets(){double a=GasThermodynamics.pressure(4000,8,296.15),b=GasThermodynamics.pressure(4000,.5,296.15);assertEquals(a*8,b*.5,1e-12);assertEquals(16,b/a,1e-12);}
 @Test void pressureTracksAmountAndAbsoluteTemperature(){assertEquals(2,GasThermodynamics.pressure(2000,1,296.15),1e-12);assertEquals(2,GasThermodynamics.pressure(1000,1,592.3),1e-12);assertEquals(0,GasThermodynamics.pressure(0,8,1773.15));}
 @Test void adiabatHeatsOnCompressionAndCoolsOnExpansion(){double t=GasThermodynamics.adiabatic(296.15,8,1,1.4);assertTrue(t>296.15);assertEquals(296.15,GasThermodynamics.adiabatic(t,1,8,1.4),1e-9);}
 @Test void adiabaticPVPowerIsInvariant(){double p=GasThermodynamics.pressure(8000,8,296.15);double t=GasThermodynamics.adiabatic(296.15,8,.5,1.4),q=GasThermodynamics.pressure(8000,.5,t);assertEquals(p*Math.pow(8,1.4),q*Math.pow(.5,1.4),1e-8);}
 @Test void pressureModelIsScaleIndependentAcrossMultiblocks(){assertEquals(GasThermodynamics.pressure(8000,.8,300),GasThermodynamics.pressure(72000,7.2,300),1e-12);}
 @Test void conversionNeverDiscardsFractionalMillibuckets(){assertFalse(GasThermodynamics.exactBatch(1,125));assertTrue(GasThermodynamics.exactBatch(8,125));assertEquals(1,GasThermodynamics.convertedAmount(8,125));assertEquals(8000,GasThermodynamics.convertedAmount(1000,8000));}
 @Test void invalidOrNonfinitePhysicalStatesAreRejected(){assertThrows(IllegalArgumentException.class,()->GasThermodynamics.pressure(1,0,296));assertThrows(IllegalArgumentException.class,()->GasThermodynamics.pressure(1,1,Double.NaN));assertThrows(IllegalArgumentException.class,()->GasThermodynamics.adiabatic(300,8,1,1));}
}
