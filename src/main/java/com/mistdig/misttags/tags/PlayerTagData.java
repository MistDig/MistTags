package com.mistdig.misttags.tags;

import java.util.UUID;

/**
 * Holds the prefix/suffix state for one player. Deliberately contains only plain fields
 * and no Bukkit API calls, so it can safely be read from the in-memory cache by
 * PlaceholderAPI/TAB on whatever thread they happen to call from, without touching the
 * server's main-thread-only YamlConfiguration objects.
 */
public class PlayerTagData {

    private final UUID uuid;
    private volatile String name;

    private record TimedTag(String value, long expiry) {
        boolean expired() {
            return value != null && expiry > 0 && System.currentTimeMillis() >= expiry;
        }
    }

    private static final TimedTag EMPTY = new TimedTag(null, 0);
    private volatile TimedTag prefix = EMPTY;
    private volatile TimedTag suffix = EMPTY;
    private volatile String selectedPrefix;
    private volatile String selectedSuffix;

    public String getSelectedPrefix() { return selectedPrefix; }
    public String getSelectedSuffix() { return selectedSuffix; }
    public void setSelectedPrefix(String preset) { selectedPrefix = preset; }
    public void setSelectedSuffix(String preset) { selectedSuffix = preset; }

    // Timestamps of the player's own last self-service (misttags.custom) change, tracked
    // separately per type so a cooldown on prefixes doesn't also block suffixes. Never
    // touched by staff using misttags.manage.* -- see TagCommand#handleAdd.
    private volatile long lastCustomPrefixChange;
    private volatile long lastCustomSuffixChange;
    private volatile long lastSeen;

    public PlayerTagData(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public UUID getUuid() { return uuid; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPrefix() { return prefix.value(); }
    public long getPrefixExpire() { return prefix.expiry(); }
    public void setPrefix(String prefix, long expireAtEpochMs) {
        this.prefix = prefix == null ? EMPTY : new TimedTag(prefix, expireAtEpochMs);
    }
    public void clearPrefix() {
        this.prefix = EMPTY;
    }
    public boolean isPrefixExpired() {
        return prefix.expired();
    }

    public String getSuffix() { return suffix.value(); }
    public long getSuffixExpire() { return suffix.expiry(); }
    public void setSuffix(String suffix, long expireAtEpochMs) {
        this.suffix = suffix == null ? EMPTY : new TimedTag(suffix, expireAtEpochMs);
    }
    public void clearSuffix() {
        this.suffix = EMPTY;
    }
    public boolean isSuffixExpired() {
        return suffix.expired();
    }

    public long getLastCustomPrefixChange() { return lastCustomPrefixChange; }
    public void setLastCustomPrefixChange(long epochMs) { this.lastCustomPrefixChange = epochMs; }

    public long getLastCustomSuffixChange() { return lastCustomSuffixChange; }
    public void setLastCustomSuffixChange(long epochMs) { this.lastCustomSuffixChange = epochMs; }

    public long getLastSeen() { return lastSeen; }
    public void setLastSeen(long epochMs) { this.lastSeen = epochMs; }

    /** Whether the player has an assigned prefix or suffix. */
    public boolean isEmpty() {
        return prefix.value() == null && suffix.value() == null;
    }
}
