package io.github.astelev.around_planet.space;

import io.github.astelev.around_planet.mixin.OrbitalBedAccess;
import io.github.astelev.around_planet.radiation.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.*;

/** Bed naps use the command warp's orbital limits, never simulation gameTime. */
@EventBusSubscriber(modid = "around_planet")
public final class OrbitalSleep {
  private static final String COOLDOWN = "AroundPlanetOrbitalSleepUntil";

  private record Nap(double dose, double exposure, double decay, boolean safe) {}

  private static final Map<ServerPlayer, Nap> NAPS = new WeakHashMap<>();
  private static final ThreadLocal<ServerPlayer> STARTING = new ThreadLocal<>();

  public static boolean location(Player p) {
    return p.level().dimension().equals(MoonSurface.dimension())
        || p.level().dimension().equals(MarsSurface.dimension())
        || SpaceCells.contains(p);
  }

  public static boolean enteringAtmosphere(ServerPlayer p) {
    if (!p.level().dimension().equals(net.minecraft.world.level.Level.OVERWORLD)
        || !SpaceCells.hasCells(p.level())) return false;
    var cell =
        net.neoforged.fml.ModList.get().isLoaded("sable")
            ? io.github.astelev.around_planet.compat.ManeuverAccess.focus(p)
            : SpaceCells.get(p.serverLevel()).all().stream()
                .filter(c -> c.contains(p.getX(), p.getY(), p.getZ()))
                .findFirst()
                .orElse(null);
    return cell != null && SpaceOrbitData.get(p.server).reentry(cell.id()).isPresent();
  }

  public static boolean active(Player p) {
    return NAPS.containsKey(p);
  }

  public static boolean suppressRespawn(ServerPlayer p) {
    return STARTING.get() == p;
  }

  public static AutoCloseable starting(ServerPlayer p) {
    var old = STARTING.get();
    if (location(p)) STARTING.set(p);
    return () -> {
      if (old == null) STARTING.remove();
      else STARTING.set(old);
    };
  }

  public static void started(ServerPlayer p) {
    if (!location(p) || !p.isSleeping()) return;
    double exposure = PlayerRadiation.exposure(p);
    NAPS.put(
        p,
        new Nap(
            PlayerRadiation.state(p).dose(),
            exposure,
            RadiationConfig.DECAY.get(),
            exposure < RadiationConfig.SAFE_SLEEP.get()));
  }

  public static long remainingCooldown(ServerPlayer p) {
    return Math.max(
        0, p.getPersistentData().getLong(COOLDOWN) - p.server.overworld().getGameTime());
  }

  @SubscribeEvent
  public static void allow(CanPlayerSleepEvent e) {
    ServerPlayer p = e.getEntity();
    if (!location(p)) return;
    if (enteringAtmosphere(p)) {
      p.displayClientMessage(Component.translatable("around_planet.warp.atmosphere"), true);
      e.setProblem(Player.BedSleepingProblem.OTHER_PROBLEM);
      return;
    }
    var problem = e.getProblem();
    if (problem != null
        && problem != Player.BedSleepingProblem.NOT_POSSIBLE_HERE
        && problem != Player.BedSleepingProblem.NOT_POSSIBLE_NOW) return;
    if (remainingCooldown(p) > 0) {
      p.displayClientMessage(
          Component.translatable("around_planet.sleep.cooldown", (remainingCooldown(p) + 19) / 20),
          true);
      e.setProblem(Player.BedSleepingProblem.OTHER_PROBLEM);
      return;
    }
    if (!p.isAlive() || p.isSleeping()) {
      e.setProblem(Player.BedSleepingProblem.OTHER_PROBLEM);
      return;
    }
    var state = e.getState();
    if (!state.hasProperty(HorizontalDirectionalBlock.FACING)) return;
    var direction = state.getValue(HorizontalDirectionalBlock.FACING);
    var access = (OrbitalBedAccess) p;
    if (!access.planet$bedInRange(e.getPos(), direction)) {
      e.setProblem(Player.BedSleepingProblem.TOO_FAR_AWAY);
      return;
    }
    if (access.planet$bedBlocked(e.getPos(), direction)) {
      e.setProblem(Player.BedSleepingProblem.OBSTRUCTED);
      return;
    }
    BlockPos b = e.getPos();
    if (!p.isCreative()
        && !p.level()
            .getEntitiesOfClass(
                Monster.class,
                new AABB(
                    b.getX() - 8,
                    b.getY() - 5,
                    b.getZ() - 8,
                    b.getX() + 8,
                    b.getY() + 5,
                    b.getZ() + 8),
                m -> m.isPreventingPlayerRest(p))
            .isEmpty()) {
      e.setProblem(Player.BedSleepingProblem.NOT_SAFE);
      return;
    }
    e.setProblem(null);
  }

