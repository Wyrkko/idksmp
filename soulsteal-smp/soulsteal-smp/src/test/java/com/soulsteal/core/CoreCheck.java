package com.soulsteal.core;

import java.util.List;

/** Dependency-free checks of GDD sections 2, 4, 6 and 11 (also mirrored in JUnit tests). */
public class CoreCheck {
    static int fails = 0;
    static void eq(String name, Object a, Object b) {
        if (!a.equals(b)) { fails++; System.out.println("FAIL " + name + ": expected " + b + " got " + a); }
        else System.out.println("ok   " + name);
    }
    static int F(double souls) { return (int) Math.round(souls * 5); }

    public static void main(String[] args) {
        TransferCalculator.Params p = new TransferCalculator.Params();

        // truncation toward zero
        eq("3.8 souls -> 3", Tier.soulsOf(19), 3);
        eq("-0.4 souls -> 0", Tier.soulsOf(-2), 0);
        eq("-1.0 -> -1", Tier.soulsOf(-5), -1);

        // tiers
        eq("tier 10", Tier.of(10), Tier.STABLE);
        eq("tier 9", Tier.of(9), Tier.FADING);
        eq("tier 0", Tier.of(0), Tier.SOULLESS);
        eq("tier -6", Tier.of(-6), Tier.DAMNED);
        eq("tier -11", Tier.of(-11), Tier.ERASED);
        eq("hp 20 souls", Tier.maxHealth(20), 24);
        eq("hp 50 souls", Tier.maxHealth(50), 30);
        eq("hp 80 souls capped", Tier.maxHealth(80), 30);
        eq("rank 28", Tier.rank(28), "II");
        eq("rank -8", Tier.rank(-8), "VIII");
        eq("heal -1", Math.round(Tier.healingMultiplier(-1) * 100), 90L);
        eq("heal -5", Math.round(Tier.healingMultiplier(-5) * 100), 70L);
        eq("lifesteal -6", Math.round(Tier.lifesteal(-6) * 100), 12L);
        eq("lifesteal -10", Math.round(Tier.lifesteal(-10) * 100), 20L);

        // Example 1: Alex 12 kills Bri 11 -> 5 fragments
        Transfer t = TransferCalculator.compute(F(12), F(11), true, true, p);
        eq("ex1 loss", t.victimLoss(), 5); eq("ex1 gain", t.killerGain(), 5);
        eq("ex1 kind", t.kind(), Transfer.Kind.STANDARD);

        // Example 2: Cole 28 kills Dee 6 -> 2 fragments; 28.4 and 5.6
        t = TransferCalculator.compute(F(28), F(6), true, true, p);
        eq("ex2 loss", t.victimLoss(), 2); eq("ex2 gain", t.killerGain(), 2);
        eq("ex2 kind", t.kind(), Transfer.Kind.BULLY);
        eq("ex2 cole stays 28", Tier.soulsOf(F(28) + 2), 28);
        eq("ex2 dee stays 5", Tier.soulsOf(F(6) - 2), 5);

        // Example 3: Eli 3 kills Fay 22 -> Fay -5, Eli +8 (1.6 souls)
        t = TransferCalculator.compute(F(3), F(22), true, true, p);
        eq("ex3 loss", t.victimLoss(), 5); eq("ex3 gain", t.killerGain(), 8);
        eq("ex3 created", t.created(), 3); eq("ex3 kind", t.kind(), Transfer.Kind.GIANT_SLAYER);
        eq("ex3 eli 4.6", F(3) + t.killerGain(), 23); // 23 fragments = 4.6 souls

        // Giant Slayer daily cap exhausted: only the standard 5
        t = TransferCalculator.compute(F(3), F(22), false, true, p);
        eq("slayer capped gain", t.killerGain(), 5); eq("slayer capped created", t.created(), 0);

        // Example 6: Jax 15 kills Ivy -3 -> Ivy loses (gap 18 -> bully 2), Jax gets purge 3 only
        t = TransferCalculator.compute(F(15), F(-3), true, true, p);
        eq("ex6 kind", t.kind(), Transfer.Kind.PURGE);
        eq("ex6 loss", t.victimLoss(), 2); eq("ex6 gain", t.killerGain(), 3);
        t = TransferCalculator.compute(F(15), F(-3), true, false, p);
        eq("purge capped gain", t.killerGain(), 0);

        // 6.7: 30-soul Overlord vs -7 Damned: gap 37, only 2 fragments move
        t = TransferCalculator.compute(F(30), F(-7), true, true, p);
        eq("6.7 loss", t.victimLoss(), 2);

        // Void killer (Siphon default): Gus -1 kills Hal 10 -> gap -11 = Giant Slayer
        t = TransferCalculator.compute(F(-1), F(10), true, true, p);
        eq("void killer slayer", t.kind(), Transfer.Kind.GIANT_SLAYER);
        // Gus -1 kills Hal at -1 (void vs void, gap 0): standard siphon
        t = TransferCalculator.compute(F(-1), F(-1), true, true, p);
        eq("void vs void", t.kind(), Transfer.Kind.STANDARD);

        // floor: victim at -54 fragments cannot lose more
        t = TransferCalculator.compute(F(10), -54, true, true, p);
        eq("floor loss", t.victimLoss(), 0);
        t = TransferCalculator.compute(F(-10), -52, true, true, p);
        eq("floor partial", t.victimLoss(), 2);

        // pair rules
        long h = 3600_000L, now = 100 * h;
        eq("pair none", PairRules.canTransfer(List.of(), now, 6 * h, 2), true);
        eq("pair 3h ago", PairRules.canTransfer(List.of(now - 3 * h), now, 6 * h, 2), false);
        eq("pair 7h ago", PairRules.canTransfer(List.of(now - 7 * h), now, 6 * h, 2), true);
        eq("pair twice in 24h", PairRules.canTransfer(List.of(now - 7 * h, now - 14 * h), now, 6 * h, 2), false);
        eq("pair 30h ago", PairRules.canTransfer(List.of(now - 30 * h, now - 31 * h), now, 6 * h, 2), true);

        System.out.println(fails == 0 ? "\nALL PASSED" : "\n" + fails + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
