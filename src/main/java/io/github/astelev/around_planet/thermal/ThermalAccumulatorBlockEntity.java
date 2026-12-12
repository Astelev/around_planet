package io.github.astelev.around_planet.thermal;

import java.util.Set;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;

/** FE-powered differential stabilizer with isolated, finite thermal storage. */
public final class ThermalAccumulatorBlockEntity extends BlockEntity {
  public final HeatBuffer heat = new HeatBuffer(), port = new HeatBuffer();
  public final ThermalContact contact =
      new AccumulatorContact() {
        public double value() {
          return port.value();
        }

        public void set(double t) {
          port.set(t);
        }

        public Object identity() {
          return port;
        }

        public ThermalAccumulatorBlockEntity owner() {
          return ThermalAccumulatorBlockEntity.this;
        }
      };
  public final Power energy = new Power();
  private Set<Object> members = Set.of();
  private double previous = Double.NaN;
  private long budgetTick = Long.MIN_VALUE;
  private int spentFE;
  public double transferred;
  public int status;

  public final class Power extends net.neoforged.neoforge.energy.EnergyStorage {
    private Power() {
      super(2000000, 100000, 0);
    }

    @Override
    public int receiveEnergy(int amount, boolean simulate) {
      if (amount <= 0) return 0;
      int n = super.receiveEnergy(amount, simulate);
      if (!simulate && n > 0) setChanged();
      return n;
    }

    private void spend(int amount) {
      energy -= amount;
    }

    private void restore(int amount) {
      energy = Math.clamp(amount, 0, capacity);
    }
  }

  public ThermalAccumulatorBlockEntity(BlockPos pos, BlockState state) {
    super(ThermalRegistry.ACCUMULATOR_TYPE.get(), pos, state);
  }

  public double storageCapacity() {
    return ThermalConfig.ACCUMULATOR_CAPACITY.get();
  }

  public double previous(Set<Object> identities) {
    if (!members.equals(identities)) {
      members = Set.copyOf(identities);
      previous = Double.NaN;
    }
    return previous;
  }

  public void observe(double temperature) {
    previous = temperature;
  }

  private void budget() {
    long now = level.getGameTime();
    if (now != budgetTick) {
      budgetTick = now;
      spentFE = 0;
      transferred = 0;
      status = 0;
    }
  }

  public double availableTransfer(boolean toNetwork) {
    if (level == null || level.isClientSide) return 0;
    budget();
    int power =
        Math.min(
            energy.getEnergyStored(),
            Math.max(0, ThermalConfig.ACCUMULATOR_MAX_FE.get() - spentFE));
    double cap = storageCapacity();
    return Math.abs(
        ThermalDamping.boundedTransfer(
            toNetwork ? Double.MAX_VALUE : -Double.MAX_VALUE,
            Math.max(0, (heat.value() - 23) * cap),
            Math.max(0, (ThermalConfig.ACCUMULATOR_MAX_TEMPERATURE.get() - heat.value()) * cap),
            power,
            ThermalConfig.accumulatorFeCost()));
  }

  /** Positive returns heat to network, negative removes heat from network. Work is paid in FE. */
  public double transfer(double wanted) {
    if (level == null || level.isClientSide || Math.abs(wanted) < 1e-9) return 0;
    budget();
    int power =
        Math.min(
            energy.getEnergyStored(),
            Math.max(0, ThermalConfig.ACCUMULATOR_MAX_FE.get() - spentFE));
    double perUnit = ThermalConfig.accumulatorFeCost(),
        cap = storageCapacity(),
        available = Math.max(0, (heat.value() - 23) * cap),
        room = Math.max(0, (ThermalConfig.ACCUMULATOR_MAX_TEMPERATURE.get() - heat.value()) * cap);
    double actual = ThermalDamping.boundedTransfer(wanted, available, room, power, perUnit);
    if (Math.abs(actual) < 1e-9) {
      status = power <= 0 ? 1 : wanted > 0 ? 2 : 3;
      return 0;
    }
    int cost = Math.min(power, (int) Math.ceil(Math.abs(actual) * perUnit));
    if (cost <= 0) return 0;
    energy.spend(cost);
    spentFE += cost;
    heat.set(heat.value() - actual / cap);
    transferred += actual;
    status =
        Math.abs(actual) + 1e-8 < Math.abs(wanted) ? (power <= cost ? 1 : wanted > 0 ? 2 : 3) : 0;
    setChanged();
    return actual;
  }

  public static void tick(
      Level level, BlockPos pos, BlockState state, ThermalAccumulatorBlockEntity be) {
    be.budget();
    ThermalRuntime.add(be);
    if (level.getGameTime() % 10 == 0) level.sendBlockUpdated(pos, state, state, 2);
  }

  private void writeState(CompoundTag n) {
    n.putDouble("Heat", heat.value());
    n.putDouble("PortHeat", port.value());
    n.putInt("Energy", energy.getEnergyStored());
    n.putLong("PumpBudgetTick", budgetTick);
    n.putInt("PumpSpentFE", spentFE);
    n.putDouble("PumpTransferred", transferred);
    n.putInt("PumpStatus", status);
  }

  public net.minecraft.world.item.ItemStack stack() {
    var s = new net.minecraft.world.item.ItemStack(ThermalRegistry.ACCUMULATOR.get());
    var n = new CompoundTag();
    writeState(n);
    net.minecraft.world.item.BlockItem.setBlockEntityData(
        s, ThermalRegistry.ACCUMULATOR_TYPE.get(), n);
    return s;
  }

  private void forget() {
    members = Set.of();
    previous = Double.NaN;
  }

  @Override
  public void onLoad() {
    super.onLoad();
    forget();
    ThermalRuntime.add(this);
  }

  @Override
  public void setRemoved() {
    forget();
    ThermalRuntime.remove(this);
    super.setRemoved();
  }

  @Override
  public void onChunkUnloaded() {
    forget();
    ThermalRuntime.remove(this);
    super.onChunkUnloaded();
  }

  @Override
  protected void saveAdditional(CompoundTag n, HolderLookup.Provider r) {
    super.saveAdditional(n, r);
    writeState(n);
  }

  @Override
  protected void loadAdditional(CompoundTag n, HolderLookup.Provider r) {
    super.loadAdditional(n, r);
    heat.set(n.contains("Heat") ? n.getDouble("Heat") : 23);
    if (n.contains("PortHeat")) port.set(n.getDouble("PortHeat"));
    else {
      double old = heat.value(), cap = ThermalConfig.SPEC.isLoaded() ? storageCapacity() : 200;
      port.set(old);
      heat.set(23 + (old - 23) * (cap - 1) / cap);
    }
    energy.restore(n.getInt("Energy"));
    budgetTick = n.contains("PumpBudgetTick") ? n.getLong("PumpBudgetTick") : Long.MIN_VALUE;
    spentFE = Math.clamp(n.getInt("PumpSpentFE"), 0, 1000000);
    transferred =
        Double.isFinite(n.getDouble("PumpTransferred")) ? n.getDouble("PumpTransferred") : 0;
    status = Math.clamp(n.getInt("PumpStatus"), 0, 3);
    forget();
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider r) {
    return saveWithoutMetadata(r);
  }

  @Override
  public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
    return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
  }
}
