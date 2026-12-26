package io.github.astelev.around_planet.compat;

/**
 * Nullable readiness probe; do not call Simple Clouds' throwing pipeline getter before selection.
 */
public interface CloudPipelineState {
  boolean around_planet$hasCloudPipeline();
}
