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
