package io.github.astelev.around_planet.fuelcomputer;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class FuelComputerBlockEntity extends BlockEntity {
  private List<BlockPos> offsets = List.of();
  private double temperature = 2000;
  private double requestedDeltaV;

  public CompoundTag report = new CompoundTag();

  public FuelComputerBlockEntity(BlockPos p, BlockState s) {
    super(FuelComputerRegistry.TYPE.get(), p, s);
  }

  private net.minecraft.world.level.block.Rotation rotation() {
    return switch (getBlockState()
        .getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)) {
      case EAST -> net.minecraft.world.level.block.Rotation.CLOCKWISE_90;
      case SOUTH -> net.minecraft.world.level.block.Rotation.CLOCKWISE_180;
      case WEST -> net.minecraft.world.level.block.Rotation.COUNTERCLOCKWISE_90;
      default -> net.minecraft.world.level.block.Rotation.NONE;
    };
  }

  public List<BlockPos> targets() {
    return offsets.stream().map(p -> p.rotate(rotation())).map(worldPosition::offset).toList();
  }

  public int linkCount() {
    return offsets.size();
  }

  public double requestedDeltaV() {
    return requestedDeltaV;
  }

  public double temperature() {
    return temperature;
  }

  public boolean importLinks(ItemStack s) {
    var data = FuelComputerItem.data(s);
    var targets = FuelComputerItem.targets(s);
    if (level == null) return false;
    if (!targets.isEmpty()
        && (!level.dimension().location().toString().equals(data.getString("Dimension"))
            || !Objects.equals(
                FuelComputerItem.structure(this),
                data.hasUUID("Ship") ? data.getUUID("Ship") : null))) return false;
    var inverse =
        switch (rotation()) {
          case CLOCKWISE_90 -> net.minecraft.world.level.block.Rotation.COUNTERCLOCKWISE_90;
          case COUNTERCLOCKWISE_90 -> net.minecraft.world.level.block.Rotation.CLOCKWISE_90;
          default -> rotation();
        };
    offsets =
        targets.stream().map(p -> p.subtract(worldPosition).rotate(inverse)).distinct().toList();
    setChanged();
    calculate();
    return true;
  }

  public boolean configure(double value) {
    return configure(value, requestedDeltaV);
  }

  public boolean configure(double value, double requested) {
    if (!Double.isFinite(value)
        || value < 23
        || value > 100000
        || !Double.isFinite(requested)
        || requested < 0
        || requested > 10000000) return false;
    requestedDeltaV = requested;
    temperature = value;
    setChanged();
    calculate();
    return true;
  }

  public static void tick(Level l, BlockPos p, BlockState s, FuelComputerBlockEntity be) {
    if (l.getGameTime() % 10 == 0) be.calculate();
  }

  public void calculate() {
    if (level == null || level.isClientSide) return;
    report =
        net.neoforged.fml.ModList.get().isLoaded("sable")
            ? io.github.astelev.around_planet.compat.FuelComputerShips.calculate(this)
            : status("no_ship");
    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
  }

  public static CompoundTag status(String status) {
    var n = new CompoundTag();
    n.putString("Status", status);
    return n;
  }

  @Override
  protected void saveAdditional(CompoundTag n, HolderLookup.Provider r) {
    super.saveAdditional(n, r);
    n.putLongArray("FuelLinks", offsets.stream().mapToLong(BlockPos::asLong).toArray());
    n.putDouble("CalculationTemperature", temperature);
    n.putDouble("RequestedDeltaV", requestedDeltaV);
    n.put("FuelReport", report.copy());
  }

  @Override
  protected void loadAdditional(CompoundTag n, HolderLookup.Provider r) {
    super.loadAdditional(n, r);
    offsets =
        Arrays.stream(n.getLongArray("FuelLinks"))
            .limit(FuelComputerItem.LIMIT)
            .mapToObj(BlockPos::of)
            .distinct()
            .toList();
    double t = n.contains("CalculationTemperature") ? n.getDouble("CalculationTemperature") : 2000;
    temperature = Double.isFinite(t) ? Math.clamp(t, 23, 100000) : 2000;
    double requested = n.getDouble("RequestedDeltaV");
    requestedDeltaV = Double.isFinite(requested) ? Math.clamp(requested, 0, 10000000) : 0;
    report = n.getCompound("FuelReport").copy();
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider r) {
    return saveWithoutMetadata(r);
  }

  @Override
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
}
