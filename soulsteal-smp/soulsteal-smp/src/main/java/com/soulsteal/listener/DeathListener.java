package com.soulsteal.listener;

import com.soulsteal.data.PlayerData;
import com.soulsteal.service.CombatTagService;
import com.soulsteal.service.KillService;
import com.soulsteal.service.SoulService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.UUID;

/**
 * Credits deaths. Any death within the combat tag window is a player kill by the last damager
 * (covers lava, void and fall deaths after PvP, and combat logging).
 */
public final class DeathListener implements Listener {
    private final SoulService souls;
    private final CombatTagService tags;
    private final KillService kills;

    public DeathListener(SoulService souls, CombatTagService tags, KillService kills) {
        this.souls = souls;
        this.tags = tags;
        this.kills = kills;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent e) {
        Player victim = e.getEntity();
        long now = System.currentTimeMillis();
        UUID attackerId = tags.lastAttacker(victim.getUniqueId(), now);
        if (attackerId == null && victim.getKiller() != null) attackerId = victim.getKiller().getUniqueId();
        tags.clear(victim.getUniqueId());

        Player killer = attackerId == null ? null : Bukkit.getPlayer(attackerId);
        if (killer == null || killer.equals(victim)) {
            // Environment or mob death: no soul loss, just a Respawn Ward.
            PlayerData vd = souls.getOrCreate(victim);
            vd.wardUntil = now + souls.settings().respawnWardMs;
            souls.save(vd);
            victim.sendMessage(Component.text("You lost no souls. Respawn Ward active for "
                    + souls.settings().respawnWardMs / 1000 + "s.", NamedTextColor.GRAY));
            return;
        }
        kills.handle(victim, killer, now);
    }
}
