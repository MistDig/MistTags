package com.mistdig.misttags;

import com.mistdig.misttags.tags.TagStorage;
import com.mistdig.misttags.tags.TagService;
import com.mistdig.misttags.tags.PlayerTagData;
import com.mistdig.misttags.tags.AnimationSpec;
import com.mistdig.misttags.tags.AnimationData;
import com.mistdig.misttags.format.MiniMessageSanitizer;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.command.PluginCommand;
import java.util.logging.Logger;

final class MistTagsRuntime implements Listener {
   private final MistTags entrypoint;

   MistTagsRuntime(MistTags entrypoint) {
      this.entrypoint = entrypoint;
   }

   File getDataFolder() { return entrypoint.getDataFolder(); }
   FileConfiguration getConfig() { return entrypoint.getConfig(); }
   Logger getLogger() { return entrypoint.getLogger(); }
   PluginCommand getCommand(String name) { return entrypoint.getCommand(name); }
   InputStream getResource(String name) { return entrypoint.getResource(name); }
   void saveResource(String name, boolean replace) { entrypoint.saveResource(name, replace); }
   void registerListener(Listener listener) { Bukkit.getPluginManager().registerEvents(listener, entrypoint); }
   String version() { return entrypoint.getDescription().getVersion(); }

   private final Map<String, AnimationData> animations = new ConcurrentHashMap<>();
   private final Map<UUID, PlayerTagData> playerCache = new ConcurrentHashMap<>();
   private File activityFile;
   private TagStorage storage;
   private TagService tags;
   private MistTagsScheduler.Handle saveTask;
   private MistTagsScheduler.Handle activityTask;
   private boolean databaseEnabled;
   private volatile DisplayManager displayManager;
   private TagExpansion expansion;
   private volatile DisplayMode displayMode = DisplayMode.STANDALONE;
   private volatile CustomTagPolicy customTagPolicy;
   private MistTagsScheduler scheduler;
   private MessageManager messageManager;
   private TagManageMenu tagManageMenu;
   private CommandAliasManager commandAliasManager;
   private GroupTagManager groupTagManager;
   private TagPresetManager tagPresets;
   private AnimatedDialogs animatedDialogs;
   private static final List<String> DEFAULT_KNOWN_DISPLAY_PLUGINS = List.of(
      "TAB", "LuckPerms", "NametagEdit", "Essentials", "DeluxeTags", "UltraPrefixes", "TitleManager"
   );

   AnimatedDialogs animatedDialogs() {
      return this.animatedDialogs;
   }

   public TagPresetManager getTagPresets() {
      return this.tagPresets;
   }

   public String effectiveTag(PlayerTagData var1, boolean var2) {
      return this.tagPresets.effective(var1, var2);
   }

