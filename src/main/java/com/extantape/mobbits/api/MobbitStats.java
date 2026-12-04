package com.extantape.mobbits.api;

/**
 * A mobbit's strength at a level. {@code healthScale} multiplies the mob's normal max health and {@code speedScale}
 * its speed. {@code damage} is what one hit or shot does: its close-up attack, or the skeleton's arrow, both grown
 * with level; 0 for a mobbit that never fights.
 */
public record MobbitStats(double healthScale, double damage, double speedScale) {}
