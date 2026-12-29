package com.mistdig.misttags;

import com.mistdig.misttags.tags.PlayerTagData;
import com.mistdig.misttags.tags.AnimationSpec;
import com.mistdig.misttags.format.TagColorUtil;
import com.mistdig.misttags.format.TagSpacingUtil;

import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

public class DisplayManager implements Listener {
   private static final String TEAM_PREFIX = "mt_";
   private final MistTagsRuntime plugin;
   private final TabBridge tabBridge;
   private ChatListener chatListener;
   private final boolean folia = MistTagsScheduler.isFoliaServer();

   public DisplayManager(MistTagsRuntime var1) {
      this.plugin = var1;
      this.tabBridge = var1.isTabDisplayActive() ? new TabBridge(var1) : null;
   }

   public void enable() {
      plugin.registerListener(this);
      if (folia && tabBridge == null && plugin.getConfig().getBoolean("display.nametag-and-tablist", true)) {
         plugin.getLogger().info("Folia display uses TAB or PlaceholderAPI for nametags and the tab list.");
      }
      if (this.plugin.getConfig().getBoolean("display.chat-format", true)) {
         this.chatListener = new ChatListener(this.plugin);
         plugin.registerListener(chatListener);
      }

      for (Player var2 : Bukkit.getOnlinePlayers()) {
         this.plugin.getScheduler().runForPlayer(var2, () -> this.applyDisplay(var2));
      }
   }

   public void disable() {
      HandlerList.unregisterAll(this);
      if (this.chatListener != null) {
         HandlerList.unregisterAll(this.chatListener);
         this.chatListener = null;
      }

      if (folia) return;
      Scoreboard var1 = Bukkit.getScoreboardManager().getMainScoreboard();

      for (Player var3 : Bukkit.getOnlinePlayers()) {
         Team var4 = var1.getTeam(this.teamName(var3.getUniqueId()));
         if (var4 != null) {
            var4.unregister();
         }

         if (this.tabBridge != null) {
            this.tabBridge.clear(var3);
            this.tabBridge.clearCache(var3.getUniqueId());
         }
      }
   }

   @EventHandler
   public void onJoin(PlayerJoinEvent var1) {
      Player var2 = var1.getPlayer();
      this.plugin.getOrCreate(var2.getUniqueId(), var2.getName());
      this.plugin.getScheduler().runForPlayer(var2, () -> this.applyDisplay(var2));
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onQuit(PlayerQuitEvent var1) {
      if (!folia) {
         Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
         Team team = board.getTeam(teamName(var1.getPlayer().getUniqueId()));
         if (team != null) team.unregister();
      }

      if (this.tabBridge != null) {
         this.tabBridge.clearCache(var1.getPlayer().getUniqueId());
      }
   }

   public void refresh(UUID var1) {
      Player var2 = Bukkit.getPlayer(var1);
      if (var2 != null) {
         this.plugin.getScheduler().runForPlayer(var2, () -> this.applyDisplay(var2));
      }
   }

   public void refreshAll() {
      for (Player var2 : Bukkit.getOnlinePlayers()) {
         this.plugin.getScheduler().runForPlayer(var2, () -> this.applyDisplay(var2));
      }
   }

   public void refreshAnimatedPlayers() {
      for (Player var2 : Bukkit.getOnlinePlayers()) {
         PlayerTagData var3 = this.plugin.getData(var2.getUniqueId());
         if (var3 != null) {
            boolean var4 = this.startsWithAnim(this.plugin.effectiveTag(var3, true)) || this.startsWithAnim(this.plugin.effectiveTag(var3, false));
            if (var4) {
               this.plugin.getScheduler().runForPlayer(var2, () -> this.applyDisplay(var2));
            }
         }
      }
   }

   private boolean startsWithAnim(String var1) {
      return AnimationSpec.parse(var1) != null;
   }

   private void applyDisplay(Player var1) {
      if (this.plugin.isTabDisplayActive()) {
         this.applyTab(var1);
      } else if (!folia) {
         this.applyTeam(var1);
      }
   }

   private void applyTab(Player var1) {
      if (this.tabBridge != null && this.tabBridge.isAvailable()) {
         PlayerTagData var2 = this.plugin.getData(var1.getUniqueId());
         String var3 = TagSpacingUtil.prefix(this.resolvePlain(this.plugin.effectiveTag(var2, true)));
         String var4 = TagSpacingUtil.suffix(this.resolvePlain(this.plugin.effectiveTag(var2, false)));
         String var5 = TagColorUtil.colorTagForMiniMessage(this.resolveRaw(this.plugin.effectiveTag(var2, true)));
         this.tabBridge.apply(var1, var3 + var5, var4);
      }
   }

   private void applyTeam(Player var1) {
      if (this.plugin.getConfig().getBoolean("display.nametag-and-tablist", true)) {
         PlayerTagData var2 = this.plugin.getData(var1.getUniqueId());
         Scoreboard var3 = Bukkit.getScoreboardManager().getMainScoreboard();
         String var4 = this.teamName(var1.getUniqueId());
         Team var5 = var3.getTeam(var4);
         if (var5 == null) {
            var5 = var3.registerNewTeam(var4);
         }

         TeamTagRenderer.apply(
            var5,
            TagSpacingUtil.prefix(this.resolveRaw(this.plugin.effectiveTag(var2, true))),
            TagSpacingUtil.suffix(this.resolveRaw(this.plugin.effectiveTag(var2, false)))
         );
         ChatColor var6 = TagColorUtil.deriveLastColor(this.resolveRaw(this.plugin.effectiveTag(var2, true)));
         if (var6 == null) {
            var6 = ChatColor.RESET;
         }

         if (var6 != null) {
            try {
               var5.setColor(var6);
            } catch (NoSuchMethodError var8) {
            }
         }

         if (!var5.hasEntry(var1.getName())) {
            var5.addEntry(var1.getName());
         }
      }
   }

   private String resolvePlain(String var1) {
      return this.resolveRaw(var1);
   }

   private String resolveRaw(String var1) {
      return this.plugin.renderStoredRaw(var1);
   }

   private String teamName(UUID var1) {
      return "mt_" + var1;
   }
}
