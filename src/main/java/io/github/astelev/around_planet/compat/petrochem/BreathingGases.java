package io.github.astelev.around_planet.compat.petrochem;

import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.*;
import net.neoforged.neoforge.fluids.FluidStack;

/** Optional registry-based integration: no Petrochem classes or mandatory dependency. */
public final class BreathingGases {
  private static final TagKey<Fluid> DEEP_OXYGEN =
      TagKey.create(Registries.FLUID, ResourceLocation.parse("create_submarine:oxygen"));

  public static Fluid fluid(String id) {
    var key = ResourceLocation.parse(id);
    return BuiltInRegistries.FLUID.containsKey(key)
        ? BuiltInRegistries.FLUID.get(key)
        : Fluids.EMPTY;
  }

  public static boolean installed() {
    return net.neoforged.fml.ModList.get() != null
        && net.neoforged.fml.ModList.get().isLoaded("petrochem");
  }

  public static boolean petrochem() {
    return installed()
        && fluid("petrochem:oxygen") != Fluids.EMPTY
        && fluid("petrochem:hydrogen") != Fluids.EMPTY
        && fluid("petrochem:air") != Fluids.EMPTY;
  }

  public static Fluid oxygen() {
    return petrochem() ? fluid("petrochem:oxygen") : fluid("create_submarine:oxygen");
  }

  public static Fluid hydrogen() {
    return petrochem()
        ? fluid("petrochem:hydrogen")
        : io.github.astelev.around_planet.fuel.CryogenicFluids.HYDROGEN_GAS.get();
  }

  public static Fluid air() {
    return petrochem() ? fluid("petrochem:air") : Fluids.EMPTY;
  }

  private static boolean same(Fluid f, String id) {
    var other = fluid(id);
    return other != Fluids.EMPTY && f.isSame(other);
  }

  public static boolean oxygen(FluidStack s) {
    return !s.isEmpty()
        && !air(s)
        && (same(s.getFluid(), "create_submarine:oxygen")
            || same(s.getFluid(), "petrochem:oxygen")
            || s.getFluid().is(DEEP_OXYGEN));
  }

  public static boolean hydrogen(FluidStack s) {
    return !s.isEmpty()
        && (s.getFluid()
                .isSame(io.github.astelev.around_planet.fuel.CryogenicFluids.HYDROGEN_GAS.get())
            || same(s.getFluid(), "petrochem:hydrogen"));
  }

  public static boolean air(FluidStack s) {
    return petrochem() && !s.isEmpty() && s.getFluid().isSame(air());
  }

  public static boolean breathable(FluidStack s) {
    return oxygen(s) || air(s);
  }

  public static FluidStack canonical(FluidStack s) {
    if (!petrochem() || s.isEmpty()) return s;
    var f = oxygen(s) ? oxygen() : hydrogen(s) ? hydrogen() : s.getFluid();
    return f == s.getFluid()
        ? s
        : new FluidStack(
            net.minecraft.core.registries.BuiltInRegistries.FLUID.wrapAsHolder(f),
            s.getAmount(),
            s.getComponentsPatch());
  }

  public static void migrate(net.neoforged.neoforge.fluids.capability.templates.FluidTank tank) {
    var next = canonical(tank.getFluid());
    if (next != tank.getFluid()) tank.setFluid(next);
  }

  private BreathingGases() {}
}
