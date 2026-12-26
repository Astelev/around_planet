package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.radiation.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class RadiationShieldGameTests {
  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "radiationRoomShield",
      timeoutTicks = 1200)
  public static void externalSourceShieldedAndInternalSourceUnchanged(GameTestHelper h) {
    var f = StationaryAirGameTests.room(h, 28672, true);
    var l = f.level();
    var outside = f.base().offset(-1, 2, 2);
    var inside = f.base().offset(3, 1, 2);
    var gauge = f.base().offset(1, 2, 1);
    var outerGauge = f.base().offset(-2, 2, 1);
    var support = outerGauge.east();
    l.setBlockAndUpdate(support, Blocks.IRON_BLOCK.defaultBlockState());
    l.setBlockAndUpdate(
        outerGauge,
        io.github.astelev.around_planet.gas.PressureTankRegistry.DOSIMETER
            .get()
            .defaultBlockState()
            .setValue(io.github.astelev.around_planet.gas.TankGaugeBlock.FACING, Direction.WEST));
    l.setBlockAndUpdate(
        gauge,
        io.github.astelev.around_planet.gas.PressureTankRegistry.DOSIMETER
            .get()
            .defaultBlockState()
            .setValue(io.github.astelev.around_planet.gas.TankGaugeBlock.FACING, Direction.EAST));
    l.setBlockAndUpdate(
        outside,
        io.github.astelev.around_planet.nuclear.NuclearRegistry.ROD.get().defaultBlockState());
    h.onEachTick(() -> RadiationSources.measure(l, f.inside(), 4));
    shielded(
        h,
        f,
        100,
        () -> {
          try {
            double value = RadiationSources.measure(l, f.inside(), 4);
            h.assertTrue(
                value > 0 && value < RadiationConfig.ROD.get() * .5,
                "External source was not reduced by pressure and hull");
            var meter =
                (io.github.astelev.around_planet.gas.TankGaugeBlockEntity) l.getBlockEntity(gauge);
            meter.sample();
            h.assertTrue(
                meter.valid && meter.reading < RadiationConfig.ROD.get() * .5,
                "Installed dosimeter did not read protected air on its front side");
            var outerMeter =
                (io.github.astelev.around_planet.gas.TankGaugeBlockEntity)
                    l.getBlockEntity(outerGauge);
            outerMeter.sample();
            h.assertTrue(
                outerMeter.reading >= RadiationConfig.ROD.get(),
                "Exterior dosimeter incorrectly sampled the protected room");
            l.removeBlock(outside, false);
            l.setBlockAndUpdate(
                inside,
                io.github.astelev.around_planet.nuclear.NuclearRegistry.ROD
                    .get()
                    .defaultBlockState());
            shielded(
                h,
                f,
                100,
                () -> {
                  try {
                    h.assertTrue(
                        RadiationSources.measure(l, f.inside(), 4) >= RadiationConfig.ROD.get(),
                        "Internal source was incorrectly shielded by its room");
                    l.removeBlock(f.base().offset(0, 2, 3), false);
                    try (var shield = RadiationShielding.sample(l, Vec3.atCenterOf(f.inside()))) {
                      h.assertTrue(
                          shield.transmission == 1, "Breached room kept pressure shielding");
                    }
                    h.succeed();
                  } finally {
                    l.removeBlock(outside, false);
                    l.removeBlock(outerGauge, false);
                    l.removeBlock(support, false);
                    f.clean();
                  }
                });
          } catch (Throwable failure) {
            l.removeBlock(outside, false);
            l.removeBlock(outerGauge, false);
            l.removeBlock(support, false);
            f.clean();
            throw failure;
          }
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "radiationMaterialShield",
      timeoutTicks = 1200)
  public static void glassIronAndAdditionalLayer(GameTestHelper h) {
    var f = StationaryAirGameTests.room(h, 30720, true);
    var l = f.level();
    int refresh = RadiationConfig.SHIELD_REFRESH.get();
    RadiationConfig.SHIELD_REFRESH.set(20);
    h.onEachTick(() -> RadiationSources.measure(l, f.inside(), 4));
    shielded(
        h,
        f,
        100,
        () -> {
          try {
            double iron;
            try (var scope = RadiationShielding.sample(l, Vec3.atCenterOf(f.inside()))) {
              iron = scope.transmission;
            }
            for (int x = 0; x <= 8; x++)
              for (int y = 0; y <= 4; y++)
                for (int z = 0; z <= 4; z++) {
                  var p = f.base().offset(x, y, z);
                  if (l.getBlockState(p).is(Blocks.IRON_BLOCK))
                    l.setBlockAndUpdate(p, Blocks.GLASS.defaultBlockState());
                }
            shielded(
                h,
                f,
                100,
                () -> {
                  try {
                    double glass;
                    try (var scope = RadiationShielding.sample(l, Vec3.atCenterOf(f.inside()))) {
                      glass = scope.transmission;
                    }
                    h.assertTrue(
                        iron < glass && glass <= .5,
                        "Dense hull did not shield more than glass: iron="
                            + iron
                            + " glass="
                            + glass);
                    for (int x = -1; x <= 5; x++)
                      for (int y = -1; y <= 5; y++)
                        for (int z = -1; z <= 5; z++)
                          if (x == -1 || x == 5 || y == -1 || y == 5 || z == -1 || z == 5)
                            l.setBlockAndUpdate(
                                f.base().offset(x, y, z), Blocks.IRON_BLOCK.defaultBlockState());
                    shielded(
                        h,
                        f,
                        100,
                        () -> {
                          try {
                            try (var scope =
                                RadiationShielding.sample(l, Vec3.atCenterOf(f.inside()))) {
                              h.assertTrue(
                                  scope.transmission < glass * .8,
                                  "Extra hull layer added no shielding");
                            }
                            h.succeed();
                          } finally {
                            RadiationConfig.SHIELD_REFRESH.set(refresh);
                            shellClean(f);
                            f.clean();
                          }
                        });
                  } catch (Throwable failure) {
                    RadiationConfig.SHIELD_REFRESH.set(refresh);
                    shellClean(f);
                    f.clean();
                    throw failure;
                  }
                });
          } catch (Throwable failure) {
            RadiationConfig.SHIELD_REFRESH.set(refresh);
            f.clean();
            throw failure;
          }
        });
  }

  private static void shielded(
      GameTestHelper h, StationaryAirGameTests.Fixture f, int delay, Runnable action) {
    StationaryAirGameTests.readyAir(
        h,
        f,
        delay,
        new Runnable() {
          public void run() {
            try (var scope = RadiationShielding.sample(f.level(), Vec3.atCenterOf(f.inside()))) {
              if (scope.transmission >= .5) {
                h.runAfterDelay(5, this);
                return;
              }
            }
            action.run();
          }
        });
  }

  private static void shellClean(StationaryAirGameTests.Fixture f) {
    for (int x = -1; x <= 5; x++)
      for (int y = -1; y <= 5; y++)
        for (int z = -1; z <= 5; z++)
          if (x == -1 || x == 5 || y == -1 || y == 5 || z == -1 || z == 5)
            f.level().removeBlock(f.base().offset(x, y, z), false);
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "radiationDepth",
      timeoutTicks = 400)
  public static void overburdenAndLiquidOptics(GameTestHelper h) {
    var l = h.getLevel();
    var p = h.absolutePos(new BlockPos(2, 2, 2));
    int refresh = RadiationConfig.SHIELD_REFRESH.get();
    RadiationConfig.SHIELD_REFRESH.set(20);
    h.onEachTick(() -> RadiationSources.measure(l, p, 4));
    h.runAfterDelay(
        30,
        () -> {
          double before = RadiationSources.measure(l, p, 4);
          for (int i = 1; i <= 32; i++)
            l.setBlockAndUpdate(p.above(i), Blocks.STONE.defaultBlockState());
          h.runAfterDelay(
              80,
              () -> {
                try {
                  double after = RadiationSources.measure(l, p, 4);
                  h.assertTrue(
                      after > 0 && after < before * .7,
                      "Overburden did not reduce background: " + before + " / " + after);
                  h.assertTrue(
                      ShieldingMaterials.optical(l, p, Blocks.WATER.defaultBlockState()) > 0,
                      "Liquid added no shielding");
                  h.succeed();
                } finally {
                  RadiationConfig.SHIELD_REFRESH.set(refresh);
                  for (int i = 1; i <= 32; i++) l.removeBlock(p.above(i), false);
                }
              });
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "radiationEarthRoom",
      timeoutTicks = 1200)
  public static void terrestrialPressurizedRoomAlsoShields(GameTestHelper h) {
    var f = StationaryAirGameTests.room(h, 32768, true, h.getLevel());
    h.onEachTick(() -> RadiationSources.measure(f.level(), f.inside(), 4));
    shielded(
        h,
        f,
        100,
        () -> {
          try {
            double inside = RadiationSources.measure(f.level(), f.inside(), 4);
            double outside = RadiationSources.measure(f.level(), f.base().offset(-3, 2, 2), 4);
            h.assertTrue(
                inside > 0 && inside < outside * .5,
                "Terrestrial supplied room did not shield: " + inside + " / " + outside);
            h.succeed();
          } finally {
            f.clean();
          }
        });
  }
}
