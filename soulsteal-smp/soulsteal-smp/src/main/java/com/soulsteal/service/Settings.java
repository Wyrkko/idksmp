package com.soulsteal.service;

import com.soulsteal.core.TransferCalculator;
import org.bukkit.configuration.file.FileConfiguration;

/** Typed view over config.yml (GDD 8.2 tuning knobs). */
public final class Settings {
    public final int startFragments;
    public final TransferCalculator.Params calc = new TransferCalculator.Params();
    public final int giantDailyCap, purgeDailyCap;
    public final long tagMs;
    public final boolean killOnLogout;
    public final long respawnWardMs, bullyWardMs, anchoredExtraMs;
    public final long newcomerTicks, thresholdMs, shroudMs, shroudCooldownMs;
    public final long pairCooldownMs;
    public final int pairMaxPerDay;
    public final boolean blockSameIp;
    public final long overlordGraceMs, voidGraceMs, upkeepIntervalMs;
    public final int entryBlight, voidFloorFragments;
    public final long lastStandCdMs, secondBreathCdMs;
    public final boolean beaconEnabled;
    public final long beaconIntervalTicks;
    public final int beaconBlur;

    public Settings(FileConfiguration c) {
        int fps = Math.max(1, c.getInt("fragments-per-soul", 5));
        calc.fragmentsPerSoul = fps;
        startFragments = c.getInt("start-souls", 10) * fps;
        calc.gapThreshold = c.getInt("soul-gap.threshold", 10);
        calc.bullyFragments = c.getInt("soul-gap.bully-fragments", 2);
        calc.giantSlayerBonus = c.getInt("soul-gap.giant-slayer-bonus", 3);
        calc.purgeReward = c.getInt("soul-gap.purge-reward", 3);
        giantDailyCap = c.getInt("soul-gap.giant-slayer-daily-cap", 4);
        purgeDailyCap = c.getInt("soul-gap.purge-daily-cap", 3);
        int floorSouls = c.getInt("void.floor-souls", -10);
        // -10 souls means Fragments down to -54 (truncation toward zero); -55 would be -11 souls (Erasure).
        voidFloorFragments = (floorSouls - 1) * fps + 1;
        calc.floorFragments = voidFloorFragments;
        entryBlight = c.getInt("void.entry-blight", 8);

        tagMs = c.getLong("combat.tag-seconds", 30) * 1000;
        killOnLogout = c.getBoolean("combat.kill-on-logout", true);
        respawnWardMs = c.getLong("ward.respawn-seconds", 180) * 1000;
        bullyWardMs = c.getLong("ward.bully-seconds", 600) * 1000;
        anchoredExtraMs = c.getLong("ward.anchored-extra-seconds", 120) * 1000;

        newcomerTicks = c.getLong("protections.newcomer-hours", 3) * 3600L * 20L;
        thresholdMs = c.getLong("protections.threshold-hours", 24) * 3600_000L;
        shroudMs = c.getLong("protections.shroud-hours", 24) * 3600_000L;
        shroudCooldownMs = c.getLong("protections.shroud-cooldown-days", 7) * 86_400_000L;

        pairCooldownMs = c.getLong("pair.cooldown-hours", 6) * 3600_000L;
        pairMaxPerDay = c.getInt("pair.max-per-day", 2);
        blockSameIp = c.getBoolean("pair.block-same-ip", true);

        overlordGraceMs = c.getLong("upkeep.overlord-grace-hours", 48) * 3600_000L;
        voidGraceMs = c.getLong("upkeep.void-grace-hours", 72) * 3600_000L;
        upkeepIntervalMs = c.getLong("upkeep.interval-hours", 24) * 3600_000L;

        lastStandCdMs = c.getLong("passives.last-stand-cooldown-seconds", 600) * 1000;
        secondBreathCdMs = c.getLong("passives.second-breath-cooldown-seconds", 600) * 1000;

        beaconEnabled = c.getBoolean("beacon.enabled", true);
        beaconIntervalTicks = c.getLong("beacon.interval-minutes", 10) * 60L * 20L;
        beaconBlur = c.getInt("beacon.blur-blocks", 200);
    }
}
