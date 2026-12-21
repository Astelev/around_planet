package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.radiation.*;
import io.github.astelev.around_planet.space.*;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BedPart;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class OrbitalSleepGameTests {
  static ServerPlayer player(ServerLevel l, BlockPos bed, String name) throws Exception {
    var p =
        net.neoforged.neoforge.common.util.FakePlayerFactory.get(
            l, new com.mojang.authlib.GameProfile(UUID.randomUUID(), name));
    var field = net.minecraft.network.Connection.class.getDeclaredField("channel");
    field.setAccessible(true);
    field.set(p.connection.getConnection(), new io.netty.channel.embedded.EmbeddedChannel());
    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
    l.getChunkAt(bed);
    var foot = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
    l.setBlockAndUpdate(bed.below(), Blocks.STONE.defaultBlockState());
    l.setBlockAndUpdate(bed.south().below(), Blocks.STONE.defaultBlockState());
    l.setBlock(bed, foot, 2);
    l.setBlockAndUpdate(bed.south(), foot.setValue(BedBlock.PART, BedPart.HEAD));
    p.setPos(bed.getX() + .5, bed.getY(), bed.getZ() + .5);
    l.addNewPlayer(p);
    return p;
  }

  static void cleanup(ServerPlayer p, BlockPos bed) {
    var l = p.serverLevel();
    p.stopSleepInBed(true, true);
    l.removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
    l.removeBlock(bed, false);
    l.removeBlock(bed.south(), false);
    l.removeBlock(bed.below(), false);
    l.removeBlock(bed.south().below(), false);
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "orbitalNap",
      timeoutTicks = 200)
  public static void moonDaytimeNapUsesWarpRadiationAndCooldown(GameTestHelper h) throws Throwable {
    var l = h.getLevel().getServer().getLevel(MoonSurface.dimension());
    var bed = new BlockPos(1000, 260, 1000);
    var p = player(l, bed, "MoonNap");
    var data = SpaceOrbitData.get(l.getServer());
    var old = data.system();
    var key = net.minecraft.resources.ResourceLocation.parse("around_planet:nap_test");
    try {
      if (old == null) data.system(new CelestialSystem(20000, 1e9, 0, 2208));
      RadiationSources.register(key, (level, c, r) -> RadiationConfig.ACTIVITY_SCALE.get());
      PlayerRadiation.dose(p, 100);
      var spawn = p.getRespawnPosition();
      h.assertTrue(l.dimensionType().bedWorks(), "Lunar beds still explode");
      h.assertTrue(p.startSleepInBed(bed).right().isPresent(), "Lunar daytime sleep refused");
      h.assertTrue(OrbitalSleep.active(p), "Successful nap was not captured");
      h.assertTrue(java.util.Objects.equals(spawn, p.getRespawnPosition()), "Nap changed respawn");
      double exposure = PlayerRadiation.exposure(p);
      long before = data.system().clockTicks();
      long game = l.getServer().overworld().getGameTime();
      long duration =
          Math.round(PlanetDaylight.periodSeconds() * 20 * RadiationConfig.SLEEP_FRACTION.get());
      var tick =
          java.lang.invoke.MethodHandles.privateLookupIn(
                  net.minecraft.world.entity.player.Player.class,
                  java.lang.invoke.MethodHandles.lookup())
              .findSpecial(
                  net.minecraft.world.entity.player.Player.class,
                  "tick",
                  java.lang.invoke.MethodType.methodType(void.class),
                  net.minecraft.world.entity.player.Player.class);
      for (int i = 0; i < 100; i++) tick.invoke(p);
      h.assertTrue(p.isSleepingLongEnough(), "Daytime continuation woke lunar sleeper");
      double dose = PlayerRadiation.state(p).dose();
      h.runAfterDelay(
          3,
          () -> {
            try {
              h.assertTrue(!p.isSleeping(), "Completed nap did not wake player");
              h.assertTrue(
                  data.system().clockTicks() - before == duration,
                  "Nap did not use configured Earth-day fraction");
              h.assertTrue(
                  l.getServer().overworld().getGameTime() - game < 10,
                  "Nap advanced simulation ticks");
              double expected =
                  dose
                      + RadiationDose.sleepDelta(
                          100, exposure, RadiationConfig.DECAY.get(), duration);
              h.assertTrue(
                  Math.abs(PlayerRadiation.state(p).dose() - expected) < 1,
                  "Unsafe nap dose incorrect");
              h.assertTrue(OrbitalSleep.remainingCooldown(p) > 2300, "Cooldown missing");
              h.assertTrue(
                  p.startSleepInBed(bed).left().isPresent(), "Cooldown did not block repeat sleep");
              h.succeed();
            } finally {
              RadiationSources.unregister(key);
              cleanup(p, bed);
              data.system(old);
            }
          });
    } catch (Throwable failure) {
      RadiationSources.unregister(key);
      cleanup(p, bed);
      data.system(old);
      throw failure;
    }
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "orbitalCancel",
      timeoutTicks = 120)
  public static void marsCancelledNapDoesNotWarpOrHeal(GameTestHelper h) throws Exception {
    var l = h.getLevel().getServer().getLevel(MarsSurface.dimension());
    var bed = new BlockPos(1000, 260, 1000);
    var p = player(l, bed, "MarsCancel");
    try {
      PlayerRadiation.dose(p, 300);
      h.assertTrue(l.dimensionType().bedWorks(), "Martian beds still explode");
      p.setPos(bed.getX() + 20, bed.getY(), bed.getZ());
      h.assertTrue(
          p.startSleepInBed(bed).left().orElse(null)
              == net.minecraft.world.entity.player.Player.BedSleepingProblem.TOO_FAR_AWAY,
          "Special nap bypassed reach");
      p.setPos(bed.getX() + .5, bed.getY(), bed.getZ() + .5);
      h.assertTrue(p.startSleepInBed(bed).right().isPresent(), "Mars nap refused");
      p.stopSleepInBed(true, true);
      h.assertTrue(OrbitalSleep.finish(l).isEmpty(), "Cancelled sleep advanced orbit");
      h.assertTrue(
          PlayerRadiation.state(p).dose() == 300 && OrbitalSleep.remainingCooldown(p) == 0,
          "Cancelled sleep healed or started cooldown");
      h.succeed();
    } finally {
      cleanup(p, bed);
    }
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "napAtmosphere",
      timeoutTicks = 120)
  public static void atmosphereTruncatesNapAndChargesOnlyActualTime(GameTestHelper h)
      throws Exception {
    var l = h.getLevel().getServer().getLevel(MarsSurface.dimension());
    var bed = new BlockPos(1000, 260, 1000);
    var p = player(l, bed, "LimitedNap");
    var data = SpaceOrbitData.get(l.getServer());
    var old = data.system();
    var id = UUID.randomUUID();
    long day = l.getServer().overworld().getDayTime();
    try {
      var planet = new PlanetScale(131072).geometry();
      if (old == null) data.system(new CelestialSystem(planet.radius(), 1e9, 0, 2208));
      double top =
          Math.max(
              io.github.astelev.around_planet.PlanetConfig.ATMOSPHERE_TOP.get(),
              Math.min(
                      io.github.astelev.around_planet.PlanetConfig.SPACE_ENTRY.get() - 32,
                      io.github.astelev.around_planet.PlanetConfig.ATMOSPHERE_BOTTOM.get())
                  + 512);
      long now = l.getGameTime();
      var path =
          new SpaceTrajectory(
              CelestialSystem.EARTH,
              now,
              new SpaceState(
                  new SpaceVector(planet.radius() + top + 1000, 0, 0), new SpaceVector(-100, 0, 0)),
              0);
      data.put(id, path);
      data.navigate(id, new SpaceNavigation(planet, SpaceFrame.IDENTITY));
      PlayerRadiation.dose(p, 100);
      h.assertTrue(p.startSleepInBed(bed).right().isPresent(), "Limited nap refused");
      double exposure = PlayerRadiation.exposure(p);
      long before = data.system().clockTicks();
      h.assertTrue(OrbitalSleep.finish(l).isPresent(), "Nap completion absent");
      long actual = data.system().clockTicks() - before;
      h.assertTrue(actual > 0 && actual <= 200, "Nap skipped atmosphere entry");
      h.assertTrue(
          data.sample(id, now).position().length() >= planet.radius() + top - 1e-6,
          "Warp entered atmosphere");
      double expected =
          100 + RadiationDose.sleepDelta(100, exposure, RadiationConfig.DECAY.get(), actual);
      h.assertTrue(
          Math.abs(PlayerRadiation.state(p).dose() - expected) < 1e-7,
          "Truncated nap charged full requested duration");
      h.succeed();
    } finally {
      cleanup(p, bed);
      data.remove(id);
      data.system(old);
      l.getServer().overworld().setDayTime(day);
    }
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "napZeroWarp",
      timeoutTicks = 120)
  public static void orbitalCellNapAtEntryCannotHealOrStartCooldown(GameTestHelper h)
      throws Exception {
    var l = h.getLevel();
    var data = SpaceOrbitData.get(l.getServer());
    var old = data.system();
    var id = UUID.randomUUID();
    var cells = SpaceCells.get(l);
    var cell =
        new SpaceCells.Cell(
            id, 79, 20000000, 8000, 20000000, 0, 0, 0, java.util.List.of(UUID.randomUUID()));
    var bed = h.absolutePos(new BlockPos(2, 2, 2));
    ServerPlayer p = null;
    try {
      var planet = new PlanetScale(131072).geometry();
      if (old == null) data.system(new CelestialSystem(planet.radius(), 1e9, 0, 2208));
      double top =
          Math.max(
              io.github.astelev.around_planet.PlanetConfig.ATMOSPHERE_TOP.get(),
              Math.min(
                      io.github.astelev.around_planet.PlanetConfig.SPACE_ENTRY.get() - 32,
                      io.github.astelev.around_planet.PlanetConfig.ATMOSPHERE_BOTTOM.get())
                  + 512);
      cells.add(l, cell);
      data.put(
          id,
          new SpaceTrajectory(
              CelestialSystem.EARTH,
              l.getGameTime(),
              new SpaceState(
                  new SpaceVector(planet.radius() + top, 0, 0), new SpaceVector(-100, 0, 0)),
              0));
      data.navigate(id, new SpaceNavigation(planet, SpaceFrame.IDENTITY));
      p = player(l, bed, "ZeroWarpNap");
      p.setPos(cell.x(), cell.y(), cell.z());
      PlayerRadiation.dose(p, 100);
      h.assertTrue(OrbitalSleep.location(p), "Real orbital cell not recognized");
      p.startSleeping(BlockPos.containing(cell.x(), cell.y(), cell.z()));
      OrbitalSleep.started(p);
      h.assertTrue(OrbitalSleep.active(p), "Orbital nap not captured");
      long before = data.system().clockTicks();
      h.assertTrue(OrbitalSleep.finish(l).isPresent(), "Orbital completion absent");
      h.assertTrue(data.system().clockTicks() == before, "Entry boundary allowed warp");
      h.assertTrue(
          PlayerRadiation.state(p).dose() == 100 && OrbitalSleep.remainingCooldown(p) == 0,
          "Zero-time nap healed or started cooldown");
      p.stopSleepInBed(true, true);
      data.put(
          id,
          new SpaceTrajectory(
              CelestialSystem.EARTH,
              l.getGameTime(),
              new SpaceState(
                  new SpaceVector(planet.radius() + top + 10000, 0, 0), SpaceVector.ZERO),
              0));
      p.startSleeping(BlockPos.containing(cell.x(), cell.y(), cell.z()));
      OrbitalSleep.started(p);
      h.assertTrue(
          PlayerRadiation.exposure(p) < RadiationConfig.SAFE_SLEEP.get(),
          "Safe orbital fixture is unsafe");
      OrbitalSleep.finish(l);
      h.assertTrue(
          PlayerRadiation.state(p).dose() == 20 && OrbitalSleep.remainingCooldown(p) > 0,
          "Completed safe orbital nap did not heal or start cooldown");
      p.stopSleepInBed(true, true);
      p.startSleeping(BlockPos.containing(cell.x(), cell.y(), cell.z()));
      OrbitalSleep.started(p);
      data.reenter(id, data.sample(id, l.getGameTime()).position(), l.getGameTime());
      h.assertTrue(
          OrbitalSleep.enteringAtmosphere(p), "Active atmospheric transfer not recognized");
      before = data.system().clockTicks();
      OrbitalSleep.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
      h.assertTrue(
          !p.isSleeping() && !OrbitalSleep.active(p),
          "Reentry during falling asleep did not wake player");
      h.assertTrue(data.system().clockTicks() == before, "Interrupted entry nap warped time");
      h.succeed();
    } finally {
      if (p != null) cleanup(p, bed);
      cells.remove(l, cell);
      data.remove(id);
      data.system(old);
    }
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "napConfig",
      timeoutTicks = 120)
  public static void defaultsMigrateOnceWithoutOverwritingCustomValues(GameTestHelper h) {
    var c = com.electronwill.nightconfig.core.CommentedConfig.inMemory();
    c.set("moonBackground", .15);
    c.set("marsBackground", .5);
    c.set("spaceBackgroundAtEarth", 1d);
    c.set("earthMagneticMultiplier", .05);
    c.set("naturalRecoveryCoefficient", .001);
    c.set("safeSleepExposure", .1);
    c.set("sicknessThreshold", 100d);
    RadiationConfigMigration.migrate(c);
    h.assertTrue(
        ((Number) c.get("moonBackground")).doubleValue() == .5
            && ((Number) c.get("marsBackground")).doubleValue() == 1.1
            && ((Number) c.get("naturalRecoveryCoefficient")).doubleValue() == .005
            && ((Number) c.get("sicknessThreshold")).doubleValue() == 200,
        "Stock profile not migrated");
    c.set("marsBackground", .5);
    RadiationConfigMigration.migrate(c);
    h.assertTrue(((Number) c.get("marsBackground")).doubleValue() == .5, "Migration ran twice");
    var custom = com.electronwill.nightconfig.core.CommentedConfig.inMemory();
    custom.set("marsBackground", 2.7);
    custom.set("sicknessThreshold", 350d);
    custom.set("naturalRecoveryCoefficient", .007);
    RadiationConfigMigration.migrate(custom);
    h.assertTrue(
        ((Number) custom.get("marsBackground")).doubleValue() == 2.7
            && ((Number) custom.get("sicknessThreshold")).doubleValue() == 350
            && ((Number) custom.get("naturalRecoveryCoefficient")).doubleValue() == .007,
        "Custom profile overwritten");
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "radiationDamage",
      timeoutTicks = 120)
  public static void highDoseDamagesAndFoodDropsLevelImmediately(GameTestHelper h)
      throws Exception {
    var p =
        new net.neoforged.neoforge.common.util.FakePlayer(
            h.getLevel(), new com.mojang.authlib.GameProfile(UUID.randomUUID(), "DoseDamage")) {
          @Override
          public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
            return false;
          }
        };
    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
    p.setPos(h.absolutePos(new BlockPos(2, 2, 2)).getCenter());
    p.setHealth(20);
    // FakePlayer never runs ServerPlayer.tick, so its normal 60-tick spawn immunity never expires.
    var immunity = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
    immunity.setAccessible(true);
    immunity.setInt(p, 0);
    PlayerRadiation.dose(p, 1600);
    p.tickCount = 20;
    PlayerRadiation.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
    h.assertTrue(
        p.getHealth() < 20,
        "High dose dealt no damage: dose="
            + PlayerRadiation.state(p).dose()
            + ", health="
            + p.getHealth());
    PlayerRadiation.recover(p, 1200);
    h.assertTrue(
        PlayerRadiation.state(p).stage() == 1
            && p.getEffect(RadiationEffects.SICKNESS).getAmplifier() == 0,
        "Recovery retained high sickness level");
    p.removeEffect(RadiationEffects.SICKNESS);
    h.succeed();
  }
}
