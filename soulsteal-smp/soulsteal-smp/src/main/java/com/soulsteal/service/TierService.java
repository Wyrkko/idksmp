package com.soulsteal.service;

import com.soulsteal.core.Tier;
import com.soulsteal.data.PlayerData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/** Applies tier effects: max health, tab-list name, nametag prefix and the below-name soul count. */
public final class TierService {
    private final SoulService souls;
    private final NamespacedKey hpKey;
    private final Scoreboard sb;
    private final Objective obj;
    private final Map<Tier, Team> teams = new EnumMap<>(Tier.class);

    public TierService(JavaPlugin plugin, SoulService souls) {
        this.souls = souls;
        this.hpKey = new NamespacedKey(plugin, "tier_hp");
        this.sb = Bukkit.getScoreboardManager().getMainScoreboard();
        Objective o = sb.getObjective("souls");
        if (o == null) o = sb.registerNewObjective("souls", Criteria.DUMMY, Component.text("souls"));
        o.setDisplaySlot(DisplaySlot.BELOW_NAME);
        this.obj = o;
        for (Tier t : Tier.values()) {
            String name = "ss_" + t.name().toLowerCase();
            Team team = sb.getTeam(name);
            if (team == null) team = sb.registerNewTeam(name);
            team.color(color(t));
            team.prefix(Component.text(code(t) + " ", color(t)));
            teams.put(t, team);
        }
    }

    public static NamedTextColor color(Tier t) {
        switch (t) {
            case OVERLORD: return NamedTextColor.GOLD;
            case AWAKENED: return NamedTextColor.AQUA;
            case STABLE: return NamedTextColor.GREEN;
            case FADING: return NamedTextColor.YELLOW;
            case HOLLOW: return NamedTextColor.GRAY;
            case SOULLESS: return NamedTextColor.WHITE;
            case CORRUPTED: return NamedTextColor.RED;
            case DAMNED: return NamedTextColor.DARK_RED;
            default: return NamedTextColor.DARK_GRAY;
        }
    }

    public static String code(Tier t) {
        switch (t) {
            case OVERLORD: return "[OVL]";
            case AWAKENED: return "[AWK]";
            case STABLE: return "[STB]";
            case FADING: return "[FAD]";
            case HOLLOW: return "[HOL]";
            case SOULLESS: return "[---]";
            case CORRUPTED: return "[COR]";
            case DAMNED: return "[DMN]";
            default: return "[ERA]";
        }
    }

    public void refresh(UUID id) {
        Player p = Bukkit.getPlayer(id);
        if (p != null) refresh(p);
    }

    public void refresh(Player p) {
        PlayerData d = souls.get(p.getUniqueId());
        if (d == null) return;
        int s = Tier.soulsOf(d.fragments);
        Tier tier = Tier.of(s);

        AttributeInstance hp = p.getAttribute(Attribute.MAX_HEALTH);
        if (hp != null) {
            for (AttributeModifier m : hp.getModifiers()) {
                if (m.getKey().equals(hpKey)) hp.removeModifier(m);
            }
            double delta = Tier.maxHealth(s) - 20;
            if (delta != 0) hp.addModifier(new AttributeModifier(hpKey, delta, AttributeModifier.Operation.ADD_NUMBER));
            if (p.getHealth() > hp.getValue()) p.setHealth(hp.getValue());
        }

        for (Team t : teams.values()) {
            if (t.hasEntry(p.getName())) t.removeEntry(p.getName());
        }
        teams.get(tier).addEntry(p.getName());

        if (tier == Tier.SOULLESS) {
            // Blank Slate: no soul count on the nametag or tab list.
            sb.resetScores(p.getName());
            p.playerListName(Component.text(p.getName()));
        } else {
            obj.getScore(p.getName()).setScore(s);
            String rank = Tier.rank(s);
            p.playerListName(Component.text(code(tier) + (rank.isEmpty() ? "" : rank) + " " + s + " ", color(tier))
                    .append(Component.text(p.getName(), NamedTextColor.WHITE)));
        }
    }

    public void cleanup(Player p) {
        AttributeInstance hp = p.getAttribute(Attribute.MAX_HEALTH);
        if (hp != null) {
            for (AttributeModifier m : hp.getModifiers()) {
                if (m.getKey().equals(hpKey)) hp.removeModifier(m);
            }
        }
        p.playerListName(null);
    }
}