   void enable() {
      entrypoint.saveDefaultConfig();
      this.createAnimationConfig();
      this.createPlaceholderList();
      this.createCommandConfig();
      this.messageManager = new MessageManager(entrypoint);
      this.validateStartupConfigs();
      this.loadAnimations();
      this.tagPresets = new TagPresetManager(this);
      this.tagPresets.load();
      this.groupTagManager = new GroupTagManager(this);
      this.groupTagManager.load();
      try {
         loadDataConfig();
      } catch (SQLException | IOException | org.bukkit.configuration.InvalidConfigurationException | RuntimeException e) {
         getLogger().severe("MistTags could not initialize storage: " + e.getMessage());
         Bukkit.getPluginManager().disablePlugin(entrypoint);
         return;
      }
      this.customTagPolicy = new CustomTagPolicy(getConfig(), messageManager, getLogger());
      this.scheduler = new MistTagsScheduler(entrypoint);
      this.animatedDialogs = new AnimatedDialogs(this);
      registerListener(this.animatedDialogs);
      this.tagManageMenu = new TagManageMenu(this);
      this.activityFile = new File(this.getDataFolder(), "active-tags.txt");
      this.commandAliasManager = new CommandAliasManager(entrypoint);
      this.commandAliasManager.load();
      registerListener(this);
      registerListener(this.tagManageMenu);
      registerListener(this.commandAliasManager);
      boolean var1 = Bukkit.getPluginManager().getPlugin("TAB") != null;
      boolean var2 = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
      this.displayMode = this.resolveDisplayMode(var1);
      if (var2) {
         expansion = new TagExpansion(this);
         expansion.register();
         new IntegrationAutoConfigurator(this).configureDetectedIntegrations();
      } else if (this.displayMode == DisplayMode.PLACEHOLDER_ONLY) {
         this.getLogger()
            .warning(
               "PlaceholderAPI isn't installed and display mode resolved to 'placeholder-only'. Nothing will render prefixes/suffixes until you either install PlaceholderAPI or set display.mode: standalone in config.yml."
            );
      }

      if (this.displayMode != DisplayMode.STANDALONE && this.displayMode != DisplayMode.TAB) {
         this.getLogger().info("Placeholder-only mode active: expose %misttags_prefix%/%misttags_suffix% for TAB or another display plugin to render.");
      } else {
         this.displayManager = new DisplayManager(this);
         this.displayManager.enable();
         this.getLogger()
            .info(
               this.displayMode == DisplayMode.TAB
                  ? "TAB display active: MistTags will push tags into TAB automatically."
                  : "Standalone display active."
            );
      }

      TagCommand var3 = new TagCommand(this);

      for (String var5 : List.of("addprefix", "addsuffix", "removeprefix", "removesuffix")) {
         this.getCommand(var5).setExecutor(var3);
         this.getCommand(var5).setTabCompleter(var3);
      }

      MistTagsCommand var7 = new MistTagsCommand(this, var3);
      this.getCommand("misttags").setExecutor(var7);
      this.getCommand("misttags").setTabCompleter(var7);
      TagsMenu var8 = new TagsMenu(this);
      this.getCommand("tags").setExecutor(var8);
      this.getCommand("tags").setPermissionMessage(this.messageManager.raw("no-permission", Map.of()));
      this.getCommand("tags").setTabCompleter(var8);
      registerListener(var8);
      this.tagPresets.start();
      this.scheduler.runGlobalTimer(() -> {
         boolean var1x = false;

         for (AnimationData var3x : this.animations.values()) {
            if (var3x.tick()) {
               var1x = true;
            }
         }

         if (var1x && this.displayManager != null) {
            this.displayManager.refreshAnimatedPlayers();
         }
      }, 1L, 1L);
      this.scheduler.runGlobalTimer(this::sweepExpiredTags, 20L, 20L);
      int var6 = Math.max(20, this.getConfig().getInt("save-interval-seconds", 10) * 20);
      saveTask = this.scheduler.runAsyncTimer(this::flushIfDirty, var6, var6);
      activityTask = this.scheduler.runAsyncTimer(this::writeActivityFile, 40L, 36000L);
      this.getLogger().info("MistTags enabled with " + this.playerCache.size() + " cached player records.");
   }

   void disable() {
      if (this.animatedDialogs != null) {
         this.animatedDialogs.stopAll();
      }

      if (scheduler != null) {
         scheduler.cancel(saveTask);
         scheduler.cancel(activityTask);
      }
      try {
         if (storage != null && databaseEnabled) {
            tags.stop();
            flushIfDirty();
            writeActivityFile();
         }
      } finally {
         if (storage != null) storage.close();
         databaseEnabled = false;
         if (expansion != null) expansion.unregister();
         if (displayManager != null) displayManager.disable();
      }
   }

   @EventHandler
   public void onPlayerJoin(PlayerJoinEvent var1) {
      Player var2 = var1.getPlayer();
      PlayerTagData var3 = this.getOrCreate(var2.getUniqueId(), var2.getName());
      tags.seen(var3);
   }

   public Map<String, AnimationData> getAnimations() {
      return this.animations;
   }

   private void createAnimationConfig() {
      File var1 = new File(this.getDataFolder(), "animations.yml");
      if (!var1.exists()) {
         this.saveResource("animations.yml", false);
      }
   }

   private void createPlaceholderList() {
      File var1 = new File(this.getDataFolder(), "placeholders.txt");
      if (!var1.exists()) {
         this.saveResource("placeholders.txt", false);
      }
   }

   private void createCommandConfig() {
      File var1 = new File(this.getDataFolder(), "commands.yml");
      if (!var1.exists()) {
         this.saveResource("commands.yml", false);
      }
   }

