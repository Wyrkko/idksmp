package com.soulsteal;

import com.soulsteal.command.SoulsCommands;
import com.soulsteal.core.Tier;
import com.soulsteal.data.Database;
import com.soulsteal.data.PlayerData;
import com.soulsteal.listener.CombatListener;
import com.soulsteal.listener.ConnectionListener;
import com.soulsteal.listener.DeathListener;
import com.soulsteal.listener.PassiveListener;
import com.soulsteal.service.CombatTagService;
import com.soulsteal.service.KillService;
import com.soulsteal.service.Settings;
import com.soulsteal.service.SoulService;
import com.soulsteal.service.TierService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class SoulStealPlugin extends JavaPlugin {
    private Database db;
    private SoulService souls;
    private TierService tiers;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getDataFolder().mkdirs();
        try {
            db = new Database(new File(getDataFolder(), "souls.db"));
        } catch (Exception e) {
            getLogger().severe("Could not open the SoulSteal database: " + e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        Settings settings = new Settings(getConfig());
        souls = new SoulService(this, db, settings);
        tiers = new TierService(this, souls);
        souls.setTiers(tiers);
        CombatTagService tags = new CombatTagService(souls);
        KillService kills = new KillService(souls);

        ConnectionListener conn = new ConnectionListener(this, souls, tiers, tags);
        getServer().getPluginManager().registerEvents(conn, this);
        getServer().getPluginManager().registerEvents(new CombatListener(souls, tags), this);
        getServer().getPluginManager().registerEvents(new DeathListener(souls, tags, kills), this);
        getServer().getPluginManager().registerEvents(new PassiveListener(this, souls), this);

        SoulsCommands cmds = new SoulsCommands(this, souls);
        for (String c : new String[]{"souls", "crossroads", "soulsadmin"}) {
            getCommand(c).setExecutor(cmds);
            getCommand(c).setTabCompleter(cmds);
        }

        // Players already online (plugin reload).
        for (Player p : Bukkit.getOnlinePlayers()) conn.onlineSetup(p);

        // Crown Upkeep, Void Drift and Soul Seeds every 5 minutes.
        getServer().getScheduler().runTaskTimer(this, () -> {
            long now = System.currentTimeMillis();
            for (Player p : Bukkit.getOnlinePlayers()) {
                PlayerData d = souls.get(p.getUniqueId());
                if (d != null) souls.maintenance(d, now);
            }
        }, 6000L, 6000L);

        // Hunted: Overlord beacon pulses (approximate location, blurred to the configured grid).
        if (settings.beaconEnabled) {
            long period = settings.beaconIntervalTicks;
            getServer().getScheduler().runTaskTimer(this, () -> {
                int blur = Math.max(1, souls.settings().beaconBlur);
                for (Player p : Bukkit.getOnlinePlayers()) {
                    PlayerData d = souls.get(p.getUniqueId());
                    if (d == null || Tier.of(Tier.soulsOf(d.fragments)) != Tier.OVERLORD) continue;
                    long x = Math.round(p.getLocation().getX() / blur) * (long) blur;
                    long z = Math.round(p.getLocation().getZ() / blur) * (long) blur;
                    Bukkit.broadcast(Component.text("A Soul Overlord's beacon pulses near X " + x + ", Z " + z
                            + " (" + p.getWorld().getName() + ").", NamedTextColor.GOLD));
                }
            }, period, period);
        }
        getLogger().info("SoulSteal enabled.");
    }

    @Override
    public void onDisable() {
        if (souls != null) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (tiers != null) tiers.cleanup(p);
                souls.unload(p.getUniqueId());
            }
        }
        if (db != null) db.close();
    }
}
