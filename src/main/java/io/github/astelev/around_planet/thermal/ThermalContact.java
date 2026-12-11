package io.github.astelev.around_planet.thermal;
/** Celsius temperature and heat capacity in TUE/K. Identity is the actual buffer, never a pipe. */
public interface ThermalContact {
 double value();
 void set(double value);
 default boolean foreign(){return false;}
 default double capacity(){return 1;}
 default Object identity(){return this;}
}
