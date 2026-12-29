package com.mistdig.misttags.tags;

import com.mysql.cj.jdbc.MysqlDataSource;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.sqlite.SQLiteDataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;


public final class TagStorage implements AutoCloseable {
    enum Field {
        PREFIX("prefix", "prefix_expire"),
        SUFFIX("suffix", "suffix_expire"),
        PREFIX_COOLDOWN("last_custom_prefix_change", null),
        SUFFIX_COOLDOWN("last_custom_suffix_change", null),
        SEEN("last_seen", null),
        SELECTED_PREFIX("selected_prefix", null),
        SELECTED_SUFFIX("selected_suffix", null);

        final String column;
        final String expiryColumn;

        Field(String column, String expiryColumn) {
            this.column = column;
            this.expiryColumn = expiryColumn;
        }

        boolean selection() {
            return this == SELECTED_PREFIX || this == SELECTED_SUFFIX;
        }

        boolean tag() {
            return expiryColumn != null;
        }
    }

    private record Key(UUID uuid, Field field) {}
    private record Change(String name, String tag, long time) {}

    private final HikariDataSource pool;
    private final boolean sqlite;
    private final Map<Key, Change> pending = new HashMap<>();
    private boolean closed;

    public TagStorage(String url, String username, String password) throws SQLException {
        sqlite = url.startsWith("jdbc:sqlite:");
        HikariConfig config = new HikariConfig();
        config.setPoolName("MistTags");
        config.setMaximumPoolSize(1);
        config.setConnectionTimeout(5000);
        if (sqlite) {
            SQLiteDataSource source = new SQLiteDataSource();
            source.setUrl(url);
            config.setDataSource(source);
        } else if (url.startsWith("jdbc:mysql:") || url.startsWith("jdbc:mariadb:")) {
            MysqlDataSource source = new MysqlDataSource();
            source.setURL(url.replaceFirst("^jdbc:mariadb:", "jdbc:mysql:"));
            source.setConnectTimeout(5000);
            source.setSocketTimeout(10000);
            source.setUser(username);
            source.setPassword(password);
            config.setDataSource(source);
        } else {
            throw new IllegalArgumentException("Unsupported storage URL scheme");
        }
        config.setInitializationFailTimeout(-1);
        pool = new HikariDataSource(config);
    }

