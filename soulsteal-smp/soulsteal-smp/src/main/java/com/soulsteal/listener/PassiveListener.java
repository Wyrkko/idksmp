package com.soulsteal.listener;

import com.soulsteal.core.Tier;
import com.soulsteal.data.PlayerData;
import com.soulsteal.service.SoulService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Tier passives that need no Resonance: Last Stand, Second Breath and Void healing changes. */
public final class PassiveListener implements Listener {
    private final JavaPlugin plugin;
    private final SoulService souls;

    public PassiveListener(JavaPlugin plugin, SoulService souls) {
        this.plugin = plugin;
        this.souls = souls;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        PlayerData d = souls.get(p.getUniqueId());
        if (d == null) return;
        long now = System.currentTimeMillis();
        int s = Tier.soulsOf(d.fragments);
        Tier tier = Tier.of(s);
        double after = p.getHealth() - e.getFinalDamage();

        if (tier == Tier.HOLLOW && after <= 0 && now - d.lastStandAt >= souls.settings().lastStandCdMs) {
            d.lastStandAt = now;
            e.setCancelled(true);
            p.setHealth(Math.min(2.0, p.getAttribute(Attribute.MAX_HEALTH).getValue()));
            p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 80, 2));
            p.sendMessage(Component.text("Last Stand! You survive at 2 HP.", NamedTextColor.GRAY));
            return;
        }

        if (tier == Tier.AWAKENED && after > 0
                && after < 0.3 * p.getAttribute(Attribute.MAX_HEALTH).getValue()
                && now - d.secondBreathAt >= souls.settings().secondBreathCdMs) {
            d.secondBreathAt = now;
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1));
                for (PotionEffect fx : p.getActivePotionEffects()) {
                    if (fx.getType().getEffectCategory() == PotionEffectType.Category.HARMFUL) {
                        p.removePotionEffect(fx.getType());
                        break;
                    }
                }
                p.sendMessage(Component.text("Second Breath!", NamedTextColor.AQUA));
            });
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onRegain(EntityRegainHealthEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        PlayerData d = souls.get(p.getUniqueId());
        if (d == null) return;
        int s = Tier.soulsOf(d.fragments);
        Tier tier = Tier.of(s);
        if (tier == Tier.CORRUPTED) {
            e.setAmount(e.getAmount() * Tier.healingMultiplier(s));
        } else if (tier == Tier.DAMNED) {
            switch (e.getRegainReason()) {
                case REGEN, SATIATED, EATING -> e.setCancelled(true);
                default -> { }
            }
        }
    }
}
