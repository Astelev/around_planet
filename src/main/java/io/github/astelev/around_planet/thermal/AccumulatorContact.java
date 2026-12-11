package io.github.astelev.around_planet.thermal;

/** Small network port, separate from the controller's isolated high-capacity storage. */
interface AccumulatorContact extends ThermalContact {
  ThermalAccumulatorBlockEntity owner();
}
