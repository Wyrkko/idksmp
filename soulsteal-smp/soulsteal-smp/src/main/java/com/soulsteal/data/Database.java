package com.soulsteal.data;

import java.io.File;
import java.sql.*;
import java.util.*;

/**
 * SQLite persistence: players, an append-only transaction ledger and kill-pair history.
 * Calls are synchronous; at SMP scale the writes are tiny. Move to an async queue if profiling says so.
 */
public final class Database implements AutoCloseable {
    private final Connection conn;

    public record LedgerEntry(long id, long ts, String uuid, int delta, int before, int after, String reason, String other) {}

    public Database(File file) throws SQLException, ClassNotFoundException {
        Class.forName("org.sqlite.JDBC");
        conn = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA journal_mode=WAL");
            st.execute("CREATE TABLE IF NOT EXISTS players(" +
                    "uuid TEXT PRIMARY KEY, name TEXT, fragments INTEGER, blight INTEGER," +
                    "ward_until INTEGER, threshold_until INTEGER, shroud_until INTEGER, shroud_last INTEGER," +
                    "lingering INTEGER, seed_days INTEGER, seed_next INTEGER, last_activity INTEGER," +
                    "last_upkeep INTEGER, cap_day INTEGER, giant_used INTEGER, purge_used INTEGER," +
                    "last_ip TEXT, first_seen INTEGER)");
            st.execute("CREATE TABLE IF NOT EXISTS ledger(" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER, uuid TEXT, delta INTEGER," +
                    "before_f INTEGER, after_f INTEGER, reason TEXT, other TEXT)");
            st.execute("CREATE INDEX IF NOT EXISTS ledger_uuid ON ledger(uuid, id)");
            st.execute("CREATE TABLE IF NOT EXISTS pair_history(" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, killer TEXT, victim TEXT, ts INTEGER)");
            st.execute("CREATE INDEX IF NOT EXISTS pair_idx ON pair_history(killer, victim, ts)");
        }
    }

    public synchronized PlayerData load(UUID uuid) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM players WHERE uuid=?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                PlayerData d = new PlayerData(uuid);
                d.name = rs.getString("name");
                d.fragments = rs.getInt("fragments");
                d.blight = rs.getInt("blight");
                d.wardUntil = rs.getLong("ward_until");
                d.thresholdUntil = rs.getLong("threshold_until");
                d.shroudUntil = rs.getLong("shroud_until");
                d.shroudLastGranted = rs.getLong("shroud_last");
                d.lingering = rs.getInt("lingering") == 1;
                d.seedDaysLeft = rs.getInt("seed_days");
                d.seedNext = rs.getLong("seed_next");
                d.lastActivity = rs.getLong("last_activity");
                d.lastUpkeep = rs.getLong("last_upkeep");
                d.capDay = rs.getLong("cap_day");
                d.giantUsed = rs.getInt("giant_used");
                d.purgeUsed = rs.getInt("purge_used");
                d.lastIp = rs.getString("last_ip");
                d.firstSeen = rs.getLong("first_seen");
                return d;
            }
        }
    }

    public synchronized void save(PlayerData d) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT OR REPLACE INTO players(uuid,name,fragments,blight,ward_until,threshold_until,shroud_until," +
                        "shroud_last,lingering,seed_days,seed_next,last_activity,last_upkeep,cap_day,giant_used," +
                        "purge_used,last_ip,first_seen) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
            int i = 1;
            ps.setString(i++, d.uuid.toString());
            ps.setString(i++, d.name);
            ps.setInt(i++, d.fragments);
            ps.setInt(i++, d.blight);
            ps.setLong(i++, d.wardUntil);
            ps.setLong(i++, d.thresholdUntil);
            ps.setLong(i++, d.shroudUntil);
            ps.setLong(i++, d.shroudLastGranted);
            ps.setInt(i++, d.lingering ? 1 : 0);
            ps.setInt(i++, d.seedDaysLeft);
            ps.setLong(i++, d.seedNext);
            ps.setLong(i++, d.lastActivity);
            ps.setLong(i++, d.lastUpkeep);
            ps.setLong(i++, d.capDay);
            ps.setInt(i++, d.giantUsed);
            ps.setInt(i++, d.purgeUsed);
            ps.setString(i++, d.lastIp == null ? "" : d.lastIp);
            ps.setLong(i, d.firstSeen);
            ps.executeUpdate();
        }
    }

    public synchronized void ledger(long ts, UUID uuid, int delta, int before, int after, String reason, String other) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO ledger(ts,uuid,delta,before_f,after_f,reason,other) VALUES(?,?,?,?,?,?,?)")) {
            ps.setLong(1, ts);
            ps.setString(2, uuid.toString());
            ps.setInt(3, delta);
            ps.setInt(4, before);
            ps.setInt(5, after);
            ps.setString(6, reason);
            ps.setString(7, other);
            ps.executeUpdate();
        }
    }

    public synchronized List<LedgerEntry> recentLedger(UUID uuid, int limit) throws SQLException {
        List<LedgerEntry> out = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM ledger WHERE uuid=? ORDER BY id DESC LIMIT ?")) {
            ps.setString(1, uuid.toString());
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(readLedger(rs));
            }
        }
        return out;
    }

    public synchronized LedgerEntry ledgerById(long id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM ledger WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? readLedger(rs) : null;
            }
        }
    }

    private static LedgerEntry readLedger(ResultSet rs) throws SQLException {
        return new LedgerEntry(rs.getLong("id"), rs.getLong("ts"), rs.getString("uuid"), rs.getInt("delta"),
                rs.getInt("before_f"), rs.getInt("after_f"), rs.getString("reason"), rs.getString("other"));
    }

    public synchronized void addPair(UUID killer, UUID victim, long ts) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO pair_history(killer,victim,ts) VALUES(?,?,?)")) {
            ps.setString(1, killer.toString());
            ps.setString(2, victim.toString());
            ps.setLong(3, ts);
            ps.executeUpdate();
        }
    }

    /** Transfers between this pair in either direction since the given time. */
    public synchronized List<Long> pairTimes(UUID a, UUID b, long since) throws SQLException {
        List<Long> out = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT ts FROM pair_history WHERE ts>? AND ((killer=? AND victim=?) OR (killer=? AND victim=?))")) {
            ps.setLong(1, since);
            ps.setString(2, a.toString()); ps.setString(3, b.toString());
            ps.setString(4, b.toString()); ps.setString(5, a.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(rs.getLong(1));
            }
        }
        return out;
    }

    public synchronized List<String[]> top(int limit) throws SQLException {
        List<String[]> out = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT name, fragments FROM players ORDER BY fragments DESC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new String[]{rs.getString(1), String.valueOf(rs.getInt(2))});
            }
        }
        return out;
    }

    public synchronized void begin() throws SQLException { conn.setAutoCommit(false); }
    public synchronized void commit() throws SQLException { conn.commit(); conn.setAutoCommit(true); }
    public synchronized void rollback() {
        try { conn.rollback(); conn.setAutoCommit(true); } catch (SQLException ignored) {}
    }

    @Override public synchronized void close() {
        try { conn.close(); } catch (SQLException ignored) {}
    }
}
