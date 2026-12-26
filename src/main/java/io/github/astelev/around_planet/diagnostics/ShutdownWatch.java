package io.github.astelev.around_planet.diagnostics;

import io.github.astelev.around_planet.AroundPlanet;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

/**
 * Read-only shutdown sampling; never skips saving, completes futures or interrupts game threads.
 */
public final class ShutdownWatch {
  public static AutoCloseable start() {
    if (!SeamDiagnostics.enabled()) return () -> {};
    Thread server = Thread.currentThread();
    long start = System.nanoTime();
    var worker =
        Executors.newSingleThreadScheduledExecutor(
            r -> {
              var t = new Thread(r, "around-planet-shutdown-watch");
              t.setDaemon(true);
              return t;
            });
    worker.scheduleAtFixedRate(
        () -> {
          AroundPlanet.LOGGER.warn(
              "[AP-SHUTDOWN] elapsedMs={} thread={} serverState={} stack={}",
              (System.nanoTime() - start) / 1_000_000,
              server.getName(),
              server.getState(),
              stack(server.getStackTrace(), 36));
          Thread.getAllStackTraces().entrySet().stream()
              .filter(e -> e.getKey() != server && e.getKey() != Thread.currentThread())
              .filter(
                  e ->
                      e.getKey()
                          .getName()
                          .matches(
                              "(?i).*(chunk|worldgen|light|io-worker|worker-main|region|sable|physics|file-io).*"))
              .sorted(
                  Comparator.<Map.Entry<Thread, StackTraceElement[]>>comparingInt(
                          e ->
                              e.getKey().getState() == Thread.State.RUNNABLE
                                      || e.getKey().getState() == Thread.State.BLOCKED
                                  ? 0
                                  : 1)
                      .thenComparing(e -> e.getKey().getName()))
              .limit(10)
              .forEach(
                  e ->
                      AroundPlanet.LOGGER.warn(
                          "[AP-SHUTDOWN] worker={} state={} stack={}",
                          e.getKey().getName(),
                          e.getKey().getState(),
                          stack(e.getValue(), 12)));
        },
        5,
        5,
        TimeUnit.SECONDS);
    return worker::shutdownNow;
  }

  private static String stack(StackTraceElement[] elements, int limit) {
    return Arrays.stream(elements)
        .limit(limit)
        .map(Object::toString)
        .collect(Collectors.joining(" <- "));
  }

  private ShutdownWatch() {}
}
