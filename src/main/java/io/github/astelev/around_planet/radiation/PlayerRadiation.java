package io.github.astelev.around_planet.radiation;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = "around_planet")
public final class PlayerRadiation {
  private static final String KEY = "AroundPlanetRadiation";

  public static RadiationDose state(Player player) {
    var n = player.getPersistentData().getCompound(KEY);
    return new RadiationDose(n.getDouble("Dose"), n.getInt("Stage"), n.getInt("Stagnant"));
  }

  public static void state(Player player, RadiationDose value) {
    var old = player.getPersistentData().getCompound(KEY);
    old.putDouble("Dose", value.dose());
    old.putInt("Stage", value.stage());
    old.putInt("Stagnant", value.stagnantSeconds());
    player.getPersistentData().put(KEY, old);
  }

  public static double exposure(Player player) {
    double bq = RadiationSources.measure(player.level(), player.blockPosition(), 4);
    return Math.min(RadiationConfig.MAX_RATE.get(), bq / RadiationConfig.ACTIVITY_SCALE.get());
  }

  public static void recover(Player player, double amount) {
    dose(player, state(player).dose() - Math.max(0, amount));
  }

  public static void dose(Player player, double dose) {
    state(
        player,
        state(player)
            .atDose(
                dose,
                RadiationConfig.THRESHOLD.get(),
                RadiationConfig.SECOND_THRESHOLD.get(),
                RadiationConfig.THIRD_THRESHOLD.get()));
    refresh(player);
  }

  private static void refresh(Player player) {
    int stage = state(player).stage();
    if (stage == 0 || !RadiationConfig.ENABLED.get())
      player.removeEffect(RadiationEffects.SICKNESS);
    else {
      var old = player.getEffect(RadiationEffects.SICKNESS);
      if (old != null && old.getAmplifier() != stage - 1)
        player.removeEffect(RadiationEffects.SICKNESS);
      player.addEffect(
          new MobEffectInstance(RadiationEffects.SICKNESS, 60, stage - 1, false, true, true));
    }
  }

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
    if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) return;
    var n = player.getPersistentData();
    if (!player.isSleeping()) {
      n.remove("AroundPlanetRadiationBed");
    } else if (!n.contains("AroundPlanetRadiationBed"))
      n.putBoolean("AroundPlanetRadiationBed", exposure(player) < RadiationConfig.SAFE_SLEEP.get());
    if (player.tickCount % 20 != 0) return;
    if (!RadiationConfig.ENABLED.get()) {
      player.removeEffect(RadiationEffects.SICKNESS);
      return;
    }
    if (player.isCreative() || player.isSpectator()) return;
    double oldDose = state(player).dose();
    dose(
        player,
        oldDose + exposure(player) - RadiationDose.recovery(oldDose, RadiationConfig.DECAY.get()));
    var next = state(player);
    if (next.dose() >= RadiationConfig.DAMAGE_THRESHOLD.get() && RadiationConfig.DAMAGE.get() > 0)
      player.hurt(
          player
              .damageSources()
              .source(
                  net.minecraft.resources.ResourceKey.create(
                      net.minecraft.core.registries.Registries.DAMAGE_TYPE,
                      net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                          "around_planet", "radiation"))),
          RadiationConfig.DAMAGE.get().floatValue());
    if (next.stage() > 0
        && player.tickCount % 600 == 0
        && player.getRandom().nextDouble() < Math.min(1, .2 * next.stage())) {
      var options =
          next.stage() >= 3
              ? java.util.List.of(
                  MobEffects.CONFUSION,
                  MobEffects.WEAKNESS,
                  MobEffects.MOVEMENT_SLOWDOWN,
                  MobEffects.BLINDNESS,
                  MobEffects.POISON)
              : java.util.List.of(
                  MobEffects.CONFUSION, MobEffects.WEAKNESS, MobEffects.MOVEMENT_SLOWDOWN);
      var effect = options.get(player.getRandom().nextInt(options.size()));
      player.addEffect(new MobEffectInstance(effect, 20 * (5 + 5 * next.stage()), 0));
    }
  }

  @SubscribeEvent
  public static void eat(
      net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish event) {
    if (!(event.getEntity() instanceof ServerPlayer player) || !RadiationConfig.ENABLED.get())
      return;
    var item = event.getItem();
    double amount =
        item.is(Items.MILK_BUCKET)
            ? RadiationConfig.MILK.get()
            : item.is(Items.ENCHANTED_GOLDEN_APPLE)
                ? RadiationConfig.ENCHANTED_APPLE.get()
                : item.is(Items.GOLDEN_APPLE) ? RadiationConfig.APPLE.get() : 0;
    if (amount > 0) recover(player, amount);
  }

  @SubscribeEvent
  public static void sleep(net.neoforged.neoforge.event.level.SleepFinishedTimeEvent event) {
    if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel level)
        || !RadiationConfig.ENABLED.get()) return;
    for (var player : level.players())
      if (player.isSleeping()
          && !io.github.astelev.around_planet.space.OrbitalSleep.active(player)
          && player.getPersistentData().getBoolean("AroundPlanetRadiationBed")
          && exposure(player) < RadiationConfig.SAFE_SLEEP.get()) {
        recover(player, RadiationConfig.SLEEP.get());
        player.getPersistentData().putBoolean("AroundPlanetRadiationBed", false);
      }
  }

  @SubscribeEvent
  public static void clone(net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone event) {
    if (event.getOriginal().getPersistentData().contains(KEY))
      event
          .getEntity()
          .getPersistentData()
          .put(KEY, event.getOriginal().getPersistentData().getCompound(KEY).copy());
  }

  @SubscribeEvent
  public static void read(
      net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem event) {
    if (!net.minecraft.core.registries.BuiltInRegistries.ITEM
        .getKey(event.getItemStack().getItem())
        .toString()
        .equals("around_planet:dosimeter")) return;
    if (event.getEntity() instanceof ServerPlayer player)
      player.displayClientMessage(
          Component.translatable(
              "around_planet.radiation.personal",
              String.format(java.util.Locale.ROOT, "%.2f", state(player).dose()),
              String.format(java.util.Locale.ROOT, "%.3f", exposure(player))),
          true);
    event.setCanceled(true);
    event.setCancellationResult(
        net.minecraft.world.InteractionResult.sidedSuccess(event.getLevel().isClientSide));
  }

  private PlayerRadiation() {}
}
