package io.github.astelev.around_planet.nuclear;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class NuclearDecayTest {
 @Test void globalAgeIsLinearAndCapped(){assertEquals(0,NuclearDecay.fraction(100,100,1000));assertEquals(.5,NuclearDecay.fraction(600,100,1000));assertEquals(1,NuclearDecay.fraction(1100,100,1000));assertEquals(1,NuclearDecay.fraction(5000,100,1000));}
 @Test void unloadingDoesNotResetAge(){long birth=200;assertEquals(.75,NuclearDecay.fraction(950,birth,1000));assertEquals(1,NuclearDecay.fraction(1300,birth,1000));}
 @Test void newAndMalformedAgesAreSafe(){assertEquals(0,NuclearDecay.fraction(50,-1,1000));assertEquals(0,NuclearDecay.fraction(50,100,1000));assertEquals(1,NuclearDecay.fraction(100,0,0));}
}