   public void loadAnimations() {
      File var1 = new File(this.getDataFolder(), "animations.yml");
      YamlConfiguration var2 = new YamlConfiguration();

      try {
         var2.load(var1);
         YamlConfiguration var3 = new YamlConfiguration();

         try (InputStream var4 = this.getResource("animations.yml")) {
            if (var4 == null) {
               throw new IOException("Bundled animations.yml is missing");
            }

            var3.load(new InputStreamReader(var4, StandardCharsets.UTF_8));
         }

         boolean var13 = AnimationDefaults.needsCatalogUpgrade(var2, var3);
         int var5 = var13 ? AnimationDefaults.migrateLegacyBuiltins(var2) : 0;
         int var6 = var13 ? AnimationDefaults.mergeMissing(var2, var3) : 0;
         if (var13) {
            var2.set("builtin-catalog-version", var3.getInt("builtin-catalog-version", 1));

            try {
               Path var7 = new File(this.getDataFolder(), "animations.yml.pre-2.5.0.bak").toPath();
               if (!Files.exists(var7)) {
                  Files.copy(var1.toPath(), var7);
               }

               var2.save(var1);
               this.getLogger()
                  .info("Updated animations.yml: " + var6 + " missing presets added, " + var5 + " legacy presets converted to text templates. Backup kept.");
            } catch (IOException var9) {
               this.getLogger().warning("Animation updates are active in memory but could not be saved: " + var9.getMessage());
            }
         }
      } catch (Exception var11) {
         throw new IllegalArgumentException("Could not load animations.yml: " + var11.getMessage(), var11);
      }

      HashMap var12 = new HashMap();
      if (var2.contains("animations")) {
         for (String var15 : var2.getConfigurationSection("animations").getKeys(false)) {
            int var16 = Math.max(1, var2.getInt("animations." + var15 + ".update-ticks", 10));
            List var17 = var2.getStringList("animations." + var15 + ".frames");
            if (var17.isEmpty()) {
               this.getLogger().warning("animations.yml animation '" + var15 + "' has no frames and was skipped.");
            } else {
               var12.put(var15.toLowerCase(Locale.ROOT), new AnimationData(var17, var16, var2.getString("animations." + var15 + ".default-text", "")));
            }
         }

         this.animations.clear();
         this.animations.putAll(var12);
         this.getLogger().info("Loaded " + this.animations.size() + " animations.");
      }
   }

   public List<String> getTemplateAnimationIds() {
      return this.animations.entrySet().stream().filter(var0 -> var0.getValue().supportsCustomText()).map(Entry::getKey).sorted().toList();
   }

   public PlayerTagData getOrCreate(UUID var1, String var2) {
      return this.playerCache.compute(var1, (var1x, var2x) -> {
         if (var2x == null) {
            return new PlayerTagData(var1x, var2);
         } else {
            var2x.setName(var2);
            return (PlayerTagData)var2x;
         }
      });
   }

   public PlayerTagData getData(UUID var1) {
      return this.playerCache.get(var1);
   }

   TagService tags() { return tags; }

   public List<PlayerTagData> getAllPlayerData() {
      return List.copyOf(this.playerCache.values());
   }

   public String renderStoredRaw(String var1) {
      if (var1 == null) {
         return "";
      } else {
         AnimationSpec var2 = AnimationSpec.parse(var1);
         if (var2 != null) {
            AnimationData var3 = this.animations.get(var2.id());
            return var3 == null ? "" : MiniMessageSanitizer.toSafeString(var3.getCurrentFrame(var2.text()));
         } else {
            return MiniMessageSanitizer.toSafeString(var1);
         }
      }
   }

   public String plainTagText(String var1) {
      AnimationSpec var2 = AnimationSpec.parse(var1);
      return MiniMessageSanitizer.plainText(var2 == null ? var1 : (var2.text().isEmpty() ? this.renderStoredRaw(var1) : var2.text()));
   }

   private void sweepExpiredTags() {
      boolean expired = false;
      for (PlayerTagData data : playerCache.values()) {
         expired |= tags.expire(data);
      }
      if (expired && displayManager != null) displayManager.refreshAll();
   }

   public DisplayManager getDisplayManager() {
      return this.displayManager;
   }

   public boolean isStandaloneDisplayActive() {
      return this.displayMode == DisplayMode.STANDALONE;
   }

   public boolean isTabDisplayActive() {
      return this.displayMode == DisplayMode.TAB;
   }

   public String getDisplayModeName() {
      return this.displayMode.name().toLowerCase().replace('_', '-');
   }

   public boolean isDatabaseEnabled() {
      return this.databaseEnabled;
   }

   public CustomTagPolicy getCustomTagPolicy() {
      return this.customTagPolicy;
   }

   public MistTagsScheduler getScheduler() {
      return this.scheduler;
   }

   public MessageManager messages() {
      return this.messageManager;
   }

   public TagManageMenu getTagManageMenu() {
      return this.tagManageMenu;
   }

   public GroupTagManager getGroupTagManager() {
      return this.groupTagManager;
   }

