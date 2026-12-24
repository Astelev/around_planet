package io.github.astelev.around_planet.radio;
import net.neoforged.neoforge.common.ModConfigSpec;
public final class RadioConfig {
 public static final ModConfigSpec SPEC;
 public static final ModConfigSpec.IntValue LOCAL_RADIUS,MAX_RANGE,DEFAULT_RANGE,CHANNELS;
 static{var b=new ModConfigSpec.Builder();b.push("radioRelay");LOCAL_RADIUS=b.comment("Radius around a loaded relay that covers ordinary Create links on its selected frequencies.").defineInRange("localRadius",64,1,1024);MAX_RANGE=b.defineInRange("maximumRange",131072,1,2000000);DEFAULT_RANGE=b.defineInRange("defaultRange",131072,0,2000000);CHANNELS=b.comment("Maximum frequency pairs per relay; the UI has sixteen pairs.").defineInRange("frequencyPairs",16,1,16);b.pop();SPEC=b.build();}
 public static int initialRange(){return Math.min(MAX_RANGE.get(),DEFAULT_RANGE.get());}
 private RadioConfig(){}
}