  @SubscribeEvent
  public static void continuing(CanContinueSleepingEvent e) {
    if (e.getEntity() instanceof ServerPlayer p
        && active(p)
        && e.getProblem() == Player.BedSleepingProblem.NOT_POSSIBLE_NOW)
      e.setContinueSleeping(true);
  }

  /** Called only once vanilla's sleeping percentage and deep-sleep delay have been met. */
  public static OptionalLong finish(ServerLevel level) {
    var sleepers = level.players().stream().filter(Player::isSleeping).toList();
    if (sleepers.stream().noneMatch(OrbitalSleep::active)) return OptionalLong.empty();
    if (sleepers.stream().anyMatch(p -> active(p) && (!location(p) || enteringAtmosphere(p)))) {
      for (var p : sleepers) NAPS.remove(p);
      return OptionalLong.of(level.getDayTime());
    }
    long requested =
        Math.max(
            1,
            Math.round(PlanetDaylight.periodSeconds() * 20 * RadiationConfig.SLEEP_FRACTION.get()));
    var result = SpaceTimeWarp.advance(level.getServer(), requested);
    for (var p : sleepers) {
      Nap nap = NAPS.remove(p);
      if (nap == null) continue;
      if (result.ticks() <= 0) {
        p.displayClientMessage(
            Component.translatable(
                "around_planet.sleep.limited", Component.translatable(result.limit())),
            true);
        continue;
      }
      p.getPersistentData()
          .putLong(
              COOLDOWN,
              level.getServer().overworld().getGameTime()
                  + 20L * RadiationConfig.SLEEP_COOLDOWN.get());
      if (RadiationConfig.ENABLED.get() && !p.isCreative() && !p.isSpectator()) {
        if (nap.safe && PlayerRadiation.exposure(p) < RadiationConfig.SAFE_SLEEP.get())
          PlayerRadiation.recover(p, RadiationConfig.SLEEP.get());
        else
          PlayerRadiation.dose(
              p,
              PlayerRadiation.state(p).dose()
                  + RadiationDose.sleepDelta(nap.dose, nap.exposure, nap.decay, result.ticks()));
      }
      var message = Component.translatable("around_planet.sleep.advanced", result.ticks() / 20);
      if (!result.limit().isEmpty())
        message.append("; ").append(Component.translatable(result.limit()));
      p.displayClientMessage(message, true);
    }
    // advance() already moved the overworld clock; vanilla must not overwrite it with local dawn.
    return OptionalLong.of(level.getDayTime());
  }

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) {
    if (e.getEntity() instanceof ServerPlayer p) {
      if (p.isSleeping() && active(p) && (!location(p) || enteringAtmosphere(p)))
        p.stopSleepInBed(true, true);
      if (!p.isSleeping()) NAPS.remove(p);
    }
  }

  @SubscribeEvent
  public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
    NAPS.remove(e.getEntity());
  }

  @SubscribeEvent
  public static void clone(PlayerEvent.Clone e) {
    long until = e.getOriginal().getPersistentData().getLong(COOLDOWN);
    if (until > 0) e.getEntity().getPersistentData().putLong(COOLDOWN, until);
  }

  private OrbitalSleep() {}
}
