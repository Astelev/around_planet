package io.github.astelev.around_planet.carbon;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OxygenConsumptionTest {
    @Test void nativeBurstsHoldAStableRateUntilTheNextSecond(){
        var meter=new OxygenConsumption();meter.record(100,50);
        for(long tick=100;tick<120;tick++)assertEquals(50,meter.rate(tick));
        meter.record(120,50);assertEquals(50,meter.rate(120));assertEquals(0,meter.rate(140));
    }
    @Test void sumsActualPartialDrainsAndMultipleConsumersInOneWindow(){
        var meter=new OxygenConsumption();meter.record(10,25);meter.record(10,7);meter.record(15,3);
        assertEquals(35,meter.rate(29));assertEquals(3,meter.rate(30));assertEquals(0,meter.rate(35));
    }
    @Test void longUnloadedGapsCannotResurrectOldConsumption(){
        var meter=new OxygenConsumption();meter.record(1,100);assertEquals(0,meter.rate(100000));meter.record(100001,7);assertEquals(7,meter.rate(100001));
        meter.record(100001,0);meter.record(100001,-1);assertEquals(7,meter.rate(100001));
    }
    @Test void neverWrapsToNegativeTelemetry(){
        var meter=new OxygenConsumption();meter.record(1,Integer.MAX_VALUE);meter.record(1,100);meter.record(2,Integer.MAX_VALUE);assertEquals(Integer.MAX_VALUE,meter.rate(2));
    }
}