    public Map<UUID, PlayerTagData> load() throws SQLException {
        Map<UUID, PlayerTagData> records = new HashMap<>();
        try (Connection connection = pool.getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS misttags_players (
                      uuid VARCHAR(36) PRIMARY KEY,
                      name VARCHAR(64) NOT NULL,
                      prefix TEXT,
                      prefix_expire BIGINT NOT NULL DEFAULT 0,
                      suffix TEXT,
                      suffix_expire BIGINT NOT NULL DEFAULT 0,
                      last_custom_prefix_change BIGINT NOT NULL DEFAULT 0,
                      last_custom_suffix_change BIGINT NOT NULL DEFAULT 0,
                      last_seen BIGINT NOT NULL DEFAULT 0
                    )
                    """);
            TagSelectionStorage.createTable(connection);
            try (ResultSet rows = statement.executeQuery("SELECT * FROM misttags_players")) {
                while (rows.next()) {
                    UUID uuid = UUID.fromString(rows.getString("uuid"));
                    PlayerTagData data = new PlayerTagData(uuid, rows.getString("name"));
                    data.setPrefix(rows.getString("prefix"), rows.getLong("prefix_expire"));
                    data.setSuffix(rows.getString("suffix"), rows.getLong("suffix_expire"));
                    data.setLastCustomPrefixChange(rows.getLong("last_custom_prefix_change"));
                    data.setLastCustomSuffixChange(rows.getLong("last_custom_suffix_change"));
                    data.setLastSeen(rows.getLong("last_seen"));
                    records.put(uuid, data);
                }
            }
            TagSelectionStorage.load(connection, records);
        }
        return records;
    }

    public void importRecords(Iterable<PlayerTagData> records) throws SQLException {
        for (PlayerTagData data : records) {
            queue(data, Field.SEEN, Field.PREFIX, Field.SUFFIX, Field.PREFIX_COOLDOWN, Field.SUFFIX_COOLDOWN);
        }
        flush();
    }

    void queue(PlayerTagData data, Field... fields) {
        synchronized (pending) {
            for (Field field : fields) {
                pending.put(new Key(data.getUuid(), field), snapshot(data, field));
            }
        }
    }

    private Change snapshot(PlayerTagData data, Field field) {
        String tag = switch (field) {
            case PREFIX -> data.getPrefix();
            case SUFFIX -> data.getSuffix();
            case SELECTED_PREFIX -> data.getSelectedPrefix();
            case SELECTED_SUFFIX -> data.getSelectedSuffix();
            default -> null;
        };
        long time = switch (field) {
            case PREFIX -> data.getPrefixExpire();
            case SUFFIX -> data.getSuffixExpire();
            case PREFIX_COOLDOWN -> data.getLastCustomPrefixChange();
            case SUFFIX_COOLDOWN -> data.getLastCustomSuffixChange();
            case SEEN -> data.getLastSeen();
            case SELECTED_PREFIX, SELECTED_SUFFIX -> 0;
        };
        return new Change(data.getName(), tag, time);
    }

    public synchronized void flush() throws SQLException {
        Map<Key, Change> batch;
        synchronized (pending) {
            if (closed || pending.isEmpty()) return;
            batch = Map.copyOf(pending);
        }
        try (Connection connection = pool.getConnection()) {
            connection.setAutoCommit(false);
            try {
                for (Field field : Field.values()) {
                    writeField(connection, field, batch);
                }
                connection.commit();
            } catch (SQLException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
        synchronized (pending) {
            batch.forEach((key, change) -> pending.computeIfPresent(key,
                    (ignored, current) -> current == change ? null : current));
        }
    }

    private void writeField(Connection connection, Field field, Map<Key, Change> batch) throws SQLException {
        if (field.selection()) {
            writeSelections(connection, field, batch);
            return;
        }
        String columns = field.column;
        String values = "?";
        String update = field.column + " = ?";
        if (field.tag()) {
            columns += ", " + field.expiryColumn;
            values += ", ?";
            update += ", " + field.expiryColumn + " = ?";
        }
        if (field == Field.SEEN) {
            String max = sqlite ? "MAX" : "GREATEST";
            update = "name = ?, last_seen = " + max + "(last_seen, ?)";
        }
        String conflict = sqlite ? " ON CONFLICT(uuid) DO UPDATE SET " : " ON DUPLICATE KEY UPDATE ";
        String sql = "INSERT INTO misttags_players (uuid, name, " + columns + ") VALUES (?, ?, "
                + values + ")" + conflict + update;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Map.Entry<Key, Change> entry : batch.entrySet()) {
                if (entry.getKey().field() != field) continue;
                Change change = entry.getValue();
                statement.setString(1, entry.getKey().uuid().toString());
                statement.setString(2, change.name());
                if (field.tag()) {
                    statement.setString(3, change.tag());
                    statement.setLong(4, change.time());
                    statement.setString(5, change.tag());
                    statement.setLong(6, change.time());
                } else {
                    statement.setLong(3, change.time());
                    if (field == Field.SEEN) {
                        statement.setString(4, change.name());
                        statement.setLong(5, change.time());
                    } else {
                        statement.setLong(4, change.time());
                    }
                }
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void writeSelections(Connection connection, Field field, Map<Key, Change> batch) throws SQLException {
        String conflict = sqlite ? " ON CONFLICT(uuid) DO UPDATE SET " : " ON DUPLICATE KEY UPDATE ";
        String sql = "INSERT INTO misttags_selections (uuid, " + field.column + ") VALUES (?, ?)"
                + conflict + field.column + " = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Map.Entry<Key, Change> entry : batch.entrySet()) {
                if (entry.getKey().field() != field) continue;
                statement.setString(1, entry.getKey().uuid().toString());
                statement.setString(2, entry.getValue().tag());
                statement.setString(3, entry.getValue().tag());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    @Override
    public synchronized void close() {
        closed = true;
        pool.close();
    }
}
