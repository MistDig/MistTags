package com.mistdig.misttags.tags;

import java.util.UUID;
import java.util.function.Consumer;

public final class TagService {
    private final TagStorage storage;
    private final Consumer<UUID> refresh;
    private boolean stopped;

    public TagService(TagStorage storage, Consumer<UUID> refresh) {
        this.storage = storage;
        this.refresh = refresh;
    }

    public synchronized void stop() {
        stopped = true;
    }

    public synchronized void seen(PlayerTagData data) {
        if (stopped) return;
        data.setLastSeen(System.currentTimeMillis());
        storage.queue(data, TagStorage.Field.SEEN);
    }

    public synchronized void assign(PlayerTagData data, TagType type, String value, long expiry, boolean selfService) {
        if (stopped) return;
        if (data.getLastSeen() == 0) seen(data);
        if (type == TagType.PREFIX) {
            data.setPrefix(value, expiry);
            if (selfService) {
                data.setLastCustomPrefixChange(System.currentTimeMillis());
                storage.queue(data, TagStorage.Field.PREFIX, TagStorage.Field.PREFIX_COOLDOWN);
            } else {
                storage.queue(data, TagStorage.Field.PREFIX);
            }
        } else {
            data.setSuffix(value, expiry);
            if (selfService) {
                data.setLastCustomSuffixChange(System.currentTimeMillis());
                storage.queue(data, TagStorage.Field.SUFFIX, TagStorage.Field.SUFFIX_COOLDOWN);
            } else {
                storage.queue(data, TagStorage.Field.SUFFIX);
            }
        }
        refresh.accept(data.getUuid());
    }

    public synchronized void select(PlayerTagData data, TagType type, String presetId) {
        if (stopped) return;
        if (data.getLastSeen() == 0) seen(data);
        if (type == TagType.PREFIX) {
            data.setSelectedPrefix(presetId);
            storage.queue(data, TagStorage.Field.SELECTED_PREFIX);
        } else {
            data.setSelectedSuffix(presetId);
            storage.queue(data, TagStorage.Field.SELECTED_SUFFIX);
        }
    }

    public synchronized boolean expire(PlayerTagData data) {
        if (stopped) return false;
        boolean prefix = data.isPrefixExpired();
        boolean suffix = data.isSuffixExpired();
        // Deadlines are already persisted. Clearing them here could overwrite a newer tag
        // assigned by another server since this server loaded its cache.
        if (prefix) data.clearPrefix();
        if (suffix) data.clearSuffix();
        return prefix || suffix;
    }
}
