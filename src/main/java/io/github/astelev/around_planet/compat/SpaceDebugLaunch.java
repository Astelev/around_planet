package io.github.astelev.around_planet.compat;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import io.github.astelev.around_planet.PlanetConfig;
import io.github.astelev.around_planet.space.*;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.level.Level;

/** Debug requests use the ordinary complete-assembly transfer and asynchronous destination gate. */
public final class SpaceDebugLaunch {
  public record Request(UUID player, double altitude, Double speed, long expires) {}

  private static final Map<ServerLevel, Map<UUID, Request>> REQUESTS = new IdentityHashMap<>();

  static UUID key(List<ServerSubLevel> ships) {
    return ships.stream().map(ServerSubLevel::getUniqueId).min(UUID::compareTo).orElseThrow();
  }

  public static void request(ServerPlayer player, double altitude, Double speed) {
    var level = player.serverLevel();
    if (!PlanetConfig.ENABLED.get() || !PlanetConfig.SPACE.get())
      throw new IllegalArgumentException("around_planet.launch.disabled");
    boolean moon = level.dimension().equals(MoonSurface.dimension())||level.dimension().equals(MarsSurface.dimension());
    if (!moon && !level.dimension().equals(Level.OVERWORLD))
      throw new IllegalArgumentException("around_planet.launch.dimension");
    if (moon && !DimensionalTransfers.available())
      throw new IllegalArgumentException("around_planet.launch.dimensional");
    double minimum =
        moon
            ? PlanetConfig.MOON_LANDING.get() + 200
            : Math.max(PlanetConfig.SPACE_ENTRY.get(), SpaceAtmosphere.model().top()) + 100;
    if (!Double.isFinite(altitude)
        || altitude < minimum
        || altitude > 1e7
        || speed != null && (!Double.isFinite(speed) || speed < 0 || speed > 100000))
      throw new IllegalArgumentException("around_planet.launch.parameters");
    var body = SablePassengers.ship(player);
    if (!(body instanceof ServerSubLevel ship))
      throw new IllegalArgumentException("around_planet.launch.ship");
    if (SpaceCells.containsShip(level, ship.getUniqueId()) || SpaceDormant.bound(ship))
      throw new IllegalArgumentException("around_planet.launch.already");
    if(!player.isPassenger() && !(player instanceof net.neoforged.neoforge.common.util.FakePlayer)
        && !player.connection.hasChannel(io.github.astelev.around_planet.network.SpaceTransferBarrier.Prepare.TYPE))
      throw new IllegalArgumentException("around_planet.launch.client");
    var c = SubLevelContainer.getContainer(level);
    var group =
        ShipAssemblies.groups(level, c.getAllSubLevels()).stream()
            .filter(g -> g.ships().contains(ship))
            .findFirst()
            .orElseThrow();
    if (group.anchored() || group.ships().size() > 256)
      throw new IllegalArgumentException("around_planet.launch.anchored");
    REQUESTS
        .computeIfAbsent(level, k -> new HashMap<>())
        .put(
            key(group.ships()),
            new Request(player.getUUID(), altitude, speed, level.getGameTime() + 600));
  }

  static void tick(ServerLevel level) {
    var requests = REQUESTS.get(level);
    if (requests == null) return;
    requests
        .entrySet()
        .removeIf(
            e -> {
              if (e.getValue().expires() >= level.getGameTime()) return false;
              var player = level.getServer().getPlayerList().getPlayer(e.getValue().player());
              if (player != null)
                player.sendSystemMessage(Component.translatable("around_planet.launch.timeout"));
              return true;
            });
  }

  static Request pending(ServerLevel level, List<ServerSubLevel> ships) {
    var requests = REQUESTS.get(level);
    return requests == null ? null : requests.get(key(ships));
  }

  static void finish(
      ServerLevel source,
      ServerLevel space,
      List<ServerSubLevel> ships,
      SpaceCells.Cell cell,
      Request request) {
    var data = SpaceOrbitData.get(space.getServer());
    var sys = data.system();
    boolean mars=source.dimension().equals(MarsSurface.dimension());boolean moon = source.dimension().equals(MoonSurface.dimension())||mars;
    var planet =
        moon
            ? (mars?MarsSurface.geometry(sys):MoonSurface.geometry(sys))
            : new PlanetScale(PlanetConfig.PLANET_SIZE.get()).geometry();
    var frame =
        moon
            ? BodyRotation.at(sys,mars?CelestialSystem.MARS:CelestialSystem.MOON,space.getGameTime()).frame(planet,cell.originX(),cell.originZ())
            : PlanetDaylight.spin(space).frame(planet, cell.originX(), cell.originZ());
    double mu =
        moon ? (mars?sys.marsMu():sys.moonMu()) : PlanetConfig.SPACE_GRAVITY.get() * planet.radius() * planet.radius();
    double speed =
        request.speed() == null
            ? Math.sqrt(mu / (planet.radius() + request.altitude()))
            : request.speed();
    var position = frame.up().scale(planet.radius() + request.altitude());
    data.put(
        cell.id(),
        new SpaceTrajectory(
            mars?CelestialSystem.MARS:moon ? CelestialSystem.MOON : CelestialSystem.EARTH,
            space.getGameTime(),
            new SpaceState(position, frame.east().scale(speed)),
            mu));
    SpaceReentry.entered(space, cell.id(), position);
    var requests = REQUESTS.get(source);
    if (requests != null) requests.remove(key(ships));
    var player = space.getServer().getPlayerList().getPlayer(request.player());
    if (player != null)
      player.sendSystemMessage(
          Component.translatable(
              "around_planet.launch.done",
              String.format(Locale.ROOT, "%.0f", request.altitude()),
              String.format(Locale.ROOT, "%.2f", speed)));
  }

  public static void clear(ServerLevel level) {
    REQUESTS.remove(level);
  }

  private SpaceDebugLaunch() {}
}
