package io.github.astelev.around_planet.carbon;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PhotosynthesisMathTest {
    @Test void noonAndNightHaveDifferentSkyIllumination(){assertEquals(0,PhotosynthesisMath.skyDarken(1));assertEquals(11,PhotosynthesisMath.skyDarken(-1));assertEquals(5,PhotosynthesisMath.skyDarken(0));}
    @Test void darknessChangesMonotonicallyAcrossTheHorizon(){int previous=11;for(int i=-100;i<=100;i++){int current=PhotosynthesisMath.skyDarken(i/100.0);assertTrue(current<=previous);assertTrue(current>=0&&current<=11);previous=current;}}
}
