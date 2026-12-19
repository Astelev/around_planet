package io.github.astelev.around_planet.carbon;

/** Shared immutable defaults also identify untouched configs from before chlorella. */
public final class PlantDefaults {
    public static final java.util.List<String> LEGACY = java.util.List.of("minecraft:wheat=1","minecraft:carrots=1","minecraft:potatoes=1","minecraft:beetroots=0.75","minecraft:melon_stem=0.75","minecraft:pumpkin_stem=0.75","minecraft:sugar_cane=0.75","minecraft:bamboo=0.5","minecraft:kelp=0.75","minecraft:kelp_plant=0.75","minecraft:seagrass=0.5","minecraft:vine=0.25","#minecraft:saplings=0.5","#minecraft:leaves=0.25","#minecraft:flowers=0.25");
    public static java.util.List<String> current(){var result=new java.util.ArrayList<>(LEGACY);result.add("around_planet:chlorella=2");return java.util.List.copyOf(result);}
    private PlantDefaults(){}
}
