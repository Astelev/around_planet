package io.github.astelev.around_planet.turbopump;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class TurbopumpMathTest {
 @Test void noFuelOrClosedOutletCannotBurn(){assertEquals(0,TurbopumpMath.plan(4000,0,1280,0,true).moved());assertEquals(new TurbopumpMath.Plan(0,0,0,0),TurbopumpMath.plan(4000,1000,0,0,true));}
 @Test void tenTimesNormalPumpAt256Rpm(){assertEquals(1280,TurbopumpMath.plan(4000,1000,10000,0,true).moved());assertEquals(128*10,TurbopumpMath.RATE);}
 @Test void fractionalTransfersPayExactlyAndPersistCredit(){for(boolean h:new boolean[]{true,false}){int main=100000,aux=10000,credit=0,total=0,burnMain=0,burnAux=0;for(int i=0;i<1000;i++){var p=TurbopumpMath.plan(main,aux,1,credit,h);assertEquals(1,p.moved());main-=p.moved()+p.mainBurn();aux-=p.secondaryBurn();total+=p.moved();burnMain+=p.mainBurn();burnAux+=p.secondaryBurn();credit=p.credit();}assertEquals(h?10:10,burnMain);assertEquals(h?5:20,burnAux);assertEquals(1000,total);assertEquals(0,credit);}}
 @Test void scarceMainCannotBeTransferredAndBurnedTwice(){for(int m=0;m<200;m++)for(int a=0;a<8;a++){var p=TurbopumpMath.plan(m,a,1280,0,true);assertTrue(p.moved()+p.mainBurn()<=m);assertTrue(p.secondaryBurn()<=a);assertTrue(p.credit()>=0&&p.credit()<200);}}
}
