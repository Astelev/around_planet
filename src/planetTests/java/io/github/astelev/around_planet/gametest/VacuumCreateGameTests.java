package io.github.astelev.around_planet.gametest;

import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.lifesupport.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;

@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public final class VacuumCreateGameTests {
  @GameTest(
      template = "empty",
      templateNamespace = "around_planet",
      batch = "vacuumBlocks",
      timeoutTicks = 100)
  public static void createHeatAndConfiguredKineticSourcesStopAndResume(GameTestHelper h) {
    if (!net.neoforged.fml.ModList.get().isLoaded("create")) {
      h.succeed();
      return;
    }
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(1, 3, 1));
    var oldY = PlanetConfig.SPACE_ENTRY.get();
    var oldBlocks = PlanetConfig.OXYGEN_BLOCKS.get();
    try {
      var block =
          net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
              net.minecraft.resources.ResourceLocation.parse("create:blaze_burner"));
      var heat = com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL;
      var seething =
          com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.SEETHING;
      level.setBlockAndUpdate(pos, block.defaultBlockState().setValue(heat, seething));
      var burner = level.getBlockEntity(pos);
      ((com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity) burner).isCreative =
          true;
      PlanetConfig.SPACE_ENTRY.set(pos.getY() - 1);
      h.assertTrue(
          VacuumBlocks.pause(burner)
              && level.getBlockState(pos).getValue(heat)
                  == com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.NONE,
          "Create burner heat remained active");
      var saved = burner.saveWithFullMetadata(level.registryAccess());
      var reloaded =
          BlockEntity.loadStatic(pos, level.getBlockState(pos), saved, level.registryAccess());
      level.removeBlockEntity(pos);
      level.setBlockEntity(reloaded);
      PlanetConfig.SPACE_ENTRY.set(oldY);
      h.assertTrue(
          !VacuumBlocks.pause(reloaded) && level.getBlockState(pos).getValue(heat) == seething,
          "Create heat was not restored with atmosphere");
      level.removeBlock(pos, false);
      var lit =
          net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
              net.minecraft.resources.ResourceLocation.parse("create:lit_blaze_burner"));
      level.setBlockAndUpdate(pos, lit.defaultBlockState());
      h.assertTrue(
          level.getBlockTicks().hasScheduledTick(pos, lit),
          "Decorative burner did not schedule oxygen check");
      PlanetConfig.SPACE_ENTRY.set(pos.getY() - 1);
      level.getBlockState(pos).tick(level, pos, level.random);
      h.assertTrue(
          level.getBlockState(pos).is(block)
              && level.getBlockState(pos).getValue(heat)
                  == com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.NONE,
          "Decorative burner flame survived vacuum");
      PlanetConfig.SPACE_ENTRY.set(oldY);
      level.removeBlock(pos, false);
      var list = new ArrayList<String>(oldBlocks);
      list.add("create:creative_motor");
      PlanetConfig.OXYGEN_BLOCKS.set(list);
      level.setBlockAndUpdate(
          pos,
          net.minecraft.core.registries.BuiltInRegistries.BLOCK
              .get(net.minecraft.resources.ResourceLocation.parse("create:creative_motor"))
              .defaultBlockState());
      var motor =
          (com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity)
              level.getBlockEntity(pos);
      motor.updateGeneratedRotation();
      h.assertTrue(motor.getSpeed() != 0, "Motor fixture did not generate rotation");
      PlanetConfig.SPACE_ENTRY.set(pos.getY() - 1);
      h.assertTrue(
          VacuumBlocks.pause(motor) && motor.getSpeed() == 0,
          "Configured kinetic source retained its speed");
      PlanetConfig.SPACE_ENTRY.set(oldY);
      h.assertTrue(
          !VacuumBlocks.pause(motor) && motor.getSpeed() != 0, "Kinetic source did not resume");
      h.succeed();
    } finally {
      PlanetConfig.SPACE_ENTRY.set(oldY);
      PlanetConfig.OXYGEN_BLOCKS.set(oldBlocks);
      level.removeBlock(pos, false);
    }
  }
}
