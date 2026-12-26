package io.github.astelev.around_planet.lifesupport;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class HullPressureRulesTest {
 @Test void parsesPlanetDepthsAndRejectsBadRules(){assertTrue(HullPressureRules.valid("around_planet:mars=9"));assertTrue(HullPressureRules.valid("other:venus=900"));assertFalse(HullPressureRules.valid("moon=-1"));assertFalse(HullPressureRules.valid("around_planet:moon=NaN"));assertEquals(10,HullPressureRules.dimension(java.util.List.of("around_planet:moon=10","around_planet:mars=9"),"around_planet:moon"));assertEquals(0,HullPressureRules.dimension(java.util.List.of(),"minecraft:overworld"));}
 @Test void usesNativeOverloadRampAndBreakMargin(){assertEquals(0,HullPressureRules.chance(10,10,1));assertEquals(.45,HullPressureRules.chance(10,1,1),1e-8);assertEquals(0,HullPressureRules.chance(9,30,1));assertFalse(HullPressureRules.canBreak(10,8));assertTrue(HullPressureRules.canBreak(10,5));}
}
