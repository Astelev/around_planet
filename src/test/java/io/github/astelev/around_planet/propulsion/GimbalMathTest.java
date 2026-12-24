package io.github.astelev.around_planet.propulsion;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class GimbalMathTest {
 @Test void zeroAndOpposingSignalsCenterNozzle(){assertEquals(new io.github.astelev.around_planet.space.SpaceVector(0,1,0),GimbalMath.direction(0,0,0,0));assertEquals(GimbalMath.direction(0,0,0,0),GimbalMath.direction(15,15,7,7));}
 @Test void thrustMagnitudeAndConeRemainBounded(){for(int a=0;a<=15;a++)for(int b=0;b<=15;b++){var d=GimbalMath.direction(a,0,b,0);assertEquals(1,d.length(),1e-12);assertTrue(Math.toDegrees(Math.acos(d.y()))<=15.000001);}}
 @Test void fullSingleSignalReachesLimitAndChangesSign(){var a=GimbalMath.direction(15,0,0,0);var b=GimbalMath.direction(0,15,0,0);assertEquals(15,Math.toDegrees(Math.acos(a.y())),1e-10);assertEquals(a.z(),-b.z(),1e-12);}
}
