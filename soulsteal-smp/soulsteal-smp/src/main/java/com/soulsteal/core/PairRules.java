package com.soulsteal.core;

import java.util.Collection;

/** Kill-trading limit (GDD 8.1): once per 6h and twice per 24h per pair, counted in both directions. */
public final class PairRules {
    private PairRules() {}

    /** @param pairTransferTimes epoch millis of earlier transfers between this pair, either direction */
    public static boolean canTransfer(Collection<Long> pairTransferTimes, long now,
                                      long cooldownMs, int maxPerDay) {
        int inDay = 0;
        for (long t : pairTransferTimes) {
            long age = now - t;
            if (age < cooldownMs) return false;
            if (age < 24L * 60 * 60 * 1000) inDay++;
        }
        return inDay < maxPerDay;
    }
}
