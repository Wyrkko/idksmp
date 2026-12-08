package com.soulsteal.core;

/** Soul Gap rule (GDD 2.3) plus the Void-victim clarification (GDD 8.0). Pure and unit tested. */
public final class TransferCalculator {

    public static final class Params {
        public int fragmentsPerSoul = 5;
        public int gapThreshold = 10;
        public int bullyFragments = 2;
        public int giantSlayerBonus = 3;
        public int purgeReward = 3;
        /** Lowest Fragment value a victim can be pushed to (Erasure is not built yet). */
        public int floorFragments = -54;
    }

    private TransferCalculator() {}

    /**
     * @param killerFragments        killer's Fragments at the moment of the kill
     * @param victimFragments        victim's Fragments at the moment of the kill
     * @param giantBonusAvailable    killer is under the daily Giant Slayer cap
     * @param purgeAvailable         killer is under the daily Purge Reward cap
     */
    public static Transfer compute(int killerFragments, int victimFragments,
                                   boolean giantBonusAvailable, boolean purgeAvailable, Params p) {
        int killerSouls = Tier.soulsOf(killerFragments);
        int victimSouls = Tier.soulsOf(victimFragments);
        int gap = killerSouls - victimSouls;

        int base;
        Transfer.Kind kind;
        boolean giant = false;
        if (gap >= p.gapThreshold) {
            base = p.bullyFragments;
            kind = Transfer.Kind.BULLY;
        } else if (gap <= -p.gapThreshold) {
            base = p.fragmentsPerSoul;
            kind = Transfer.Kind.GIANT_SLAYER;
            giant = true;
        } else {
            base = p.fragmentsPerSoul;
            kind = Transfer.Kind.STANDARD;
        }

        // The victim cannot be pushed below the floor.
        int loss = Math.max(0, Math.min(base, victimFragments - p.floorFragments));

        // 8.0: killing a Corrupted/Damned player as a positive/Soulless player gives no transferred souls,
        // only the capped, server-created Purge Reward.
        if (victimSouls < 0 && killerSouls >= 0) {
            int purge = purgeAvailable ? p.purgeReward : 0;
            return new Transfer(loss, purge, purge, Transfer.Kind.PURGE);
        }

        int created = (giant && giantBonusAvailable) ? p.giantSlayerBonus : 0;
        return new Transfer(loss, loss + created, created, kind);
    }
}
