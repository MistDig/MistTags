package com.mistdig.misttags.tags;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.UUID;

final class TagSelectionStorage {
   private TagSelectionStorage() {
   }

   static void createTable(Connection var0) throws SQLException {
      try (Statement var1 = var0.createStatement()) {
         var1.executeUpdate(
            "CREATE TABLE IF NOT EXISTS misttags_selections (uuid VARCHAR(36) PRIMARY KEY, selected_prefix VARCHAR(48), selected_suffix VARCHAR(48))"
         );
      }
   }

   static void load(Connection var0, Map<UUID, PlayerTagData> var1) throws SQLException {
      try (
         Statement var2 = var0.createStatement();
         ResultSet var3 = var2.executeQuery("SELECT * FROM misttags_selections");
      ) {
         while (var3.next()) {
            UUID var4 = UUID.fromString(var3.getString("uuid"));
            PlayerTagData var5 = var1.computeIfAbsent(var4, var0x -> new PlayerTagData(var0x, "Unknown"));
            var5.setSelectedPrefix(var3.getString("selected_prefix"));
            var5.setSelectedSuffix(var3.getString("selected_suffix"));
         }
      }
   }

}
