package io.github.astelev.around_planet.nuclear;
public final class NuclearDecay {
 public static long age(long now,long born){return born<0?0:Math.max(0,now-born);}
 public static double fraction(long now,long born,long lifetime){return Math.clamp(age(now,born)/(double)Math.max(1,lifetime),0,1);}
 public static long now(net.minecraft.world.level.Level level){return level.getServer()==null?level.getGameTime():level.getServer().overworld().getGameTime();}
 private NuclearDecay(){}
}
