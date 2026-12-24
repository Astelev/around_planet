package io.github.astelev.around_planet.fuelcomputer;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class FuelComputerItem extends BlockItem {
  public static final int LIMIT = 128;

  public FuelComputerItem(Block b, Properties p) {
    super(b, p);
  }

  public static CompoundTag data(ItemStack s) {
    return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
        .copyTag()
        .getCompound("FuelComputer");
  }

  public static List<BlockPos> targets(ItemStack s) {
    return Arrays.stream(data(s).getLongArray("Targets"))
        .limit(LIMIT)
        .mapToObj(BlockPos::of)
        .toList();
  }

  public static boolean supported(BlockEntity be) {
    if (be == null || be.getLevel() == null) return false;
    if (be instanceof io.github.astelev.around_planet.propulsion.PropulsionBlockEntity engine)
      return switch (engine.kind()) {
        case LIQUID, GIMBAL, THERMAL, SOLID -> true;
        default -> false;
      };
    return be instanceof io.github.astelev.around_planet.solid.SolidColumnBlockEntity
        || be.getLevel()
                .getCapability(
                    net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                    be.getBlockPos(),
                    null)
            != null
        || Arrays.stream(Direction.values())
            .anyMatch(
                d ->
                    be.getLevel()
                            .getCapability(
                                net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                                be.getBlockPos(),
                                d)
                        != null);
  }

  public static UUID structure(BlockEntity be) {
    return io.github.astelev.around_planet.suit.HelmetData.structure(be);
  }

  public static boolean bind(ItemStack s, BlockEntity be) {
    if (!(s.getItem() instanceof FuelComputerItem) || !supported(be)) return false;
    var root = FuelSelection.root(be);
    if (root == null) return false;
    var n = data(s);
    var ship = structure(root);
    var dimension = be.getLevel().dimension().location().toString();
    UUID old = n.hasUUID("Ship") ? n.getUUID("Ship") : null;
    if (!targets(s).isEmpty()
        && (!dimension.equals(n.getString("Dimension")) || !Objects.equals(ship, old)))
      return false;
    var targets = new ArrayList<>(targets(s));
    // Resolve old member-position links too, so earlier items can deselect a whole tank.
    boolean removed =
        targets.removeIf(
            p -> {
              if (p.equals(root.getBlockPos())) return true;
              if (!be.getLevel().hasChunkAt(p)) return false;
              var oldRoot = FuelSelection.root(be.getLevel().getBlockEntity(p));
              return oldRoot != null && oldRoot.getBlockPos().equals(root.getBlockPos());
            });
    if (!removed) {
      if (targets.size() >= LIMIT) return false;
      targets.add(root.getBlockPos());
    }
    save(s, n, ship, dimension, targets);
    return true;
  }

  private static void save(
      ItemStack s, CompoundTag n, UUID ship, String dimension, List<BlockPos> targets) {
    if (ship == null) n.remove("Ship");
    else n.putUUID("Ship", ship);
    n.putString("Dimension", dimension);
    n.putLongArray("Targets", targets.stream().mapToLong(BlockPos::asLong).toArray());
    CustomData.update(DataComponents.CUSTOM_DATA, s, root -> root.put("FuelComputer", n));
  }

  @Override
  public InteractionResult onItemUseFirst(ItemStack s, UseOnContext c) {
    if (c.getPlayer() == null || !c.getPlayer().isShiftKeyDown()) return InteractionResult.PASS;
    var be = c.getLevel().getBlockEntity(c.getClickedPos());
    if (be instanceof FuelComputerBlockEntity computer) {
      if (!c.getLevel().isClientSide)
        c.getPlayer()
            .displayClientMessage(
                Component.translatable(
                    computer.importLinks(s)
                        ? "around_planet.fuel_computer.applied"
                        : "around_planet.fuel_computer.wrong_structure"),
                true);
      return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
    }
    if (c.getLevel().isClientSide)
      return be == null ? InteractionResult.PASS : InteractionResult.SUCCESS;
    if (!supported(be)) {
      c.getPlayer()
          .displayClientMessage(
              Component.translatable("around_planet.fuel_computer.status.unsupported"), true);
      return InteractionResult.FAIL;
    }
    if (!c.getLevel().isClientSide) {
      if (targets(s).isEmpty())
        save(s, data(s), structure(be), c.getLevel().dimension().location().toString(), List.of());
      boolean success = bind(s, be);
      c.getPlayer()
          .displayClientMessage(
              Component.translatable(
                  success
                      ? "around_planet.fuel_computer.bound"
                      : "around_planet.fuel_computer.wrong_structure",
                  targets(s).size()),
              true);
    }
    return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
  }

  @Override
  public InteractionResultHolder<ItemStack> use(
      net.minecraft.world.level.Level l,
      net.minecraft.world.entity.player.Player player,
      InteractionHand hand) {
    var s = player.getItemInHand(hand);
    if (player.isShiftKeyDown()) {
      if (!l.isClientSide) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, n -> n.remove("FuelComputer"));
        player.displayClientMessage(
            Component.translatable("around_planet.fuel_computer.cleared"), true);
      }
      return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
    }
    return super.use(l, player, hand);
  }

  @Override
  protected boolean placeBlock(
      BlockPlaceContext c, net.minecraft.world.level.block.state.BlockState state) {
    boolean result = super.placeBlock(c, state);
    if (result
        && !c.getLevel().isClientSide
        && c.getLevel().getBlockEntity(c.getClickedPos()) instanceof FuelComputerBlockEntity be)
      be.importLinks(c.getItemInHand());
    return result;
  }

  @Override
  public void appendHoverText(ItemStack s, TooltipContext c, List<Component> lines, TooltipFlag f) {
    super.appendHoverText(s, c, lines, f);
    lines.add(Component.translatable("around_planet.fuel_computer.hint"));
    lines.add(Component.translatable("around_planet.fuel_computer.place_hint"));
    lines.add(Component.translatable("around_planet.fuel_computer.clear_hint"));
    lines.add(Component.translatable("around_planet.fuel_computer.bound", targets(s).size()));
  }
}
