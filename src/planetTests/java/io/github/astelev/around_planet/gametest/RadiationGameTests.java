package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.radiation.*;
import io.github.astelev.around_planet.space.*;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class RadiationGameTests {
  private static net.neoforged.neoforge.common.util.FakePlayer player(ServerLevel l, String name) {
    return FakePlayerFactory.get(l, new com.mojang.authlib.GameProfile(UUID.randomUUID(), name));
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "radiationBackground",
      timeoutTicks = 120)
  public static void planetBackgroundAndCosmicCellCoordinates(GameTestHelper h) {
    var l = h.getLevel();
    var p = Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO));
    double earth = RadiationEnvironment.background(l, p);
    h.assertTrue(earth > 0, "Earth background absent");
    var mars = l.getServer().getLevel(MarsSurface.dimension());
    var moon = l.getServer().getLevel(MoonSurface.dimension());
    h.assertTrue(
        RadiationEnvironment.background(mars, p) > earth
            && RadiationEnvironment.background(moon, p) > earth,
        "Planet backgrounds absent");
    var data = SpaceOrbitData.get(l.getServer());
    var old = data.system();
    var system = old == null ? new CelestialSystem(20000, 1e9, 0, 2208) : old;
    data.system(system);
    var id = UUID.randomUUID();
    var cells = SpaceCells.get(l);
    var cell =
        new SpaceCells.Cell(
            id, 80, 20000000, 8000, 20000000, 0, 0, 0, java.util.List.of(UUID.randomUUID()));
    try {
      cells.add(l, cell);
      var at = new Vec3(cell.x(), cell.y(), cell.z());
      long now = l.getGameTime();
      data.navigate(
          id, new SpaceNavigation(new PlanetScale(131072).geometry(), SpaceFrame.IDENTITY));
      data.put(
          id,
          new SpaceTrajectory(
              CelestialSystem.EARTH, now, new SpaceState(SpaceVector.ZERO, SpaceVector.ZERO), 0));
      double protectedRate = RadiationEnvironment.background(l, at);
      data.put(
          id,
          new SpaceTrajectory(
              CelestialSystem.MARS, now, new SpaceState(SpaceVector.ZERO, SpaceVector.ZERO), 0));
      double marsRate = RadiationEnvironment.background(l, at);
      h.assertTrue(
          marsRate > protectedRate, "Physical cell coordinates replaced heliocentric coordinates");
      double
          near =
              RadiationEnvironment.solar(
                  system, new SpaceVector(system.earthDistance() * .5, 0, 0), now),
          far =
              RadiationEnvironment.solar(
                  system, new SpaceVector(system.earthDistance(), 0, 0), now);
      h.assertTrue(Math.abs(near / far - 4) < 1e-8, "Solar inverse square broken");
      h.succeed();
    } finally {
      cells.remove(l, cell);
      data.remove(id);
      data.system(old);
    }
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "radiationPlayer",
      timeoutTicks = 120)
  public static void accumulationSicknessFoodAndClonePersist(GameTestHelper h) {
    var p = player(h.getLevel(), "DoseTest");
    var key = net.minecraft.resources.ResourceLocation.parse("around_planet:test_radiation");
    try {
      p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
      p.setPos(h.absolutePos(new BlockPos(2, 2, 2)).getCenter());
      p.tickCount = 20;
      RadiationSources.register(key, (l, c, r) -> 4 * RadiationConfig.ACTIVITY_SCALE.get());
      PlayerRadiation.state(p, new RadiationDose(500, 1, 119));
      net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
          new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
      h.assertTrue(
          PlayerRadiation.state(p).dose() > 500 && PlayerRadiation.state(p).stage() == 2,
          "Dose did not select level II");
      h.assertTrue(
          p.hasEffect(RadiationEffects.SICKNESS)
              && p.getEffect(RadiationEffects.SICKNESS).getAmplifier() == 1,
          "Sickness effect missing");
      var copy = player(h.getLevel(), "DoseCopy");
      net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
          new net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone(copy, p, true));
      h.assertTrue(
          PlayerRadiation.state(copy).equals(PlayerRadiation.state(p)),
          "Clone lost accumulated dose");
      PlayerRadiation.dose(p, 240);
      for (var item : java.util.List.of(Items.MILK_BUCKET, Items.GOLDEN_APPLE))
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
            new net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish(
                p, new ItemStack(item), 32, ItemStack.EMPTY));
      h.assertTrue(
          PlayerRadiation.state(p).dose() < 200 && !p.hasEffect(RadiationEffects.SICKNESS),
          "Food did not remove dose/sickness");
      h.succeed();
    } finally {
      RadiationSources.unregister(key);
      p.removeEffect(RadiationEffects.SICKNESS);
    }
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "radiationMeter",
      timeoutTicks = 120)
  public static void placedAndHandheldDosimeter(GameTestHelper h) {
    var l = h.getLevel();
    var pos = h.absolutePos(new BlockPos(2, 2, 2));
    l.setBlockAndUpdate(
        pos,
        io.github.astelev.around_planet.gas.PressureTankRegistry.DOSIMETER
            .get()
            .defaultBlockState());
    var be = (io.github.astelev.around_planet.gas.TankGaugeBlockEntity) l.getBlockEntity(pos);
    be.sample();
    h.assertTrue(be.valid && be.reading > 0, "Dosimeter ignored ambient background");
    var p = player(l, "HandDose");
    PlayerRadiation.state(p, new RadiationDose(42, 0, 0));
    p.setItemInHand(
        InteractionHand.MAIN_HAND,
        new ItemStack(
            io.github.astelev.around_planet.gas.PressureTankRegistry.DOSIMETER_ITEM.get()));
    var event =
        new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem(
            p, InteractionHand.MAIN_HAND);
    net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
    h.assertTrue(
        event.isCanceled()
            && event.getCancellationResult().consumesAction()
            && PlayerRadiation.state(p).dose() == 42,
        "Handheld reading missing or changed dose");
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "radiationBed",
      timeoutTicks = 120)
  public static void localNightDoesNotWakePlayerDuringGlobalDay(GameTestHelper h) throws Throwable {
    var l = h.getLevel();
    var cfg = io.github.astelev.around_planet.PlanetConfig.DAY_LENGTH_MINUTES;
    double old = cfg.get();
    boolean enabled = io.github.astelev.around_planet.PlanetConfig.ENABLED.get();
    long time = l.getDayTime();
    var p = player(l, "LocalSleeper");
    try {
      io.github.astelev.around_planet.PlanetConfig.ENABLED.set(true);
      cfg.set(40d);
      l.setDayTime(12000);
      l.updateSkyBrightness();
      var bed =
          new BlockPos(io.github.astelev.around_planet.PlanetConfig.PLANET_SIZE.get() / 2, 200, 0);
      l.getChunkAt(bed);
      l.setBlockAndUpdate(bed.below(), Blocks.STONE.defaultBlockState());
      l.setBlockAndUpdate(bed.south().below(), Blocks.STONE.defaultBlockState());
      var foot =
          Blocks.RED_BED
              .defaultBlockState()
              .setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.SOUTH);
      l.setBlock(bed, foot, 2);
      l.setBlockAndUpdate(
          bed.south(),
          foot.setValue(
              net.minecraft.world.level.block.BedBlock.PART,
              net.minecraft.world.level.block.state.properties.BedPart.HEAD));
      p.setPos(bed.getX() + .5, 200, 0.5);
      p.startSleeping(bed);
      h.assertTrue(
          p.isSleeping() && l.getBlockState(bed).is(Blocks.RED_BED),
          "Fixture bed must survive occupancy");
      h.assertTrue(l.isDay(), "Fixture must be global daytime");
      h.assertTrue(PlanetDaylight.darken(l, bed.getX(), 0) >= 4, "Fixture must be local night");
      var tick =
          java.lang.invoke.MethodHandles.privateLookupIn(
                  net.minecraft.world.entity.player.Player.class,
                  java.lang.invoke.MethodHandles.lookup())
              .findSpecial(
                  net.minecraft.world.entity.player.Player.class,
                  "tick",
                  java.lang.invoke.MethodType.methodType(void.class),
                  net.minecraft.world.entity.player.Player.class);
      tick.invoke(p);
      h.assertTrue(
          p.isSleeping(),
          "Local night sleeper woke during global daytime: bed="
              + l.getBlockState(bed)
              + " health="
              + p.getHealth());
      p.stopSleepInBed(true, true);
      var wait =
          PlanetSpin.ticksUntilMorning(
              12000,
              bed.getX(),
              io.github.astelev.around_planet.PlanetConfig.PLANET_SIZE.get(),
              PlanetDaylight.periodSeconds());
      l.setDayTime(12000 + (long) Math.ceil(wait));
      h.assertTrue(
          PlanetDaylight.darken(l, bed.getX(), 0) < 4,
          "Sleeping did not target actual local morning");
      h.succeed();
    } finally {
      p.stopSleepInBed(true, true);
      l.removeBlock(
          new BlockPos(io.github.astelev.around_planet.PlanetConfig.PLANET_SIZE.get() / 2, 200, 0),
          false);
      l.removeBlock(
          new BlockPos(io.github.astelev.around_planet.PlanetConfig.PLANET_SIZE.get() / 2, 199, 0),
          false);
      var other =
          new BlockPos(io.github.astelev.around_planet.PlanetConfig.PLANET_SIZE.get() / 2, 200, 1);
      l.removeBlock(other, false);
      l.removeBlock(other.below(), false);
      l.setDayTime(time);
      cfg.set(old);
      io.github.astelev.around_planet.PlanetConfig.ENABLED.set(enabled);
      l.updateSkyBrightness();
    }
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "radiationSleepRecovery",
      timeoutTicks = 120)
  public static void completedSleepHealsOnlyAtLowExposure(GameTestHelper h) throws Exception {
    var l = h.getLevel();
    var p = player(l, "RecoverySleep");
    var key = net.minecraft.resources.ResourceLocation.parse("around_planet:test_sleep_source");
    var field = net.minecraft.network.Connection.class.getDeclaredField("channel");
    field.setAccessible(true);
    field.set(p.connection.getConnection(), new io.netty.channel.embedded.EmbeddedChannel());
    try {
      p.setPos(h.absolutePos(new BlockPos(2, 2, 2)).getCenter());
      l.addNewPlayer(p);
      p.startSleeping(p.blockPosition());
      PlayerRadiation.state(p, new RadiationDose(90, 0, 0));
      p.getPersistentData().putBoolean("AroundPlanetRadiationBed", true);
      net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
          new net.neoforged.neoforge.event.level.SleepFinishedTimeEvent(
              l, l.getDayTime() + 24000, l.getDayTime()));
      h.assertTrue(
          PlayerRadiation.state(p).dose() == 10, "Completed safe sleep did not reduce dose");
      PlayerRadiation.state(p, new RadiationDose(90, 0, 0));
      p.getPersistentData().putBoolean("AroundPlanetRadiationBed", false);
      net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
          new net.neoforged.neoforge.event.level.SleepFinishedTimeEvent(
              l, l.getDayTime() + 24000, l.getDayTime()));
      h.assertTrue(PlayerRadiation.state(p).dose() == 90, "Unsafe entry was forgotten");
      p.getPersistentData().putBoolean("AroundPlanetRadiationBed", true);
      RadiationSources.register(key, (level, c, r) -> 1e14);
      net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
          new net.neoforged.neoforge.event.level.SleepFinishedTimeEvent(
              l, l.getDayTime() + 24000, l.getDayTime()));
      h.assertTrue(PlayerRadiation.state(p).dose() == 90, "Sleep healed in high radiation");
      h.succeed();
    } finally {
      RadiationSources.unregister(key);
      p.stopSleepInBed(true, true);
      l.removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
    }
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "radiationFuelRod",
      timeoutTicks = 120)
  public static void unconnectedRodEmitsAndRemovalClearsActivity(GameTestHelper h) {
    var l = h.getLevel();
    var p = h.absolutePos(new BlockPos(2, 2, 2));
    double before = RadiationSources.measure(l, p, 4);
    l.setBlockAndUpdate(
        p, io.github.astelev.around_planet.nuclear.NuclearRegistry.ROD.get().defaultBlockState());
    try {
      var rod = (io.github.astelev.around_planet.nuclear.FuelRodBlockEntity) l.getBlockEntity(p);
      rod.onLoad();
      h.assertTrue(
          Math.abs(RadiationSources.measure(l, p, 4) - before - RadiationConfig.ROD.get()) < 1,
          "Unconnected rod emitted no radiation");
      l.removeBlock(p, false);
      h.assertTrue(
          Math.abs(RadiationSources.measure(l, p, 4) - before) < 1,
          "Removed rod still emitted radiation");
      h.succeed();
    } finally {
      l.removeBlock(p, false);
    }
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "coriumDeposit",
      timeoutTicks = 300)
  public static void coriumConnectedRadiusRemovalAndRangeLimit(GameTestHelper h) {
    var l = h.getLevel();
    var solid =
        net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
            net.minecraft.resources.ResourceLocation.parse("crowns:solid_corium"));
    h.assertTrue(
        !net.neoforged.fml.ModList.get().isLoaded("crowns") || solid != Blocks.AIR,
        "Crowns solid corium ID not found");
    if (solid == Blocks.AIR) {
      h.succeed();
      return;
    }
    var p = h.absolutePos(new BlockPos(2, 2, 2));
    var point = Vec3.atCenterOf(p.south(30));
    double before = RadiationSources.measure(l, p.south(30), 4);
    l.setBlockAndUpdate(p, solid.defaultBlockState());
    h.runAfterDelay(
        5,
        () -> {
          h.assertTrue(
              Math.abs(RadiationSources.measure(l, p.south(30), 4) - before) < 1,
              "Single block reached thirty blocks");
          for (int j = 1; j < 13; j++) l.setBlockAndUpdate(p.east(j), solid.defaultBlockState());
          h.runAfterDelay(
              5,
              () -> {
                try {
                  double near = CoriumRadiation.activity(l, point, 4);
                  h.assertTrue(
                      near > 0 && RadiationSources.measure(l, p.south(30), 4) > before,
                      "Combined corium deposit did not reach the dosimeter");
                  h.assertTrue(
                      CoriumRadiation.activity(l, Vec3.atCenterOf(p.south(51)), 4) == 0,
                      "Corium exceeded fifty-block range");
                  for (int j = 1; j < 13; j++) l.removeBlock(p.east(j), false);
                  h.runAfterDelay(
                      5,
                      () -> {
                        try {
                          h.assertTrue(
                              CoriumRadiation.activity(l, point, 4) == 0,
                              "Removed blocks retained combined range");
                          h.succeed();
                        } finally {
                          for (int j = 0; j < 13; j++) l.removeBlock(p.east(j), false);
                        }
                      });
                } catch (Throwable failure) {
                  for (int j = 0; j < 13; j++) l.removeBlock(p.east(j), false);
                  throw failure;
                }
              });
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "coriumSources",
      timeoutTicks = 120)
  public static void coriumFullSourcesAndRecoverySettings(GameTestHelper h) {
    var block =
        net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
            net.minecraft.resources.ResourceLocation.parse("crowns:corium"));
    h.assertTrue(
        !net.neoforged.fml.ModList.get().isLoaded("crowns") || block != Blocks.AIR,
        "Crowns molten corium ID not found");
    if (block != Blocks.AIR) {
      var full = block.defaultBlockState();
      h.assertTrue(CoriumRadiation.source(full), "Full molten corium not radioactive");
      h.assertTrue(
          !CoriumRadiation.source(
              full.setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 3)),
          "Flow duplicated radioactive mass");
    }
    h.assertTrue(
        Math.abs(RadiationConfig.DECAY.get() - .005) < 1e-9
            && Math.abs(RadiationConfig.SAFE_SLEEP.get() - .5) < 1e-9,
        "Recovery/safe-sleep migration changed stock balance");
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "coriumReload",
      timeoutTicks = 300)
  public static void coriumIndexSurvivesChunkReload(GameTestHelper h) {
    var l = h.getLevel();
    var solid =
        net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
            net.minecraft.resources.ResourceLocation.parse("crowns:solid_corium"));
    h.assertTrue(
        !net.neoforged.fml.ModList.get().isLoaded("crowns") || solid != Blocks.AIR,
        "Crowns solid corium ID not found");
    if (solid == Blocks.AIR) {
      h.succeed();
      return;
    }
    var p = h.absolutePos(new BlockPos(2, 2, 2));
    l.setBlockAndUpdate(p, solid.defaultBlockState());
    h.runAfterDelay(
        5,
        () -> {
          var chunk = l.getChunkAt(p);
          var center = Vec3.atCenterOf(p);
          try {
            h.assertTrue(
                CoriumRadiation.activity(l, center, 4) > 0, "Initial corium index missing");
            CoriumRadiation.unload(new net.neoforged.neoforge.event.level.ChunkEvent.Unload(chunk));
            h.assertTrue(
                CoriumRadiation.activity(l, center, 4) == 0, "Unloaded chunk kept its field");
            CoriumRadiation.load(
                new net.neoforged.neoforge.event.level.ChunkEvent.Load(chunk, false));
            h.runAfterDelay(
                20,
                () -> {
                  try {
                    h.assertTrue(
                        CoriumRadiation.activity(l, center, 4) > 0,
                        "Reloaded corium was not rediscovered");
                    h.succeed();
                  } finally {
                    l.removeBlock(p, false);
                  }
                });
          } catch (Throwable failure) {
            l.removeBlock(p, false);
            throw failure;
          }
        });
  }
}
