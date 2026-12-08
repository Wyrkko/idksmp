package com.soulsteal.service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 30-second combat tags and last-attacker credit (GDD 2.4). */
public final class CombatTagService {
    private final SoulService souls;
    private final Map<UUID, Long> tagUntil = new HashMap<>();
    private final Map<UUID, UUID> lastAttacker = new HashMap<>();
    private final Map<UUID, Long> lastAttackAt = new HashMap<>();

    public CombatTagService(SoulService souls) { this.souls = souls; }

    public void hit(Player attacker, Player victim, long now) {
        long until = now + souls.settings().tagMs;
        tag(attacker, until, now);
        tag(victim, until, now);
        lastAttacker.put(victim.getUniqueId(), attacker.getUniqueId());
        lastAttackAt.put(victim.getUniqueId(), now);
    }

    private void tag(Player p, long until, long now) {
        Long prev = tagUntil.put(p.getUniqueId(), until);
        if (prev == null || prev < now) {
            p.sendMessage(Component.text("You are in combat. Logging out will kill you.", NamedTextColor.RED));
        }
    }

    public boolean tagged(UUID id, long now) {
        Long t = tagUntil.get(id);
        return t != null && t > now;
    }

    /** The player who last damaged the victim within the tag window, or null. */
    public UUID lastAttacker(UUID victim, long now) {
        Long at = lastAttackAt.get(victim);
        if (at == null || now - at > souls.settings().tagMs) return null;
        return lastAttacker.get(victim);
    }

    public void clear(UUID id) {
        tagUntil.remove(id);
        lastAttacker.remove(id);
        lastAttackAt.remove(id);
    }
}
