package com.soulsteal.core;

/**
 * Soul tiers (GDD sections 4 and 6). Pure logic, no Bukkit dependencies, so it can be unit tested.
 * All "souls" values here are whole souls (Fragments / 5, truncated toward zero).
 */
public enum Tier {
    OVERLORD("Soul Overlord", true),
    AWAKENED("Awakened", true),
    STABLE("Stable", true),
    FADING("Fading", true),
    HOLLOW("Hollow", true),
    SOULLESS("Soulless", true),
    CORRUPTED("Corrupted", false),
    DAMNED("Damned", false),
    ERASED("Erased", false);

    public static final int FRAGMENTS_PER_SOUL = 5;

    private final String display;
    private final boolean ascendantSide;

    Tier(String display, boolean ascendantSide) {
        this.display = display;
        this.ascendantSide = ascendantSide;
    }

    public String display() { return display; }

    /** True for Overlord..Soulless (souls >= 0). */
    public boolean isAscendantSide() { return ascendantSide; }

    public boolean isVoid() { return this == CORRUPTED || this == DAMNED; }

    /** Whole souls from Fragments, truncated toward zero (+3.8 -> 3, -0.4 -> 0). */
    public static int soulsOf(int fragments) {
        return fragments / FRAGMENTS_PER_SOUL; // Java int division truncates toward zero
    }

    public static Tier of(int souls) {
        if (souls >= 20) return OVERLORD;
        if (souls >= 15) return AWAKENED;
        if (souls >= 10) return STABLE;
        if (souls >= 5) return FADING;
        if (souls >= 1) return HOLLOW;
        if (souls == 0) return SOULLESS;
        if (souls >= -5) return CORRUPTED;
        if (souls >= -10) return DAMNED;
        return ERASED;
    }

    /** Max health in half-hearts points (20 = ten hearts). Erased has no body; returns 20. */
    public static int maxHealth(int souls) {
        switch (of(souls)) {
            case OVERLORD: return Math.min(30, 24 + (souls - 20) / 5);
            case AWAKENED: return 22;
            case STABLE: return 20;
            case FADING: return 18;
            case HOLLOW: return 16;
            case SOULLESS: return 18;
            case CORRUPTED: return 18;
            case DAMNED: return 16;
            default: return 20;
        }
    }

    /** Roman numeral suffix: Overlord I-IV, Corrupted I-V, Damned VI-X. Empty for other tiers. */
    public static String rank(int souls) {
        Tier t = of(souls);
        switch (t) {
            case OVERLORD:
                if (souls >= 50) return "IV";
                if (souls >= 35) return "III";
                if (souls >= 25) return "II";
                return "I";
            case CORRUPTED:
            case DAMNED:
                return roman(-souls);
            default:
                return "";
        }
    }

    /** Healing multiplier for Corrupted tiers (-10% at -1 ... -30% at -5). 1.0 elsewhere. */
    public static double healingMultiplier(int souls) {
        if (of(souls) != CORRUPTED) return 1.0;
        return 1.0 - 0.05 * (1 - souls); // -1 -> 0.90, -2 -> 0.85, ... -5 -> 0.70
    }

    /** Damned lifesteal on hit: 12% at -6 rising 2% per level to 20% at -10. */
    public static double lifesteal(int souls) {
        if (of(souls) != DAMNED) return 0.0;
        return 0.12 + 0.02 * (-souls - 6);
    }

    private static String roman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 1 && n <= 10 ? r[n] : String.valueOf(n);
    }
}
