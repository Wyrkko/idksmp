package com.soulsteal.listener;

import com.soulsteal.core.Tier;
import com.soulsteal.data.PlayerData;
import com.soulsteal.service.CombatTagService;
import com.soulsteal.service.SoulService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;

/** Combat tags, Respawn Ward breaking and Damned lifesteal. */
public final class CombatListener implements Listener {
    private final SoulService souls;
    private final CombatTagService tags;

    public CombatListener(SoulService souls, CombatTagService tags) {
        this.souls = souls;
        this.tags = tags;
    }

    static Player attackerOf(Entity d) {
        if (d instanceof Player p) return p;
        if (d instanceof Projectile pr && pr.getShooter() instanceof Player p) return p;
        if (d instanceof TNTPrimed t && t.getSource() instanceof Player p) return p;
        if (d instanceof Tameable t && t.getOwner() instanceof Player p) return p;
        return null;
    }

    private static boolean excluded(Player p) {
        return p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim)) return;
        Player attacker = attackerOf(e.getDamager());
        if (attacker == null || attacker.equals(victim)) return;
        if (excluded(attacker) || excluded(victim)) return;
        long now = System.currentTimeMillis();

        PlayerData ad = souls.getOrCreate(attacker);
        if (ad.wardUntil > now) {
            ad.wardUntil = 0;
            souls.save(ad);
            attacker.sendMessage(Component.text("Your Respawn Ward broke because you attacked a player.", NamedTextColor.YELLOW));
        }
        tags.hit(attacker, victim, now);

        double steal = Tier.lifesteal(Tier.soulsOf(ad.fragments));
        if (steal > 0) attacker.heal(e.getFinalDamage() * steal, EntityRegainHealthEvent.RegainReason.CUSTOM);
    }
}
