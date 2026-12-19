package io.github.astelev.around_planet.carbon;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OxygenConsumptionTest {
    @Test void nativeBurstsPublishOnlyAfterTheWholeSecondCompletes(){
        var meter=new OxygenConsumption();meter.record(100,50);
        for(long tick=100;tick<120;tick++)assertEquals(0,meter.rate(tick));
        meter.record(120,50);assertEquals(50,meter.rate(120));assertEquals(50,meter.rate(140));assertEquals(0,meter.rate(160));
    }
    @Test void sumsActualPartialDrainsAndMultipleConsumersInOneCompletedWindow(){
        var meter=new OxygenConsumption();meter.record(10,25);meter.record(10,7);meter.record(15,3);
        assertEquals(0,meter.rate(19));assertEquals(35,meter.rate(20));assertEquals(35,meter.rate(39));assertEquals(0,meter.rate(40));
    }
    @Test void longUnloadedGapsCannotResurrectOldConsumption(){
        var meter=new OxygenConsumption();meter.record(1,100);assertEquals(0,meter.rate(100000));meter.record(100001,7);assertEquals(0,meter.rate(100001));
        meter.record(100001,0);meter.record(100001,-1);assertEquals(7,meter.rate(100020));assertEquals(0,meter.rate(100040));
    }
    @Test void neverWrapsToNegativeTelemetry(){
        var meter=new OxygenConsumption();meter.record(1,Integer.MAX_VALUE);meter.record(1,100);meter.record(2,Integer.MAX_VALUE);assertEquals(Integer.MAX_VALUE,meter.rate(20));
    }
    @Test void delayedMachineBillingDoesNotExposeTheBaseRateBetweenPayments(){
        var meter=new OxygenConsumption();int[] offsets={0,3,1,7,9,2,12,4};
        for(int tick=0;tick<160;tick++){
            // Block entity ticks and update packets may happen before the machine billing queue.
            assertEquals(tick<20?0:60,meter.rate(tick),"Before billing at tick "+tick);
            if(tick%20==0)meter.record(tick,50);
            if(tick%20==offsets[tick/20])meter.record(tick,10);
            assertEquals(tick<20?0:60,meter.rate(tick),"After billing at tick "+tick);
        }
    }
    @Test void stoppingMachinesThenDiffuserPublishesFiftyThenZero(){
        var meter=new OxygenConsumption();meter.record(0,50);meter.record(6,10);meter.record(20,50);
        assertEquals(60,meter.rate(20));assertEquals(60,meter.rate(39));assertEquals(50,meter.rate(40));assertEquals(50,meter.rate(59));assertEquals(0,meter.rate(60));
    }
}
