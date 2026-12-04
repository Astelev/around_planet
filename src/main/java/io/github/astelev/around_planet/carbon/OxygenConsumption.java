package io.github.astelev.around_planet.carbon;

/** Actual mB consumed in the last 20 game ticks, including discrete native drain bursts. */
public final class OxygenConsumption {
    private final long[] ticks=new long[20];
    private final int[] amounts=new int[20];
    public OxygenConsumption(){java.util.Arrays.fill(ticks,Long.MIN_VALUE);}
    public void record(long tick,int amount){
        if(amount<=0)return;
        int slot=Math.floorMod(tick,20);
        if(ticks[slot]!=tick){ticks[slot]=tick;amounts[slot]=0;}
        amounts[slot]=(int)Math.min(Integer.MAX_VALUE,(long)amounts[slot]+amount);
    }
    public int rate(long now){
        long total=0;
        for(int i=0;i<20;i++){long age=now-ticks[i];if(ticks[i]!=Long.MIN_VALUE&&age>=0&&age<20)total+=amounts[i];}
        return (int)Math.min(Integer.MAX_VALUE,total);
    }
}
