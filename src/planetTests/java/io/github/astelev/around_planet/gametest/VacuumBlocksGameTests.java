package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.lifesupport.*;
import io.github.astelev.around_planet.moon.MoonRegistry;
import io.github.astelev.around_planet.space.MoonSurface;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class VacuumBlocksGameTests {
  private static boolean sourcePair(
      net.minecraft.server.level.ServerLevel level, BlockPos pos, boolean lava) {
    var block = lava ? Blocks.LAVA : Blocks.WATER;
    for (int dx = -2; dx <= 2; dx++)
      for (int dz = -1; dz <= 1; dz++) {
        level.setBlockAndUpdate(pos.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(
            pos.offset(dx, 0, dz),
            (Math.abs(dx) == 2 || Math.abs(dz) == 1 ? Blocks.STONE : Blocks.AIR)
                .defaultBlockState());
        level.removeBlock(pos.offset(dx, 1, dz), false);
      }
    level.setBlockAndUpdate(pos.west(), block.defaultBlockState());
    level.setBlockAndUpdate(pos.east(), block.defaultBlockState());
    level.setBlockAndUpdate(pos, block.defaultBlockState().setValue(LiquidBlock.LEVEL, 1));
    var flowing =
        lava
            ? net.minecraft.world.level.material.Fluids.FLOWING_LAVA
            : net.minecraft.world.level.material.Fluids.FLOWING_WATER;
    flowing.tick(level, pos, level.getFluidState(pos));
    boolean source = level.getFluidState(pos).isSource();
    for (int dx = -2; dx <= 2; dx++)
      for (int dz = -1; dz <= 1; dz++) {
        level.removeBlock(pos.offset(dx, 0, dz), false);
        level.removeBlock(pos.offset(dx, -1, dz), false);
      }
    return source;
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "finiteWater",
      timeoutTicks = 120)
  public static void nativeWaterConversionIsLocalAndIndependentOfBreathingAndGlobalRule(
      GameTestHelper h) {
    var earth = h.getLevel();
    var moon = earth.getServer().getLevel(MoonSurface.dimension());
    var ground = h.absolutePos(new BlockPos(2, 3, 2));
    var lunar = new BlockPos(912, 300, 912);
    moon.getChunkAt(lunar);
    var dimensions = PlanetConfig.FINITE_WATER_DIMENSIONS.get();
    boolean space = PlanetConfig.FINITE_WATER_SPACE.get(), vacuum = PlanetConfig.VACUUM.get();
    int entry = PlanetConfig.SPACE_ENTRY.get();
    var waterRule =
        earth
            .getGameRules()
            .getRule(net.minecraft.world.level.GameRules.RULE_WATER_SOURCE_CONVERSION);
    var lavaRule =
        earth
            .getGameRules()
            .getRule(net.minecraft.world.level.GameRules.RULE_LAVA_SOURCE_CONVERSION);
    boolean oldWater = waterRule.get(), oldLava = lavaRule.get();
    try {
      waterRule.set(true, earth.getServer());
      lavaRule.set(true, earth.getServer());
      PlanetConfig.FINITE_WATER_DIMENSIONS.set(List.of("around_planet:moon"));
      PlanetConfig.FINITE_WATER_SPACE.set(true);
      PlanetConfig.VACUUM.set(false);
      h.assertTrue(sourcePair(earth, ground, false), "Earth water stopped renewing");
      h.assertTrue(
          !sourcePair(moon, lunar, false), "Lunar water renewed when breathing was disabled");
      h.assertTrue(
          sourcePair(moon, lunar, true), "Local water restriction changed lava conversion");
      PlanetConfig.SPACE_ENTRY.set(ground.getY() - 1);
      h.assertTrue(!sourcePair(earth, ground, false), "Water renewed above space entry");
      PlanetConfig.FINITE_WATER_SPACE.set(false);
      h.assertTrue(
          sourcePair(earth, ground, false),
          "Space restriction toggle did not restore vanilla rule");
      PlanetConfig.SPACE_ENTRY.set(entry);
      PlanetConfig.FINITE_WATER_DIMENSIONS.set(List.of("minecraft:overworld"));
      h.assertTrue(
          !sourcePair(earth, ground, false), "Configured dimension restriction was ignored");
      PlanetConfig.FINITE_WATER_DIMENSIONS.set(List.of());
      h.assertTrue(sourcePair(moon, lunar, false), "Removed dimension remained restricted");
      waterRule.set(false, earth.getServer());
      h.assertTrue(
          !sourcePair(earth, ground, false),
          "Local rule overrode globally disabled source conversion");
      h.succeed();
    } finally {
      PlanetConfig.FINITE_WATER_DIMENSIONS.set(dimensions);
      PlanetConfig.FINITE_WATER_SPACE.set(space);
      PlanetConfig.VACUUM.set(vacuum);
      PlanetConfig.SPACE_ENTRY.set(entry);
      waterRule.set(oldWater, earth.getServer());
      lavaRule.set(oldLava, earth.getServer());
    }
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "vacuumLoadedWater",
      timeoutTicks = 160)
  public static void savedWaterIsEnrolledOnChunkLoadWithoutPlacingItAgain(GameTestHelper h) {
    var level = h.getLevel().getServer().getLevel(MoonSurface.dimension());
    var pos = new BlockPos(880, 300, 880);
    var chunk = level.getChunkAt(pos);
    level.setChunkForced(chunk.getPos().x, chunk.getPos().z, true);
    for (var side : net.minecraft.core.Direction.values())
      level.setBlockAndUpdate(pos.relative(side), Blocks.IRON_BLOCK.defaultBlockState());
    var section = chunk.getSection(chunk.getSectionIndex(pos.getY()));
    // Equivalent stored contents: bypass placement hooks deliberately, retaining section counters.
    section.setBlockState(
        pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, Blocks.WATER.defaultBlockState());
    VacuumWaterTicker.load(new net.neoforged.neoforge.event.level.ChunkEvent.Load(chunk, false));
    boolean old = PlanetConfig.VACUUM_WATER.get();
    try {
      PlanetConfig.VACUUM_WATER.set(false);
      h.assertTrue(
          !VacuumWater.expose(level, pos, level.getBlockState(pos))
              && level.getBlockState(pos).is(Blocks.WATER),
          "Disabled water rule still converted water");
    } finally {
      PlanetConfig.VACUUM_WATER.set(old);
    }
    h.runAfterDelay(
        100,
        () -> {
          try {
            h.assertTrue(
                !level.getBlockState(pos).is(Blocks.WATER),
                "Loaded water survived vacuum without another placement");
            int loaded = level.getChunkSource().getLoadedChunksCount();
            VacuumWaterTicker.check(level);
            h.assertTrue(
                level.getChunkSource().getLoadedChunksCount() == loaded,
                "Water checker loaded more chunks");
            h.succeed();
          } finally {
            level.removeBlock(pos, false);
            for (var side : net.minecraft.core.Direction.values())
              level.removeBlock(pos.relative(side), false);
            level.setChunkForced(chunk.getPos().x, chunk.getPos().z, false);
          }
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "vacuumBlocks",
      timeoutTicks = 100)
  public static void aeroEngineDoesNotExposeStaleCombustionPowerInVacuum(GameTestHelper h) {
    if (!net.neoforged.fml.ModList.get().isLoaded("aeroengineering")) {
      h.succeed();
      return;
    }
    var moon = h.getLevel().getServer().getLevel(MoonSurface.dimension());
    var pos = new BlockPos(728, 300, 720);
    moon.getChunkAt(pos);
    var block =
        net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
            net.minecraft.resources.ResourceLocation.parse("aeroengineering:engine_combustor"));
    moon.setBlockAndUpdate(pos, block.defaultBlockState());
    var be = moon.getBlockEntity(pos);
    boolean old = PlanetConfig.VACUUM.get();
    try {
      var strength = be.getClass().getDeclaredField("redstoneStrength");
      strength.setAccessible(true);
      strength.setInt(be, 15);
      var getter = be.getClass().getMethod("getRedstoneStrength");
      PlanetConfig.VACUUM.set(true);
      h.assertTrue((int) getter.invoke(be) == 0, "Gearbox could read stale combustion power");
      PlanetConfig.VACUUM.set(false);
      h.assertTrue((int) getter.invoke(be) == 15, "Atmosphere did not restore combustion command");
      h.succeed();
    } catch (ReflectiveOperationException ex) {
      throw new AssertionError(ex);
    } finally {
      PlanetConfig.VACUUM.set(old);
      moon.removeBlock(pos, false);
    }
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "vacuumBlocks",
      timeoutTicks = 100)
  public static void realBucketPlacementUsesServerRngAndPreservesNormalDimensions(
      GameTestHelper h) {
    var moon = h.getLevel().getServer().getLevel(MoonSurface.dimension());
    var pos = new BlockPos(720, 300, 720);
    moon.getChunkAt(pos);
    int frozen = 0, evaporated = 0;
    for (int i = 0; i < 100; i++) {
      moon.removeBlock(pos, false);
      long seed = 91823 + i;
      boolean ice = net.minecraft.util.RandomSource.create(seed).nextInt(5) == 0;
      moon.random.setSeed(seed);
      h.assertTrue(
          ((BucketItem) Items.WATER_BUCKET)
              .emptyContents(null, moon, pos, null, new ItemStack(Items.WATER_BUCKET)),
          "Bucket was not consumed");
      h.assertTrue(
          moon.getBlockState(pos).is(ice ? Blocks.ICE : Blocks.AIR),
          "Bucket RNG or vacuum placement differs at " + i);
      if (ice) frozen++;
      else evaporated++;
    }
    moon.removeBlock(pos, false);
    h.assertTrue(frozen > 0 && evaporated > frozen, "Both vacuum outcomes were not exercised");
    var flowing = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 3);
    moon.setBlock(pos, flowing, 2);
    h.assertTrue(
        !VacuumWaterTicker.sourceWater(flowing)
            && !VacuumWater.expose(moon, pos, flowing)
            && moon.getBlockState(pos) == flowing,
        "Flowing water was converted instead of left to vanilla drainage");
    moon.removeBlock(pos, false);
    var ground = h.absolutePos(new BlockPos(1, 3, 1));
    ((BucketItem) Items.WATER_BUCKET)
        .emptyContents(null, h.getLevel(), ground, null, new ItemStack(Items.WATER_BUCKET));
    h.assertTrue(h.getLevel().getBlockState(ground).is(Blocks.WATER), "Ground water changed");
    h.getLevel().removeBlock(ground, false);
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "vacuumBlocks",
      timeoutTicks = 100)
  public static void realFurnaceTickerPausesFuelAndCookingThenResumes(GameTestHelper h) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(1, 3, 1));
    level.setBlockAndUpdate(
        pos, Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
    var furnace = (AbstractFurnaceBlockEntity) level.getBlockEntity(pos);
    furnace.setItem(0, new ItemStack(Items.RAW_IRON));
    furnace.setItem(1, new ItemStack(Items.COAL));
    var old = PlanetConfig.SPACE_ENTRY.get();
    try {
      var field = LevelChunk.class.getDeclaredField("tickersInLevel");
      field.setAccessible(true);
      var ticker = (TickingBlockEntity) ((Map<?, ?>) field.get(level.getChunkAt(pos))).get(pos);
      h.assertTrue(ticker != null, "Real furnace ticker missing");
      PlanetConfig.SPACE_ENTRY.set(pos.getY() - 1);
      for (int i = 0; i < 40; i++) ticker.tick();
      h.assertTrue(
          furnace.getItem(0).is(Items.RAW_IRON)
              && furnace.getItem(1).getCount() == 1
              && furnace.getItem(2).isEmpty(),
          "Vacuum furnace consumed fuel or produced output");
      h.assertTrue(
          !level.getBlockState(pos).getValue(BlockStateProperties.LIT),
          "Vacuum furnace stayed lit");
      PlanetConfig.SPACE_ENTRY.set(old);
      for (int i = 0; i < 220; i++) ticker.tick();
      h.assertTrue(
          furnace.getItem(2).is(Items.IRON_INGOT),
          "Furnace did not resume after return to atmosphere");
      h.succeed();
    } catch (ReflectiveOperationException ex) {
      throw new AssertionError(ex);
    } finally {
      PlanetConfig.SPACE_ENTRY.set(old);
      level.removeBlock(pos, false);
    }
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "vacuumBlocks",
      timeoutTicks = 100)
  public static void fireCampfireAndConfigTagsRespectVacuum(GameTestHelper h) {
    var moon = h.getLevel().getServer().getLevel(MoonSurface.dimension());
    var pos = new BlockPos(724, 300, 720);
    moon.getChunkAt(pos);
    moon.setBlockAndUpdate(pos.below(), Blocks.NETHERRACK.defaultBlockState());
    moon.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
    h.assertTrue(moon.getBlockState(pos).isAir(), "Fire survived placement in vacuum");
    moon.setBlockAndUpdate(pos.below(), Blocks.SOUL_SOIL.defaultBlockState());
    moon.setBlockAndUpdate(pos, Blocks.SOUL_FIRE.defaultBlockState());
    h.assertTrue(moon.getBlockState(pos).isAir(), "Soul fire survived vacuum");
    moon.setBlockAndUpdate(pos, Blocks.CAMPFIRE.defaultBlockState());
    h.assertTrue(
        VacuumBlocks.pause(moon.getBlockEntity(pos))
            && !moon.getBlockState(pos).getValue(BlockStateProperties.LIT),
        "Campfire remained active");
    var ground = h.absolutePos(new BlockPos(2, 3, 2));
    var level = h.getLevel();
    level.setBlockAndUpdate(ground.below(), Blocks.SOUL_SOIL.defaultBlockState());
    level.setBlockAndUpdate(ground, Blocks.SOUL_FIRE.defaultBlockState());
    h.assertTrue(
        level.getBlockState(ground).is(Blocks.SOUL_FIRE), "Atmospheric soul fire fixture failed");
    var oldY = PlanetConfig.SPACE_ENTRY.get();
    try {
      PlanetConfig.SPACE_ENTRY.set(ground.getY() - 1);
      level.getBlockState(ground).tick(level, ground, level.random);
      h.assertTrue(
          level.getBlockState(ground).isAir(), "Existing soul fire survived loss of atmosphere");
    } finally {
      PlanetConfig.SPACE_ENTRY.set(oldY);
      level.removeBlock(ground, false);
      level.removeBlock(ground.below(), false);
    }
    var old = PlanetConfig.OXYGEN_BLOCKS.get();
    try {
      PlanetConfig.OXYGEN_BLOCKS.set(List.of("#minecraft:logs", "absent_optional:engine"));
      h.assertTrue(
          VacuumBlocks.blocked(moon, pos, Blocks.OAK_LOG.defaultBlockState()),
          "Configured block tag was ignored");
      h.assertTrue(
          !VacuumBlocks.requiresOxygen(Blocks.FURNACE.defaultBlockState()),
          "Removed config entry remained cached");
    } finally {
      PlanetConfig.OXYGEN_BLOCKS.set(old);
      moon.removeBlock(pos, false);
      moon.removeBlock(pos.below(), false);
    }
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "vacuumRegolith",
      timeoutTicks = 100)
  public static void regolithFallsAfterLosingItsSupport(GameTestHelper h) {
    var pos = new BlockPos(2, 7, 2);
    for (int i = 0; i < 4; i++) h.setBlock(pos.below(i), Blocks.AIR);
    h.setBlock(pos.below(4), Blocks.STONE);
    h.setBlock(pos.below(), Blocks.STONE);
    h.setBlock(pos, MoonRegistry.REGOLITH.get());
    h.destroyBlock(pos.below());
    h.runAfterDelay(
        50,
        () -> {
          h.assertBlockPresent(MoonRegistry.REGOLITH.get(), pos.below(3));
          h.assertBlockNotPresent(MoonRegistry.REGOLITH.get(), pos);
          h.succeed();
        });
  }
}
