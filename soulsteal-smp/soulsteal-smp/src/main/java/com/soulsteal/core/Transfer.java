package com.soulsteal.core;

/**
 * Result of the Soul Gap calculation. All amounts are in Fragments.
 *
 * @param victimLoss  Fragments removed from the victim
 * @param killerGain  Fragments given to the killer (includes any server-created bonus)
 * @param created     Fragments created by the server (Giant Slayer bonus or Purge Reward). Counts as inflation.
 * @param kind        which rule applied
 */
public record Transfer(int victimLoss, int killerGain, int created, Kind kind) {
    public enum Kind { STANDARD, BULLY, GIANT_SLAYER, PURGE }
}
