package io.github.astelev.around_planet.thermal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class HeatBufferTest {
 @Test void transferPaysForElectricityAndWarmsColdSide(){var a=new HeatBuffer();var b=new HeatBuffer();a.set(123);b.set(23);double q=HeatBuffer.transfer(a,b,.05,.1);assertEquals(5,q);assertEquals(118,a.value());assertEquals(27.5,b.value());assertEquals(146,a.value()+b.value()+q*.1);}
 @Test void isolatedPairStopsAndDoesNotResetToAmbient(){var a=new HeatBuffer();var b=new HeatBuffer();a.set(1000);for(int i=0;i<1000;i++)HeatBuffer.transfer(a,b,.05,.1);assertEquals(a.value(),b.value(),1e-8);assertTrue(a.value()>400);}
 @Test void rocketHeatAndImpulseDoNotDependOnSubstepSize(){var one=new HeatBuffer();var many=new HeatBuffer();one.set(1000);many.set(1000);double impulse=one.exhaustImpulse(.8,4200,.5),sum=0;for(int i=0;i<1000;i++)sum+=many.exhaustImpulse(.0008,4200,.5);assertEquals(one.value(),many.value(),1e-8);assertEquals(impulse,sum,1e-7);assertTrue(impulse*impulse/(2*.8)<= (1000-one.value())*4200*.5+1e-8);}
 @Test void radiatorCannotCoolBelowItsSink(){var b=new HeatBuffer();b.set(100);assertEquals(77,b.remove(1000,23));assertEquals(23,b.value());assertEquals(0,b.remove(50,23));}
 @Test void malformedSaveCannotAddInfiniteEnergy(){var b=new HeatBuffer();b.set(Double.NaN);assertEquals(23,b.value());b.set(-10000);assertEquals(-273.15,b.value());assertEquals(0,b.exhaustImpulse(1,4200,.5));}
 @Test void invalidRadiatorOverridesAreRejected(){assertTrue(RadiatorEnvironment.valid("around_planet:moon=-100,0.005"));assertFalse(RadiatorEnvironment.valid("around_planet:moon=NaN,0.5"));assertFalse(RadiatorEnvironment.valid("around_planet:moon=0,-1"));}
 @Test void higherHeatCostPaysMoreWithoutIncreasingInitialJetSpeed(){var one=new HeatBuffer();var many=new HeatBuffer();var old=new HeatBuffer();one.set(1000);many.set(1000);old.set(1000);double impulse=one.exhaustImpulse(.8,1050,.5,2),sum=0;for(int n=0;n<1000;n++)sum+=many.exhaustImpulse(.0008,1050,.5,2);double oldImpulse=old.exhaustImpulse(.8,1050,.5);assertEquals(23+977*Math.exp(-1.6),one.value(),1e-9);assertEquals(one.value(),many.value(),1e-8);assertEquals(impulse,sum,1e-7);assertTrue(impulse<oldImpulse);assertTrue(impulse*impulse/(2*.8)<=(1000-one.value())*30000*.5);}
}
