package io.github.astelev.around_planet.gas;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class GaugeKindTest {
    @Test void barometerIncludesThresholdAndSupportsBothDirections(){
        var k=GaugeKind.BAROMETER;assertTrue(k.active(12,12,false));assertFalse(k.active(11.99,12,false));assertTrue(k.active(11.99,12,true));assertFalse(k.active(12.01,12,true));
    }
    @Test void thermometerUsesCelsiusAndCoolingDirection(){
        var k=GaugeKind.THERMOMETER;assertTrue(k.active(-120,-120,true));assertTrue(k.active(-123,-120,true));assertFalse(k.active(-119,-120,true));assertTrue(k.active(23,20,false));assertTrue(k.defaultBelow);
    }
    @Test void invalidThresholdOrNonfiniteReadingNeverActivates(){
        for(var kind:GaugeKind.values()){assertFalse(kind.active(Double.NaN,kind.defaultThreshold,false));assertFalse(kind.valid(Double.POSITIVE_INFINITY));assertFalse(kind.valid(Double.NaN));assertFalse(kind.valid(kind.min-1));assertFalse(kind.valid(Math.nextUp(kind.max)));}
        assertFalse(GaugeKind.BAROMETER.valid(-.01));assertTrue(GaugeKind.THERMOMETER.valid(-272.15));
    }
    @Test void exactPhysicalSetpointsTolerateOnlyFloatingPointRoundoff(){
        assertTrue(GaugeKind.BAROMETER.active(Math.nextDown(12.5),12.5,false));
        assertTrue(GaugeKind.THERMOMETER.active(Math.nextUp(-120.0),-120,true));
        assertFalse(GaugeKind.BAROMETER.active(12.4999,12.5,false));
        assertFalse(GaugeKind.THERMOMETER.active(-119.9999,-120,true));
    }
}
