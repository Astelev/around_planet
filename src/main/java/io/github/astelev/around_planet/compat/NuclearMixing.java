package io.github.astelev.around_planet.compat;
public final class NuclearMixing {
 public static boolean enriches(net.minecraft.world.item.crafting.Recipe<?> recipe,net.minecraft.world.level.Level level){return recipe!=null&&recipe.getResultItem(level.registryAccess()).is(io.github.astelev.around_planet.nuclear.NuclearRegistry.ENRICHED.get());}
 public static boolean allowed(com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity mixer){return Math.abs(mixer.getSpeed())>=com.simibubi.create.infrastructure.config.AllConfigs.server().kinetics.maxRotationSpeed.get();}
 private NuclearMixing(){}
}
