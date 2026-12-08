package com.soulsteal.command;

import com.soulsteal.core.Tier;
import com.soulsteal.data.Database;
import com.soulsteal.data.PlayerData;
import com.soulsteal.service.Settings;
import com.soulsteal.service.SoulService;
import com.soulsteal.service.TierService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /souls, /crossroads and /soulsadmin. */
public final class SoulsCommands implements CommandExecutor, TabCompleter {
    private final JavaPlugin plugin;
    private final SoulService souls;

    public SoulsCommands(JavaPlugin plugin, SoulService souls) {
        this.plugin = plugin;
        this.souls = souls;
    }

    private static void say(CommandSender s, String msg, NamedTextColor c) { s.sendMessage(Component.text(msg, c)); }
    private static String fmt(int f) { return String.format("%.1f", f / 5.0); }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        switch (cmd.getName().toLowerCase(Locale.ROOT)) {
            case "souls": return souls(sender, args);
            case "crossroads": return crossroads(sender, args);
            case "soulsadmin": return admin(sender, args);
            default: return false;
        }
    }

    // ---- /souls ----
    private boolean souls(CommandSender sender, String[] args) {
        if (args.length >= 1 && args[0].equalsIgnoreCase("top")) {
            try {
                int i = 1;
                say(sender, "Top souls:", NamedTextColor.GOLD);
                for (String[] row : souls.db().top(10)) {
                    say(sender, (i++) + ". " + row[0] + " - " + fmt(Integer.parseInt(row[1])), NamedTextColor.YELLOW);
                }
            } catch (SQLException e) {
                say(sender, "Could not read the leaderboard.", NamedTextColor.RED);
            }
            return true;
        }
        PlayerData d;
        if (args.length >= 1) {
            Player t = Bukkit.getPlayerExact(args[0]);
            if (t == null) { say(sender, "Player not online.", NamedTextColor.RED); return true; }
            d = souls.getOrCreate(t);
        } else if (sender instanceof Player p) {
            d = souls.getOrCreate(p);
        } else {
            say(sender, "Usage: /souls <player|top>", NamedTextColor.RED);
            return true;
        }
        long now = System.currentTimeMillis();
        int s = Tier.soulsOf(d.fragments);
        Tier t = Tier.of(s);
        String rank = Tier.rank(s);
        say(sender, d.name + ": " + fmt(d.fragments) + " souls (" + d.fragments + " Fragments)", NamedTextColor.GOLD);
        say(sender, "Tier: " + t.display() + (rank.isEmpty() ? "" : " " + rank)
                + " | Max HP: " + Tier.maxHealth(s), TierService.color(t));
        if (d.blight > 0) say(sender, "Blight: " + d.blight, NamedTextColor.DARK_RED);
        if (d.wardUntil > now) say(sender, "Respawn Ward: " + (d.wardUntil - now) / 1000 + "s", NamedTextColor.GRAY);
        if (d.thresholdUntil > now && s == 0) say(sender, "Threshold Shield: " + (d.thresholdUntil - now) / 60000 + " min", NamedTextColor.GRAY);
        if (d.shroudUntil > now) say(sender, "Descent Shroud: " + (d.shroudUntil - now) / 60000 + " min", NamedTextColor.GRAY);
        return true;
    }

    // ---- /crossroads ----
    private boolean crossroads(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) { say(sender, "Players only.", NamedTextColor.RED); return true; }
        PlayerData d = souls.getOrCreate(p);
        if (Tier.soulsOf(d.fragments) != 0) {
            say(sender, "The Crossroads is only open to Soulless players (exactly 0 souls).", NamedTextColor.RED);
            return true;
        }
        if (args.length != 1) {
            say(sender, "Usage: /crossroads <redemption|descent|linger>", NamedTextColor.YELLOW);
            say(sender, "redemption: +1 Fragment now, +1 per day for 4 days, 6h ward", NamedTextColor.GREEN);
            say(sender, "descent: enter the Void at -1 with 8 Blight and a Descent Shroud", NamedTextColor.RED);
            say(sender, "linger: stay Soulless (a death after the shield sends you to -1)", NamedTextColor.GRAY);
            return true;
        }
        long now = System.currentTimeMillis();
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "redemption" -> {
                souls.apply(d, 1, "REDEMPTION", null);
                d.seedDaysLeft = 4;
                d.seedNext = now + 86_400_000L;
                d.wardUntil = now + 6 * 3600_000L;
                souls.save(d);
                say(sender, "Redemption begun. A Soul Seed will grant +1 Fragment daily for 4 days.", NamedTextColor.GREEN);
            }
            case "descent" -> {
                souls.apply(d, -5 - d.fragments, "DESCENT_CHOICE", null);
                say(sender, "You chose Descent.", NamedTextColor.DARK_RED);
            }
            case "linger" -> {
                d.lingering = true;
                souls.save(d);
                say(sender, "You linger at the Crossroads.", NamedTextColor.GRAY);
            }
            default -> say(sender, "Unknown choice.", NamedTextColor.RED);
        }
        return true;
    }

    // ---- /soulsadmin ----
    private boolean admin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("soulsteal.admin")) { say(sender, "No permission.", NamedTextColor.RED); return true; }
        if (args.length == 0) {
            say(sender, "/soulsadmin set <player> <souls> | give <player> <fragments> | ledger <player> [n] | reverse <id> | reload", NamedTextColor.YELLOW);
            return true;
        }
        try {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "reload" -> {
                    plugin.reloadConfig();
                    souls.setSettings(new Settings(plugin.getConfig()));
                    say(sender, "Config reloaded.", NamedTextColor.GREEN);
                }
                case "set", "give" -> {
                    if (args.length < 3) { say(sender, "Missing arguments.", NamedTextColor.RED); return true; }
                    PlayerData d = resolve(args[1]);
                    if (d == null) { say(sender, "Unknown player.", NamedTextColor.RED); return true; }
                    int n = Integer.parseInt(args[2]);
                    int delta = args[0].equalsIgnoreCase("set") ? n * 5 - d.fragments : n;
                    int actual = souls.apply(d, delta, "ADMIN_" + args[0].toUpperCase(Locale.ROOT) + ":" + sender.getName(), null);
                    say(sender, d.name + " now has " + fmt(d.fragments) + " souls (changed " + actual + " Fragments).", NamedTextColor.GREEN);
                    release(d);
                }
                case "ledger" -> {
                    if (args.length < 2) { say(sender, "Missing player.", NamedTextColor.RED); return true; }
                    OfflinePlayer op = Bukkit.getOfflinePlayer(args[1]);
                    int n = args.length > 2 ? Integer.parseInt(args[2]) : 10;
                    for (Database.LedgerEntry e : souls.db().recentLedger(op.getUniqueId(), Math.min(n, 50))) {
                        say(sender, "#" + e.id() + " " + e.delta() + "F (" + e.before() + "->" + e.after() + ") " + e.reason(), NamedTextColor.GRAY);
                    }
                }
                case "reverse" -> {
                    if (args.length < 2) { say(sender, "Missing ledger id.", NamedTextColor.RED); return true; }
                    Database.LedgerEntry e = souls.db().ledgerById(Long.parseLong(args[1]));
                    if (e == null) { say(sender, "No such ledger entry.", NamedTextColor.RED); return true; }
                    PlayerData d = souls.get(java.util.UUID.fromString(e.uuid()));
                    if (d == null) { say(sender, "Player data missing.", NamedTextColor.RED); return true; }
                    souls.apply(d, -e.delta(), "REVERSAL_OF_" + e.id() + ":" + sender.getName(), null);
                    say(sender, "Reversed entry #" + e.id() + ". " + d.name + " now has " + fmt(d.fragments) + " souls.", NamedTextColor.GREEN);
                    release(d);
                }
                default -> say(sender, "Unknown subcommand.", NamedTextColor.RED);
            }
        } catch (NumberFormatException e) {
            say(sender, "Expected a number.", NamedTextColor.RED);
        } catch (SQLException e) {
            say(sender, "Database error: " + e.getMessage(), NamedTextColor.RED);
        }
        return true;
    }

    private PlayerData resolve(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return souls.getOrCreate(online);
        OfflinePlayer op = Bukkit.getOfflinePlayer(name);
        return souls.get(op.getUniqueId());
    }

    /** Offline players loaded for an admin action are dropped from the cache again. */
    private void release(PlayerData d) {
        if (Bukkit.getPlayer(d.uuid) == null) souls.unload(d.uuid);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        String name = cmd.getName().toLowerCase(Locale.ROOT);
        if (name.equals("crossroads") && args.length == 1) {
            out.addAll(List.of("redemption", "descent", "linger"));
        } else if (name.equals("soulsadmin") && args.length == 1) {
            out.addAll(List.of("set", "give", "ledger", "reverse", "reload"));
        } else if (args.length == 2 || (name.equals("souls") && args.length == 1)) {
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
            if (name.equals("souls")) out.add("top");
        }
        String prefix = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(prefix));
        return out;
    }
}
