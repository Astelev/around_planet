package io.github.astelev.around_planet.radio;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class RadioMathTest {
 @Test void longDistancesDoNotOverflowIntegerSquares(){assertTrue(RadioMath.reaches(RadioMath.distanceSquared(0,0,0,100000,0,0,0),131072));assertFalse(RadioMath.reaches(RadioMath.distanceSquared(0,0,0,140000,0,0,0),131072));}
 @Test void seamDistanceUsesTheNearestPlanetImage(){assertEquals(4,RadioMath.distanceSquared(-65535,0,7,65535,0,7,131072));assertEquals(25,RadioMath.distanceSquared(0,0,0,0,3,4,0));}
 @Test void onlyCoveredEndpointsExtendTheirFrequency(){assertEquals(1000,RadioMath.effectiveRange(256,1000,0,true));assertEquals(2000,RadioMath.effectiveRange(256,1000,2000,true));assertEquals(256,RadioMath.effectiveRange(256,1000,2000,false));}
 @Test void malformedAndDisabledRangesDoNotReach(){assertFalse(RadioMath.reaches(Double.NaN,100));assertFalse(RadioMath.reaches(-1,100));assertFalse(RadioMath.reaches(1,Double.POSITIVE_INFINITY));assertFalse(RadioMath.reaches(0,0));assertTrue(RadioMath.reaches(4096,64));}
}
