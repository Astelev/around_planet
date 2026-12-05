package io.github.astelev.around_planet.carbon;

/** Actual mB consumed in the last completed game second; in-flight billing never changes its total. */
public final class OxygenConsumption {
    private final long[] seconds={Long.MIN_VALUE,Long.MIN_VALUE};
    private final int[] amounts=new int[2];
    public void record(long tick,int amount){
        if(amount<=0)return;
        long second=Math.floorDiv(tick,20);int slot=Math.floorMod(second,2);
        if(seconds[slot]!=second){seconds[slot]=second;amounts[slot]=0;}
        amounts[slot]=(int)Math.min(Integer.MAX_VALUE,(long)amounts[slot]+amount);
    }
    public int rate(long now){
        long completed=Math.floorDiv(now,20)-1;int slot=Math.floorMod(completed,2);
        return seconds[slot]==completed?amounts[slot]:0;
    }
}
