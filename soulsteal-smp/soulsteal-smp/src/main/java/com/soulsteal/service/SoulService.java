package com.soulsteal.service;

import com.soulsteal.core.Tier;
import com.soulsteal.data.Database;
import com.soulsteal.data.PlayerData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.SQLException;
import java.util.*;

/** Fragment ledger: every soul change goes through apply() and is written to the audit ledger. */
public final class SoulService {
    private final JavaPlugin plugin;
    private final Database db;
    private Settings settings;
    private TierService tiers;
    private final Map<UUID, PlayerData> cache = new HashMap<>();

    public SoulService(JavaPlugin plugin, Database db, Settings settings) {
        this.plugin = plugin;
        this.db = db;
        this.settings = settings;
    }

    public void setTiers(TierService tiers) { this.tiers = tiers; }
    public void setSettings(Settings s) { this.settings = s; }
    public Settings settings() { return settings; }
    public Database db() { return db; }

    public PlayerData get(UUID id) {
        PlayerData d = cache.get(id);
        if (d != null) return d;
        try {
            d = db.load(id);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        if (d != null) cache.put(id, d);
        return d;
    }

    public PlayerData getOrCreate(Player p) {
        PlayerData d = get(p.getUniqueId());
        if (d != null) return d;
        long now = System.currentTimeMillis();
        d = new PlayerData(p.getUniqueId());
        d.name = p.getName();
        d.fragments = settings.startFragments;
        d.firstSeen = now;
        d.lastActivity = now;
        cache.put(d.uuid, d);
        save(d);
        return d;
    }

    public void unload(UUID id) {
        PlayerData d = cache.remove(id);
        if (d != null) save(d);
    }

    public Collection<PlayerData> cached() { return cache.values(); }

    public void save(PlayerData d) {
        try {
            db.save(d);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void addPair(UUID killer, UUID victim, long ts) {
        try {
            db.addPair(killer, victim, ts);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public int souls(PlayerData d) { return Tier.soulsOf(d.fragments); }

    /**
     * Change a player's Fragments, clamped to the Void floor. Writes the ledger, handles Threshold Shield,
     * Void entry and refreshes the player's tier display. Returns the actual change.
     */
    public int apply(PlayerData d, int delta, String reason, UUID other) {
        int before = d.fragments;
        int target = Math.max(before + delta, settings.voidFloorFragments);
        int actual = target - before;
        if (actual == 0) return 0;
        long now = System.currentTimeMillis();
        d.fragments = target;
        int bs = Tier.soulsOf(before), as = Tier.soulsOf(target);
        if (as == 0 && bs != 0) d.thresholdUntil = now + settings.thresholdMs;
        if (bs == 0 && as != 0) d.lingering = false;
        if (bs >= 0 && as < 0) enterVoid(d, now);
        try {
            db.ledger(now, d.uuid, actual, before, target, reason, other == null ? "" : other.toString());
            db.save(d);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        if (tiers != null) tiers.refresh(d.uuid);
        return actual;
    }

    private void enterVoid(PlayerData d, long now) {
        d.blight += settings.entryBlight;
        boolean shroud = now - d.shroudLastGranted >= settings.shroudCooldownMs;
        if (shroud) {
            d.shroudUntil = now + settings.shroudMs;
            d.shroudLastGranted = now;
        }
        Player p = Bukkit.getPlayer(d.uuid);
        if (p != null) {
            p.sendMessage(Component.text("You have entered the Void. You gained " + settings.entryBlight + " Blight."
                    + (shroud ? " Descent Shroud: you cannot lose souls for 24 hours." : ""), NamedTextColor.DARK_RED));
        }
    }

    /** Run several changes atomically; on failure, roll back the DB and reload affected cached players. */
    public boolean transaction(Runnable r) {
        try {
            db.begin();
            r.run();
            db.commit();
            return true;
        } catch (Exception e) {
            db.rollback();
            plugin.getLogger().severe("Soul transaction failed and was rolled back: " + e);
            for (UUID id : new ArrayList<>(cache.keySet())) {
                cache.remove(id);
                get(id);
                if (tiers != null) tiers.refresh(id);
            }
            return false;
        }
    }

    /** Daily Soul Seed payouts, Crown Upkeep and Void Drift, with catch-up for time spent offline. */
    public void maintenance(PlayerData d, long now) {
        int guard = 0;
        while (d.seedDaysLeft > 0 && d.seedNext <= now && guard++ < 10) {
            apply(d, 1, "SOUL_SEED", null);
            d.seedDaysLeft--;
            d.seedNext += 86_400_000L;
        }
        guard = 0;
        while (guard++ < 60) {
            int souls = Tier.soulsOf(d.fragments);
            Tier t = Tier.of(souls);
            long grace;
            if (t == Tier.OVERLORD) grace = settings.overlordGraceMs;
            else if (t.isVoid() && souls > -10) grace = settings.voidGraceMs;
            else break;
            long due = Math.max(d.lastActivity + grace, d.lastUpkeep + settings.upkeepIntervalMs);
            if (due > now) break;
            apply(d, -1, t == Tier.OVERLORD ? "CROWN_UPKEEP" : "VOID_DRIFT", null);
            d.lastUpkeep = due;
        }
        save(d);
    }
}
