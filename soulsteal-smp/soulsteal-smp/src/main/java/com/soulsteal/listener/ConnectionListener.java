package com.soulsteal.listener;

import com.soulsteal.data.PlayerData;
import com.soulsteal.service.CombatTagService;
import com.soulsteal.service.SoulService;
import com.soulsteal.service.TierService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class ConnectionListener implements Listener {
    private final JavaPlugin plugin;
    private final SoulService souls;
    private final TierService tiers;
    private final CombatTagService tags;

    public ConnectionListener(JavaPlugin plugin, SoulService souls, TierService tiers, CombatTagService tags) {
        this.plugin = plugin;
        this.souls = souls;
        this.tiers = tiers;
        this.tags = tags;
    }

    public void onlineSetup(Player p) {
        PlayerData d = souls.getOrCreate(p);
        d.name = p.getName();
        if (p.getAddress() != null) d.lastIp = p.getAddress().getAddress().getHostAddress();
        souls.maintenance(d, System.currentTimeMillis());
        tiers.refresh(p);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) { onlineSetup(e.getPlayer()); }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        long now = System.currentTimeMillis();
        // Combat logging: die now so the death is credited to the last attacker.
        if (souls.settings().killOnLogout && tags.tagged(p.getUniqueId(), now) && !p.isDead()) {
            p.setHealth(0);
        }
        tiers.cleanup(p);
        souls.unload(p.getUniqueId());
        tags.clear(p.getUniqueId());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        plugin.getServer().getScheduler().runTask(plugin, () -> tiers.refresh(p));
    }
}
