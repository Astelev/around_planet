package io.github.astelev.around_planet.turbopump;
/** One generator charge burns 2 mB hydrogen + 1 mB oxygen. Credit avoids rounding losses. */
public final class TurbopumpMath {
 public static final int RATE=1280, RPM=256;
 public record Plan(int moved,int mainBurn,int secondaryBurn,int credit){}
 public static Plan plan(int main,int secondary,int accepted,int credit,boolean hydrogen){
  int unit=hydrogen?200:100,mainCost=hydrogen?2:1,secondaryCost=hydrogen?1:2;
  credit=Math.clamp(credit,0,unit-1);int lo=0,hi=Math.min(RATE,Math.min(main,Math.max(0,accepted)));
  while(lo<hi){int n=(lo+hi+1)/2,charges=Math.max(0,(n-credit+unit-1)/unit);if(n+charges*mainCost<=main&&charges*secondaryCost<=secondary)lo=n;else hi=n-1;}
  int charges=Math.max(0,(lo-credit+unit-1)/unit);
  return new Plan(lo,charges*mainCost,charges*secondaryCost,credit+charges*unit-lo);
 }
 private TurbopumpMath(){}
}