   public void reloadAll() {
      if (this.animatedDialogs != null) {
         this.animatedDialogs.stopAll();
      }

      int var1 = this.getConfig().getInt("save-interval-seconds", 10);
      entrypoint.reloadConfig();
      this.messageManager.reload();
      this.getCommand("tags").setPermissionMessage(this.messageManager.raw("no-permission", Map.of()));
      this.createAnimationConfig();
      this.createPlaceholderList();
      this.createCommandConfig();
      if (this.commandAliasManager != null) {
         this.commandAliasManager.load();
      }

      this.loadAnimations();
      this.tagPresets.load();
      this.groupTagManager.load();
      this.customTagPolicy = new CustomTagPolicy(getConfig(), messageManager, getLogger());
      boolean var2 = Bukkit.getPluginManager().getPlugin("TAB") != null;
      if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
         new IntegrationAutoConfigurator(this).configureDetectedIntegrations();
      }

      DisplayMode resolved = resolveDisplayMode(var2);
      if (displayManager != null) {
         displayManager.disable();
         displayManager = null;
      }
      displayMode = resolved;
      if (resolved != DisplayMode.PLACEHOLDER_ONLY) {
         displayManager = new DisplayManager(this);
         displayManager.enable();
      }
      getLogger().info("Reload: display.mode resolves to " + getDisplayModeName() + ".");

