package com.mistdig.misttags.tags;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.UUID;

public final class StorageSmokeTest {
    public static void main(String[] args) throws Exception {
        Path file = Files.createTempFile("misttags-storage", ".db");
        try {
            run("jdbc:sqlite:" + file);
        } finally {
            Files.deleteIfExists(file);
        }
        System.out.println("Storage smoke tests passed");
    }

    private static void run(String url) throws Exception {
        UUID alex = UUID.randomUUID();
        UUID sam = UUID.randomUUID();
        try (TagStorage first = new TagStorage(url, "", "");
             TagStorage second = new TagStorage(url, "", "")) {
            first.load();
            second.load();
            PlayerTagData alexLeft = new PlayerTagData(alex, "Alex");
            PlayerTagData alexRight = new PlayerTagData(alex, "Alex");
            PlayerTagData samRight = new PlayerTagData(sam, "Sam");
            TagService left = new TagService(first, id -> {});
            TagService right = new TagService(second, id -> {});
            left.assign(alexLeft, TagType.PREFIX, "left", 0, true);
            right.assign(alexRight, TagType.SUFFIX, "right", 0, false);
            right.assign(samRight, TagType.PREFIX, "sam", 0, false);
            left.select(alexLeft, TagType.PREFIX, "one");
            right.select(alexRight, TagType.SUFFIX, "two");
            first.flush();
            second.flush();

            Map<UUID, PlayerTagData> saved = first.load();
            require(saved.size() == 2, "Two server writes must preserve both rows");
            require("left".equals(saved.get(alex).getPrefix())
                    && "right".equals(saved.get(alex).getSuffix()), "Independent tag fields must survive");
            require("one".equals(saved.get(alex).getSelectedPrefix())
                    && "two".equals(saved.get(alex).getSelectedSuffix()), "Both preset selections must survive");
            require(saved.get(alex).getLastCustomPrefixChange() > 0, "Cooldown must persist");

            left.assign(alexLeft, TagType.PREFIX, null, 0, false);
            left.select(alexLeft, TagType.PREFIX, null);
            first.flush();
            PlayerTagData cleared = second.load().get(alex);
            require(cleared.getPrefix() == null && cleared.getSelectedPrefix() == null,
                    "Explicit clears must persist");
            require("right".equals(cleared.getSuffix()) && "two".equals(cleared.getSelectedSuffix()),
                    "Explicit clears must preserve unrelated fields");

            try (Connection connection = DriverManager.getConnection(url);
                 Statement statement = connection.createStatement()) {
                statement.executeUpdate("""
                        CREATE TRIGGER block_save BEFORE UPDATE OF prefix ON misttags_players
                        BEGIN SELECT RAISE(ABORT, 'test rollback'); END;
                        """);
                left.assign(alexLeft, TagType.PREFIX, "retry", 0, false);
                try {
                    first.flush();
                    throw new AssertionError("The simulated write failure must reach the caller");
                } catch (SQLException expected) {
                    require(second.load().get(alex).getPrefix() == null, "Failed write must roll back");
                }
                statement.executeUpdate("DROP TRIGGER block_save");
                first.flush();
                require("retry".equals(second.load().get(alex).getPrefix()), "Failed writes must be retried");

                statement.executeUpdate("INSERT INTO misttags_players (uuid, name) VALUES ('bad-uuid', 'Bad')");
                try {
                    first.load();
                    throw new AssertionError("Unreadable storage must fail as a unit");
                } catch (IllegalArgumentException expected) {
                    require(statement.executeQuery("SELECT COUNT(*) FROM misttags_players").getInt(1) == 3,
                            "A failed load must leave existing records intact");
                }
            }
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
