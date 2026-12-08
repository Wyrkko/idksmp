package com.soulsteal.service;

import com.soulsteal.core.PairRules;
import com.soulsteal.core.Tier;
import com.soulsteal.core.Transfer;
import com.soulsteal.core.TransferCalculator;
import com.soulsteal.data.PlayerData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityRegainHealthEvent;

import java.net.InetSocketAddress;
import java.sql.SQLException;
import java.util.List;

/** Resolves a player kill into a soul transfer: validation, Soul Gap math, ledger, rewards and messages. */
public final class KillService {
    private final SoulService souls;

    public KillService(SoulService souls) { this.souls = souls; }

    static String fmt(int fragments) { return String.format("%.1f", fragments / 5.0); }

    public void handle(Player victim, Player killer, long now) {
        Settings s = souls.settings();
        PlayerData vd = souls.getOrCreate(victim);
        PlayerData kd = souls.getOrCreate(killer);
        kd.rollDay(now / 86_400_000L);

        String blocked = blockReason(victim, killer, vd, kd, now, s);
        if (blocked != null) {
            vd.wardUntil = now + s.respawnWardMs;
            souls.save(vd);
            killer.sendMessage(Component.text("No souls moved: " + blocked + ".", NamedTextColor.GRAY));
            victim.sendMessage(Component.text("You lost no souls (" + blocked + ").", NamedTextColor.GRAY));
            return;
        }

        int vBefore = vd.fragments;
        int kBefore = kd.fragments;
        Tier vTierBefore = Tier.of(Tier.soulsOf(vBefore));
        Tier kTierBefore = Tier.of(Tier.soulsOf(kBefore));

        final Transfer t = TransferCalculator.compute(kBefore, vBefore,
                kd.giantUsed < s.giantDailyCap, kd.purgeUsed < s.purgeDailyCap, s.calc);

        // GDD 6.2: dying at exactly 0 souls with no shield drops you into the Void at -1.
        // The extra drop beyond the transferred amount is not given to the killer.
        int extra = 0;
        if (Tier.soulsOf(vBefore) == 0) {
            int after = vBefore - t.victimLoss();
            if (after > -5) extra = after + 5;
        }
        final int descentExtra = extra;

        long ward = t.kind() == Transfer.Kind.BULLY ? s.bullyWardMs : s.respawnWardMs;
        if (vTierBefore == Tier.STABLE && t.victimLoss() > 0) ward += s.anchoredExtraMs;
        vd.wardUntil = now + ward;

        boolean ok = souls.transaction(() -> {
            if (t.victimLoss() > 0) souls.apply(vd, -t.victimLoss(), "KILL_VICTIM:" + t.kind(), killer.getUniqueId());
            if (descentExtra > 0) souls.apply(vd, -descentExtra, "DESCENT_DEATH", killer.getUniqueId());
            if (t.killerGain() > 0) souls.apply(kd, t.killerGain(), "KILL_KILLER:" + t.kind(), victim.getUniqueId());
            if (t.created() > 0) {
                if (t.kind() == Transfer.Kind.PURGE) kd.purgeUsed++;
                else if (t.kind() == Transfer.Kind.GIANT_SLAYER) kd.giantUsed++;
            }
            kd.lastActivity = now;
            souls.addPair(killer.getUniqueId(), victim.getUniqueId(), now);
            souls.save(kd);
            souls.save(vd);
        });
        if (!ok) return;

        victim.sendMessage(Component.text("You lost " + fmt(t.victimLoss() + descentExtra) + " souls to "
                + killer.getName() + ". You now have " + fmt(vd.fragments) + ".", NamedTextColor.RED));
        String gain = t.kind() == Transfer.Kind.PURGE
                ? "Purge Reward: +" + fmt(t.killerGain()) + " souls (created)."
                : "You stole " + fmt(t.killerGain()) + " souls from " + victim.getName() + ".";
        killer.sendMessage(Component.text(gain + " You now have " + fmt(kd.fragments) + ".", NamedTextColor.GREEN));

        if (t.kind() == Transfer.Kind.GIANT_SLAYER && t.created() > 0) {
            Bukkit.broadcast(Component.text("GIANT SLAYER! " + killer.getName() + " felled " + victim.getName()
                    + " (" + Tier.soulsOf(vBefore) + " souls).", NamedTextColor.GOLD));
        }

        // Crown's Reaping (Overlord) and Abyssal Hunger (Damned) kill heals.
        if (kTierBefore == Tier.OVERLORD) killer.heal(4, EntityRegainHealthEvent.RegainReason.CUSTOM);
        else if (kTierBefore == Tier.DAMNED) killer.heal(6, EntityRegainHealthEvent.RegainReason.CUSTOM);
    }

    /** Returns a human reason if no souls may move, or null if the kill is valid. */
    private String blockReason(Player victim, Player killer, PlayerData vd, PlayerData kd, long now, Settings s) {
        if (vd.wardUntil > now) return "target has a Respawn Ward";
        if (vd.thresholdUntil > now && Tier.soulsOf(vd.fragments) == 0) return "target has a Threshold Shield";
        if (vd.shroudUntil > now) return "target has a Descent Shroud";
        if (victim.getStatistic(Statistic.PLAY_ONE_MINUTE) < s.newcomerTicks) return "target has a Newcomer Shield";
        if (s.blockSameIp && sameIp(victim, killer)) return "linked accounts cannot transfer souls";
        try {
            List<Long> times = souls.db().pairTimes(victim.getUniqueId(), killer.getUniqueId(), now - 86_400_000L);
            if (!PairRules.canTransfer(times, now, s.pairCooldownMs, s.pairMaxPerDay)) return "pair kill limit reached";
        } catch (SQLException e) {
            return "ledger unavailable";
        }
        return null;
    }

    private static boolean sameIp(Player a, Player b) {
        InetSocketAddress x = a.getAddress(), y = b.getAddress();
        return x != null && y != null && x.getAddress().equals(y.getAddress());
    }
}