      if (getConfig().getInt("save-interval-seconds", 10) != var1) {
         getLogger().warning("Changing save-interval-seconds requires a server restart.");
      }
   }

   private void loadDataConfig() throws SQLException, IOException, org.bukkit.configuration.InvalidConfigurationException {
      if (!getDataFolder().isDirectory() && !getDataFolder().mkdirs()) {
         throw new IOException("Could not create the plugin data directory");
      }
      storage = new TagStorage(storageUrl(), storageUsername(), storagePassword());
      Map<UUID, PlayerTagData> loaded = storage.load();
      playerCache.putAll(loaded);
      File legacy = new File(getDataFolder(), "data.yml");
      if (loaded.isEmpty() && legacy.isFile()) {
         loadLegacyDataYml(legacy);
         storage.importRecords(playerCache.values());
      }
      tags = new TagService(storage, uuid -> {
         if (displayManager != null) displayManager.refresh(uuid);
      });
      databaseEnabled = true;
   }

   private void loadLegacyDataYml(File var1) throws IOException, org.bukkit.configuration.InvalidConfigurationException {
      YamlConfiguration var2 = new YamlConfiguration();
      var2.load(var1);
      if (var2.contains("players")) {
         for (String var4 : var2.getConfigurationSection("players").getKeys(false)) {
            try {
               UUID var5 = UUID.fromString(var4);
               String var6 = "players." + var4 + ".";
               String var7 = var2.getString(var6 + "name", "Unknown");
               PlayerTagData var8 = new PlayerTagData(var5, var7);
               if (var2.contains(var6 + "prefix")) {
                  var8.setPrefix(var2.getString(var6 + "prefix"), var2.getLong(var6 + "prefix-expire", 0L));
               }

               if (var2.contains(var6 + "suffix")) {
                  var8.setSuffix(var2.getString(var6 + "suffix"), var2.getLong(var6 + "suffix-expire", 0L));
               }

               var8.setLastCustomPrefixChange(var2.getLong(var6 + "last-custom-prefix-change", 0L));
               var8.setLastCustomSuffixChange(var2.getLong(var6 + "last-custom-suffix-change", 0L));
               var8.setLastSeen(var2.getLong(var6 + "last-seen", 0L));
               this.playerCache.putIfAbsent(var5, var8);
            } catch (IllegalArgumentException var9) {
               this.getLogger().warning("Skipping malformed UUID key in data.yml: " + var4);
            }
         }
      }
   }

   private void flushIfDirty() {
      try {
         storage.flush();
      } catch (SQLException e) {
         getLogger().severe("Could not save queued tag changes: " + e.getMessage());
      }
   }

   private DisplayMode resolveDisplayMode(boolean var1) {
      String var2 = this.getConfig().getString("display.mode", "auto").toLowerCase();

      return switch (var2) {
         case "standalone" -> DisplayMode.STANDALONE;
         case "tab" -> var1 ? DisplayMode.TAB : DisplayMode.STANDALONE;
         case "placeholder-only" -> DisplayMode.PLACEHOLDER_ONLY;
         default -> autoDisplayMode(var1);
      };
   }

   private DisplayMode autoDisplayMode(boolean tabPresent) {
      if (shouldUseSmartPlaceholderHandoff(tabPresent)) return DisplayMode.PLACEHOLDER_ONLY;
      if (tabPresent) return DisplayMode.TAB;
      if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null && anyKnownDisplayPluginPresent()) {
         return DisplayMode.PLACEHOLDER_ONLY;
      }
      return DisplayMode.STANDALONE;
   }

   private boolean shouldUseSmartPlaceholderHandoff(boolean var1) {
      if (!this.getConfig().getBoolean("integrations.auto-configure", false)) {
         return false;
      } else {
         return Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null ? false : var1 || Bukkit.getPluginManager().getPlugin("LPC") != null;
      }
   }

   private boolean anyKnownDisplayPluginPresent() {
      List<String> var1 = this.getConfig().getStringList("display.known-display-plugins");
      if (var1.isEmpty()) {
         var1 = DEFAULT_KNOWN_DISPLAY_PLUGINS;
      }

      for (String var3 : var1) {
         if (!"LuckPerms".equalsIgnoreCase(var3) && Bukkit.getPluginManager().getPlugin(var3) != null) {
            return true;
         }
      }

      return false;
   }

   private void validateStartupConfigs() {
      this.validateSection("config.yml", this.getConfig(), List.of("display", "custom"));
      File var1 = new File(this.getDataFolder(), "animations.yml");
      YamlConfiguration var2 = YamlConfiguration.loadConfiguration(var1);
      this.validateSection("animations.yml", var2, List.of("animations"));
      File var3 = new File(this.getDataFolder(), "commands.yml");
      YamlConfiguration var4 = YamlConfiguration.loadConfiguration(var3);
      this.validateSection("commands.yml", var4, List.of("commands"));
   }

   private void validateSection(String var1, FileConfiguration var2, List<String> var3) {
      for (String var5 : var3) {
         if (!var2.isConfigurationSection(var5)) {
            this.getLogger().warning(var1 + " is missing section '" + var5 + "'. Defaults may be used, but check formatting.");
         }
      }
   }

   private String storageUrl() {
      String var1 = getConfig().getString("database.url", "");
      if (var1 != null && !var1.isBlank()) {
         return var1;
      } else {
         String var2 = this.getConfig().getString("storage.type", "sqlite").toLowerCase();
         if (!var2.equals("mysql") && !var2.equals("mariadb")) {
            String var7 = this.getConfig().getString("storage.sqlite.file", "misttags.db");
            if (var7 == null || var7.isBlank()) {
               var7 = "misttags.db";
            }

            File var8 = new File(var7);
            if (!var8.isAbsolute()) {
               var8 = new File(this.getDataFolder(), var7);
            }

            return "jdbc:sqlite:" + var8.getAbsolutePath();
         } else {
            String var3 = this.getConfig().getString("storage.mysql.host", "127.0.0.1");
            int var4 = this.getConfig().getInt("storage.mysql.port", 3306);
            String var5 = this.getConfig().getString("storage.mysql.database", "misttags");
            boolean var6 = this.getConfig().getBoolean("storage.mysql.use-ssl", false);
            return "jdbc:mysql://" + var3 + ":" + var4 + "/" + var5 + "?useSSL=" + var6 + "&characterEncoding=utf8&useUnicode=true";
         }
      }
   }

   private String storageUsername() {
      String var1 = this.getConfig().getString("database.username", "");
      return var1 != null && !var1.isBlank() ? var1 : this.getConfig().getString("storage.mysql.username", "");
   }

   private String storagePassword() {
      String var1 = this.getConfig().getString("database.password", "");
      return var1 != null && !var1.isBlank() ? var1 : this.getConfig().getString("storage.mysql.password", "");
   }

   private synchronized void writeActivityFile() {
      if (this.activityFile != null) {
         long var1 = System.currentTimeMillis() - 2592000000L;

         try {
            this.getDataFolder().mkdirs();

            try (FileWriter var3 = new FileWriter(this.activityFile, false)) {
               var3.write("username\tprefix\tsuffix\tlast_seen\n");

               for (PlayerTagData var5 : this.playerCache.values()) {
                  if (!var5.isEmpty()) {
                     long var6 = var5.getLastSeen();
                     if (var6 <= 0L || var6 >= var1) {
                        var3.write(
                           var5.getName()
                              + "\t"
                              + this.renderStoredRaw(var5.getPrefix())
                              + "\t"
                              + this.renderStoredRaw(var5.getSuffix())
                              + "\t"
                              + (var6 > 0L ? Instant.ofEpochMilli(var6) : "unknown")
                              + "\n"
                        );
                     }
                  }
               }
            }
         } catch (IOException var10) {
            this.getLogger().warning("Could not write active-tags.txt: " + var10.getMessage());
         }
      }
   }

   private static enum DisplayMode {
      STANDALONE,
      TAB,
      PLACEHOLDER_ONLY;
   }
}
