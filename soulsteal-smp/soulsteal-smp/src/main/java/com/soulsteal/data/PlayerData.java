package com.soulsteal.data;

import java.util.UUID;

/** Persistent per-player record (GDD section 12, "core data model"). */
public final class PlayerData {
    public final UUID uuid;
    public String name;
    public int fragments;
    public int blight;
    public long wardUntil;
    public long thresholdUntil;
    public long shroudUntil;
    public long shroudLastGranted;
    public boolean lingering;
    public int seedDaysLeft;
    public long seedNext;
    public long lastActivity;   // last valid kill or trial; drives Crown Upkeep and Void Drift
    public long lastUpkeep;     // last time an upkeep/drift Fragment was charged
    public long capDay;         // epoch day the daily counters below belong to
    public int giantUsed;
    public int purgeUsed;
    public String lastIp = "";
    public long firstSeen;

    // Runtime only (not persisted)
    public transient long lastStandAt;
    public transient long secondBreathAt;

    public PlayerData(UUID uuid) { this.uuid = uuid; }

    public void rollDay(long epochDay) {
        if (capDay != epochDay) {
            capDay = epochDay;
            giantUsed = 0;
            purgeUsed = 0;
        }
    }
}
