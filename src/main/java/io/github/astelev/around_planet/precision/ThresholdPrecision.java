package io.github.astelev.around_planet.precision;

/** Optional Create bridge; safe to load without Create. */
public interface ThresholdPrecision {
    String KEY = "AroundPlanetPrecision";
    boolean around_planet$precise();
    void around_planet$precise(boolean value);
}
