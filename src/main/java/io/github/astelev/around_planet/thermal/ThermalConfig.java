package io.github.astelev.around_planet.thermal;
import net.neoforged.neoforge.common.ModConfigSpec;
public final class ThermalConfig {
 public static final ModConfigSpec SPEC;
 public static final ModConfigSpec.DoubleValue FLOW,MAX_TEMPERATURE,HEAT_CAPACITY,EFFICIENCY,FE_PER_DEGREE,MAX_FE,ICE_CHANCE;
 public static final ModConfigSpec.IntValue NETWORK_LIMIT;
 static{var b=new ModConfigSpec.Builder();b.push("thermal");FLOW=b.comment("Maximum working-fluid flow per engine, kg/s.").defineInRange("maxMassFlow",10d,.001,10000);MAX_TEMPERATURE=b.comment("Temperature ceiling for conductor networks, C. Stock nine superheated burners reach 1500 C.").defineInRange("maxTemperature",1500d,23,100000);HEAT_CAPACITY=b.comment("Common effective heat capacity for arbitrary working liquids, J/(kg K).").defineInRange("specificHeat",4200d,1,100000);EFFICIENCY=b.comment("Heat-to-exhaust conversion efficiency. v=sqrt(2*cp*efficiency*(T-23C)).").defineInRange("exhaustEfficiency",.5,0,1);FE_PER_DEGREE=b.comment("Peltier generator FE/t per degree of difference, either polarity.").defineInRange("fePerDegree",.5,0,10000);MAX_FE=b.defineInRange("maxFePerTick",2000d,0,1000000);ICE_CHANCE=b.comment("Chance to consume a contacting ice block on a conductor/generator random tick when the temperature difference exceeds 30 C.").defineInRange("iceConsumptionChance",.125,0,1);NETWORK_LIMIT=b.comment("Maximum loaded conductors inspected per component. No chunk loads.").defineInRange("maxNetworkNodes",2048,16,16384);b.pop();SPEC=b.build();}
 private ThermalConfig(){}
}
