package io.github.astelev.around_planet.intake;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class IntakeMathTest {
 @Test void outputScalesWithNativePressureAndShaftSpeed(){assertEquals(100,IntakeMath.rate(64,1,100));assertEquals(10,IntakeMath.rate(64,.1,100));assertEquals(5,IntakeMath.rate(-32,.1,100));}
 @Test void noGasInZeroPressureAndNoFreeOutputAtZeroSpeed(){assertEquals(0,IntakeMath.rate(64,0,100));assertEquals(0,IntakeMath.rate(0,1,100));assertEquals(0,IntakeMath.rate(64,-1,100));}
 @Test void overspeedIsCappedAndInvalidInputsAreRejected(){assertEquals(400,IntakeMath.rate(100000,1,100));assertEquals(0,IntakeMath.rate(Double.NaN,1,100));assertEquals(0,IntakeMath.rate(64,Double.POSITIVE_INFINITY,100));}
}
