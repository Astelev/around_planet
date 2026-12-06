package io.github.astelev.around_planet.lifesupport;
/** Config parsing and Deep Seas-compatible pressure/crack arithmetic, independent of Minecraft. */
public final class HullPressureRules {
 public static boolean valid(Object value){if(!(value instanceof String text))return false;int n=text.indexOf('=');if(n<=0||!text.substring(0,n).trim().matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))return false;try{int depth=Integer.parseInt(text.substring(n+1).trim());return depth>=0&&depth<=100000;}catch(NumberFormatException e){return false;}}
 public static int dimension(java.util.List<? extends String> list,String dimension){for(var text:list){int n=text.indexOf('=');if(n>0&&text.substring(0,n).trim().equals(dimension))return Integer.parseInt(text.substring(n+1).trim());}return 0;}
 public static double chance(int depth,int limit,double base){return depth<=limit?0:base*Math.min(3,(depth-limit)/20.0);}
 public static boolean canBreak(int depth,int limit){return depth-limit>=5;}
 private HullPressureRules(){}
}
