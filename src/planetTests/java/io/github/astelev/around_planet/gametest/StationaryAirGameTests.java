package io.github.astelev.around_planet.gametest;

import com.maxenonyme.createsubmarine.submarine.block.entity.OxygeneDiffuserBlockEntity;
import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.compat.*;
import io.github.astelev.around_planet.lifesupport.*;
import io.github.astelev.around_planet.space.MoonSurface;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class StationaryAirGameTests {
  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "stationaryWater",
      timeoutTicks = 360)
  public static void placedWaterSurvivesSuppliedRoomThenReactsToBreach(GameTestHelper h) {
    var f = room(h, 3072, true);
    readyAir(
        h,
        f,
        40,
        () -> {
          var water = f.base.offset(1, 1, 3);
          ((BucketItem) Items.WATER_BUCKET)
              .emptyContents(null, f.level, water, null, new ItemStack(Items.WATER_BUCKET));
          later(
              h,
              f,
              45,
              () -> {
                h.assertTrue(
                    f.level.getBlockState(water).is(Blocks.WATER),
                    "Existing water disappeared in supplied room: "
                        + f.level.getBlockState(water)
                        + " air="
                        + f.air(f.inside()));
                h.assertTrue(
                    WaterSourceRules.restricted(f.level, water),
                    "Oxygenated base allowed renewable water");
                f.level.removeBlock(f.base.offset(0, 2, 3), false);
                h.assertTrue(!f.air(f.inside()), "Breach did not remove air");
                later(
                    h,
                    f,
                    80,
                    () -> {
                      h.assertTrue(
                          !f.level.getBlockState(water).is(Blocks.WATER),
                          "Placed water survived depressurization");
                      f.clean();
                      h.succeed();
                    });
              });
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "stationaryNoLoad",
      timeoutTicks = 600)
  public static void openWorldScanNeverLoadsMissingChunksAndSharesATickBudget(GameTestHelper h) {
    var level = h.getLevel().getServer().getLevel(MoonSurface.dimension());
    var pos = new BlockPos(4104, 300, 4104);
    level.getChunkAt(pos);
    level.setBlockAndUpdate(
        pos,
        BuiltInRegistries.BLOCK
            .get(ResourceLocation.parse("create_submarine:creative_oxygenator"))
            .defaultBlockState());
    int old = PlanetConfig.AIR_SCAN_BUDGET.get();
    try {
      PlanetConfig.AIR_SCAN_BUDGET.set(64);
      var neighbor = new net.minecraft.world.level.ChunkPos(pos).getWorldPosition().east(16);
      h.assertTrue(
          !level.hasChunkAt(neighbor), "Missing-chunk fixture already loaded its neighbor");
      ((com.maxenonyme.createsubmarine.submarine.block.entity.HullControllerBlockEntity)
              level.getBlockEntity(pos))
          .tick();
      int loaded = level.getChunkSource().getLoadedChunksCount();
      long total = StationaryAir.processedCells;
      for (int i = 0; i < 32; i++) {
        long before = StationaryAir.processedCells;
        StationaryAir.tick(level);
        h.assertTrue(
            StationaryAir.processedCells - before <= 64,
            "A stationary scan exceeded the shared cell budget");
      }
      h.assertTrue(
          StationaryAir.processedCells > total,
          "Native source hook did not enqueue the open-world scan");
      h.assertTrue(
          !level.hasChunkAt(neighbor) && level.getChunkSource().getLoadedChunksCount() == loaded,
          "Room scan forced chunk generation/loading");
      h.assertTrue(
          !DeepSeasAir.breathable(level, pos.above(), false),
          "Missing terrain was treated as a sealed wall");
      h.succeed();
    } finally {
      PlanetConfig.AIR_SCAN_BUDGET.set(old);
      level.removeBlock(pos, false);
    }
  }

  record Fixture(
      ServerLevel level,
      BlockPos base,
      BlockPos source,
      Set<net.minecraft.world.level.ChunkPos> forced) {
    BlockPos inside() {
      return base.offset(2, 2, 2);
    }

    boolean air(BlockPos p) {
      return DeepSeasAir.breathable(level, p, false);
    }

    void clean() {
      // Actual block changes remove the source and invalidate its cached rooms.
      for (int x = 0; x <= 12; x++)
        for (int y = 0; y <= 4; y++)
          for (int z = 0; z <= 4; z++) level.removeBlock(base.offset(x, y, z), false);
      for (var chunk : forced) level.setChunkForced(chunk.x, chunk.z, false);
    }
  }

  static Fixture room(GameTestHelper h, int x, boolean creative) {
    return room(h,x,creative,h.getLevel().getServer().getLevel(MoonSurface.dimension()));
  }

  static Fixture room(GameTestHelper h, int x, boolean creative, ServerLevel level) {
    var base = new BlockPos(x, 280, 512);
    var forced = new HashSet<net.minecraft.world.level.ChunkPos>();
    for (int xx = -16; xx <= 24; xx += 16)
      for (int z = -16; z <= 20; z += 16)
        forced.add(new net.minecraft.world.level.ChunkPos(base.offset(xx, 0, z)));
    for (var chunk : forced) {
      level.setChunkForced(chunk.x, chunk.z, true);
      level.getChunk(chunk.x, chunk.z);
    }
    for (int xx = 0; xx <= 8; xx++)
      for (int y = 0; y <= 4; y++)
        for (int z = 0; z <= 4; z++)
          level.setBlockAndUpdate(
              base.offset(xx, y, z),
              (xx == 0 || xx == 4 || xx == 8 || y == 0 || y == 4 || z == 0 || z == 4
                      ? Blocks.IRON_BLOCK
                      : Blocks.AIR)
                  .defaultBlockState());
    var source = creative ? base.offset(0, 2, 2) : base.offset(2, 1, 2);
    level.setBlockAndUpdate(
        source,
        BuiltInRegistries.BLOCK
            .get(
                ResourceLocation.parse(
                    creative
                        ? "create_submarine:creative_oxygenator"
                        : "create_submarine:oxygene_diffuser"))
            .defaultBlockState());
    if (!creative) {
      level.setBlockAndUpdate(source.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
      ((OxygeneDiffuserBlockEntity) level.getBlockEntity(source))
          .oxygenTank.fill(
              new FluidStack(
                  BuiltInRegistries.FLUID.get(ResourceLocation.parse("create_submarine:oxygen")),
                  10000),
              FluidAction.EXECUTE);
    }
    return new Fixture(level, base, source, forced);
  }

  private static void later(GameTestHelper h, Fixture f, int ticks, Runnable check) {
    h.runAfterDelay(
        ticks,
        () -> {
          try {
            if (f.forced.stream().anyMatch(chunk -> !f.level.areEntitiesLoaded(chunk.toLong()))) {
              later(h, f, 5, check);
              return;
            }
            check.run();
          } catch (Throwable failure) {
            f.clean();
            throw failure;
          }
        });
  }

  static void readyAir(GameTestHelper h, Fixture f, int delay, Runnable check) {
    later(
        h,
        f,
        delay,
        () -> {
          if (!f.air(f.inside())) {
            readyAir(h, f, 5, check);
            return;
          }
          check.run();
        });
  }

  private static String diag(Fixture f) {
    try {
      var field = StationaryAir.class.getDeclaredField("LEVELS");
      field.setAccessible(true);
      var manager = ((Map<?, ?>) field.get(null)).get(f.level);
      var be = f.level.getBlockEntity(f.source);
      return "manager="
          + manager
          + " be="
          + be
          + " status="
          + f.level.getChunkAt(f.source).getFullStatus()
          + " loaded="
          + f.level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(f.source))
          + " cells="
          + StationaryAir.processedCells
          + " rooms="
          + StationaryAir.completedRooms
          + " outside="
          + VacuumEnvironment.outside(f.level, f.source)
          + " enabled="
          + PlanetConfig.STATIONARY_AIR.get();
    } catch (Exception ex) {
      throw new AssertionError(ex);
    }
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "stationaryCreative",
      timeoutTicks = 240)
  public static void creativeWorldRoomProtectsPlayersMachinesAndWaterAndLosesAirOnBreach(
      GameTestHelper h) {
    var f = room(h, 1024, true);
    var observer =
        net.neoforged.neoforge.common.util.FakePlayerFactory.get(
            f.level, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "LunarBase"));
    observer.setPos(
        f.inside().getX() + .5,
        f.inside().getY() + .5 - observer.getEyeHeight(),
        f.inside().getZ() + .5);
    readyAir(
        h,
        f,
        40,
        () -> {
          h.assertTrue(
              f.air(f.inside()),
              "Native creative oxygenator did not supply ordinary world room " + diag(f));
          h.assertTrue(
              !f.air(f.base.offset(6, 2, 2)), "Air passed through partition to another room");
          h.assertTrue(!f.air(f.base.offset(-2, 2, 2)), "Exterior received breathable air");
          h.assertTrue(
              VacuumEnvironment.outside(observer) && DeepSeasAir.breathable(observer),
              "Player eye did not use ordinary world room air eye="
                  + observer.getEyePosition()
                  + " world="
                  + VacuumSable.worldEye(observer)
                  + " outside="
                  + VacuumEnvironment.outside(observer)
                  + " direct="
                  + f.air(f.inside())
                  + " level="
                  + observer.level().dimension());
          h.assertTrue(
              !VacuumBlocks.blocked(
                  f.level, f.base.offset(1, 1, 1), Blocks.FURNACE.defaultBlockState()),
              "Room machine remained oxygen blocked");
          var water = f.base.offset(1, 1, 3);
          ((BucketItem) Items.WATER_BUCKET)
              .emptyContents(null, f.level, water, null, new ItemStack(Items.WATER_BUCKET));
          h.assertTrue(
              f.level.getBlockState(water).is(Blocks.WATER),
              "Bucket water evaporated inside lunar base");
          f.level.removeBlock(water, false);
          var breach = f.base.offset(0, 2, 3);
          f.level.removeBlock(breach, false);
          h.assertTrue(!f.air(f.inside()), "Breach retained stale air before rescan");
          later(
              h,
              f,
              30,
              () -> {
                h.assertTrue(!f.air(f.inside()), "Open room became breathable");
                f.level.setBlockAndUpdate(breach, Blocks.IRON_BLOCK.defaultBlockState());
                readyAir(
                    h,
                    f,
                    30,
                    () -> {
                      h.assertTrue(f.air(f.inside()), "Repaired room did not recover air");
                      StationaryAir.clear(f.level);
                      h.assertTrue(!f.air(f.inside()), "Cleared room cache stayed active");
                      readyAir(
                          h,
                          f,
                          30,
                          () -> {
                            h.assertTrue(
                                f.air(f.inside()),
                                "Loaded world oxygenator did not rediscover room after cache"
                                    + " reset");
                            f.clean();
                            h.succeed();
                          });
                    });
              });
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "stationaryDiffuser",
      timeoutTicks = 200)
  public static void ordinaryWorldDiffuserConsumesNativeOxygenAndRequiresPower(GameTestHelper h) {
    var f = room(h, 1280, false);
    readyAir(
        h,
        f,
        40,
        () -> {
          h.assertTrue(f.air(f.inside()), "Powered world diffuser did not supply air " + diag(f));
          var diffuser = (OxygeneDiffuserBlockEntity) f.level.getBlockEntity(f.source);
          int before = diffuser.oxygenTank.getFluidAmount();
          later(
              h,
              f,
              20,
              () -> {
                h.assertTrue(
                    diffuser.oxygenTank.getFluidAmount() == before - 50,
                    "World diffuser did not consume native 50 mB per second");
                diffuser.oxygenTank.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
                h.assertTrue(!f.air(f.inside()), "Empty diffuser supplied air");
                diffuser.oxygenTank.fill(
                    new FluidStack(
                        BuiltInRegistries.FLUID.get(
                            ResourceLocation.parse("create_submarine:oxygen")),
                        10000),
                    FluidAction.EXECUTE);
                h.assertTrue(f.air(f.inside()), "Refilled native tank did not restore air");
                f.level.removeBlock(f.source.west(), false);
                h.assertTrue(!f.air(f.inside()), "Unpowered diffuser supplied air");
                f.level.setBlockAndUpdate(
                    f.source.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                readyAir(
                    h,
                    f,
                    30,
                    () -> {
                      h.assertTrue(f.air(f.inside()), "Repowered source did not recover");
                      f.level.setBlockAndUpdate(f.source, Blocks.IRON_BLOCK.defaultBlockState());
                      h.assertTrue(!f.air(f.inside()), "Source removal retained air");
                      f.clean();
                      h.succeed();
                    });
              });
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "stationaryDoor",
      timeoutTicks = 600)
  public static void nativeHullSealHandlesClosedDoorAndImmediatelyInvalidatesOpening(
      GameTestHelper h) {
    var f = room(h, 1536, true);
    var door = f.base.offset(0, 1, 2); // Source is moved off the door opening.
    f.level.setBlockAndUpdate(f.source, Blocks.IRON_BLOCK.defaultBlockState());
    var source = f.base.offset(2, 4, 2);
    f.level.setBlockAndUpdate(
        source,
        BuiltInRegistries.BLOCK
            .get(ResourceLocation.parse("create_submarine:creative_oxygenator"))
            .defaultBlockState());
    var lower =
        Blocks.IRON_DOOR
            .defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
            .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER);
    f.level.setBlock(door, lower, 2);
    f.level.setBlock(
        door.above(),
        lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER),
        2);
    readyAir(
        h,
        f,
        40,
        () -> {
          h.assertTrue(
              f.air(f.inside()),
              "Closed native door did not seal room "
                  + diag(f)
                  + " door="
                  + f.level.getBlockState(door)
                  + " upper="
                  + f.level.getBlockState(door.above())
                  + " source="
                  + f.level.getBlockEntity(source));
          f.level.setBlockAndUpdate(door, lower.setValue(BlockStateProperties.OPEN, true));
          f.level.setBlockAndUpdate(
              door.above(),
              lower
                  .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER)
                  .setValue(BlockStateProperties.OPEN, true));
          h.assertTrue(!f.air(f.inside()), "Opening door retained stale air");
          later(
              h,
              f,
              25,
              () -> {
                h.assertTrue(!f.air(f.inside()), "Open door was considered airtight");
                f.level.setBlock(door, lower, 2);
                f.level.setBlock(
                    door.above(),
                    lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER),
                    2);
                readyAir(
                    h,
                    f,
                    25,
                    () -> {
                      h.assertTrue(f.air(f.inside()), "Closed door did not restore room");
                      f.clean();
                      h.succeed();
                    });
              });
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "stationaryLimit",
      timeoutTicks = 600)
  public static void oversizedRoomFailsClosedAndObeysCellLimit(GameTestHelper h) {
    int old = PlanetConfig.AIR_ROOM_LIMIT.get();
    PlanetConfig.AIR_ROOM_LIMIT.set(64);
    var f =
        room(h, 1792, true); // Interior is 27 cells, then extend it beyond the configured limit.
    for (int x = 0; x <= 12; x++)
      for (int y = 0; y <= 4; y++)
        for (int z = 0; z <= 4; z++)
          f.level.setBlockAndUpdate(
              f.base.offset(x, y, z),
              (x == 0 || x == 12 || y == 0 || y == 4 || z == 0 || z == 4
                      ? Blocks.IRON_BLOCK
                      : Blocks.AIR)
                  .defaultBlockState());
    f.level.setBlockAndUpdate(
        f.source,
        BuiltInRegistries.BLOCK
            .get(ResourceLocation.parse("create_submarine:creative_oxygenator"))
            .defaultBlockState());
    long rejected = StationaryAir.rejectedRegions;
    later(
        h,
        f,
        35,
        () -> {
          awaitRejected(h, f, rejected, old);
        });
  }

  private static void awaitRejected(GameTestHelper h, Fixture f, long rejected, int old) {
    if (StationaryAir.rejectedRegions <= rejected) {
      later(h, f, 5, () -> awaitRejected(h, f, rejected, old));
      return;
    }
    try {
      h.assertTrue(!f.air(f.inside()), "Oversized room bypassed configured safety limit");
      h.succeed();
    } finally {
      PlanetConfig.AIR_ROOM_LIMIT.set(old);
      f.clean();
    }
  }
}
