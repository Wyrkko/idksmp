package com.soulsteal.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GDD section 11 worked examples as tests. */
class TransferCalculatorTest {
    private final TransferCalculator.Params p = new TransferCalculator.Params();

    private static int f(int souls) { return souls * 5; }

    @Test void example1Standard() {
        Transfer t = TransferCalculator.compute(f(12), f(11), true, true, p);
        assertEquals(Transfer.Kind.STANDARD, t.kind());
        assertEquals(5, t.victimLoss());
        assertEquals(5, t.killerGain());
    }

    @Test void example2Bullying() {
        Transfer t = TransferCalculator.compute(f(28), f(6), true, true, p);
        assertEquals(Transfer.Kind.BULLY, t.kind());
        assertEquals(2, t.victimLoss());
        assertEquals(28, Tier.soulsOf(f(28) + t.killerGain()));
        assertEquals(5, Tier.soulsOf(f(6) - t.victimLoss()));
    }

    @Test void example3GiantSlayer() {
        Transfer t = TransferCalculator.compute(f(3), f(22), true, true, p);
        assertEquals(Transfer.Kind.GIANT_SLAYER, t.kind());
        assertEquals(5, t.victimLoss());
        assertEquals(8, t.killerGain());
        assertEquals(3, t.created());
    }

    @Test void giantSlayerDailyCap() {
        Transfer t = TransferCalculator.compute(f(3), f(22), false, true, p);
        assertEquals(5, t.killerGain());
        assertEquals(0, t.created());
    }

    @Test void example6PurgeReward() {
        Transfer t = TransferCalculator.compute(f(15), f(-3), true, true, p);
        assertEquals(Transfer.Kind.PURGE, t.kind());
        assertEquals(3, t.killerGain());
    }

    @Test void voidFloor() {
        assertEquals(0, TransferCalculator.compute(f(10), -54, true, true, p).victimLoss());
        assertEquals(2, TransferCalculator.compute(f(-10), -52, true, true, p).victimLoss());
    }

    @Test void tiersAndTruncation() {
        assertEquals(3, Tier.soulsOf(19));
        assertEquals(0, Tier.soulsOf(-2));
        assertEquals(Tier.STABLE, Tier.of(10));
        assertEquals(Tier.DAMNED, Tier.of(-6));
        assertEquals(Tier.ERASED, Tier.of(-11));
        assertEquals(30, Tier.maxHealth(80));
    }

    @Test void pairRules() {
        long h = 3600_000L, now = 100 * h;
        assertTrue(PairRules.canTransfer(List.of(), now, 6 * h, 2));
        assertFalse(PairRules.canTransfer(List.of(now - 3 * h), now, 6 * h, 2));
        assertFalse(PairRules.canTransfer(List.of(now - 7 * h, now - 14 * h), now, 6 * h, 2));
        assertTrue(PairRules.canTransfer(List.of(now - 30 * h), now, 6 * h, 2));
    }
}
