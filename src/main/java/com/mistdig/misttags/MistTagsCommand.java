package com.mistdig.misttags;

import com.mistdig.misttags.tags.TagType;
import com.mistdig.misttags.tags.PlayerTagData;
import com.mistdig.misttags.tags.AnimationSpec;
import com.mistdig.misttags.format.MiniMessageSanitizer;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

public class MistTagsCommand implements CommandExecutor, TabCompleter {
   private static final List<String> ADD_REMOVE_SUBCOMMANDS = List.of("addprefix", "addsuffix", "removeprefix", "removesuffix");
   private static final List<String> ROOT_SUBCOMMANDS = List.of(
      "addprefix", "addsuffix", "removeprefix", "removesuffix", "list", "check", "stats", "preview", "reload", "createtag"
   );
   private final MistTagsRuntime plugin;
   private final TagCommand tagCommand;
   private final Map<UUID, MistTagsCommand.PreviewSession> previews = new ConcurrentHashMap<>();
   private final PresetCreatorFlow creator;

   public MistTagsCommand(MistTagsRuntime var1, TagCommand var2) {
      this.plugin = var1;
      this.tagCommand = var2;
      this.creator = new PresetCreatorFlow(var1, this::startPreview);
   }

   public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
      if (var1 instanceof Player var5) {
         this.plugin.animatedDialogs().stop(var5, true);
      }

      if (var4.length < 1) {
         this.sendHelp(var1);
         return true;
      } else {
         String var11 = var4[0].toLowerCase();
         String[] var6 = Arrays.copyOfRange(var4, 1, var4.length);
         if (var11.equals("presetflow")) {
            return this.creator.handle(var1, var6);
         } else if (var11.equals("animationpage")) {
            if (!this.hasStaffPermission(var1, "misttags.check")) {
               this.plugin.messages().send(var1, "no-permission");
               return true;
            } else {
               if (var1 instanceof Player var7 && var6.length == 3 && TagPresetManager.validType(var6[1])) {
                  PlayerTagData var8 = this.findData(var6[0]);

                  try {
                     if (var8 != null) {
                        PaperDialogUtil.showAnimationDialog(this.plugin, var7, var8, var6[1], Integer.parseInt(var6[2]));
                     }
                  } catch (NumberFormatException var10) {
                     this.plugin.messages().send(var1, "usage-check");
                  }
               }

               return true;
            }
         } else if (var11.equals("createtag") || var11.equals("savepreset")) {
            return this.handlePreset(var1, var11, var6);
         } else if (var11.equals("reload")) {
            return this.handleReload(var1);
         } else if (var11.equals("list")) {
            return this.handleList(var1, var6);
         } else if (var11.equals("check")) {
            return this.handleCheck(var1, var6);
         } else if (var11.equals("checktime")) {
            return this.handleCheckTime(var1, var6);
         } else if (var11.equals("editprefix") || var11.equals("editsuffix")) {
            return this.handleEditSuggestion(var1, var11, var6);
         } else if (var11.equals("setprefixraw") || var11.equals("setsuffixraw")) {
            return this.handleDialogSave(var1, var11, var6);
         } else if (var11.equals("setprefixanim") || var11.equals("setsuffixanim")) {
            return this.handleDialogAnimation(var1, var11, var6);
         } else if (var11.equals("noop")) {
            if (!this.hasStaffPermission(var1, "misttags.check")) {
               this.plugin.messages().send(var1, "no-permission");
            }

            return true;
         } else if (var11.equals("stats")) {
            return this.handleStats(var1);
         } else if (var11.equals("preview")) {
            return this.handlePreview(var1, var6);
         } else if (ADD_REMOVE_SUBCOMMANDS.contains(var11)) {
            return this.tagCommand.handle(var1, var11, var6);
         } else {
            this.sendHelp(var1);
            return true;
         }
      }
   }

   private boolean handleReload(CommandSender var1) {
      if (!this.hasPluginPermission(var1, "misttags.reload")) {
         this.plugin.messages().send(var1, "no-permission");
         return true;
      } else {
         if (MistTagsScheduler.isFoliaServer()) {
            plugin.getScheduler().runGlobalNow(() -> reloadFor(var1));
         } else {
            reloadFor(var1);
         }
         return true;
      }
   }

   private void reloadFor(CommandSender sender) {
      Runnable response;
      try {
         plugin.reloadAll();
         response = () -> plugin.messages().send(sender, "reloaded");
      } catch (RuntimeException failure) {
         plugin.getLogger().severe("Error during /misttags reload: " + failure);
         response = () -> plugin.messages().send(sender, "reload-failed",
               Map.of("error", String.valueOf(failure.getMessage())));
      }
      if (MistTagsScheduler.isFoliaServer() && sender instanceof Player player) {
         plugin.getScheduler().runForPlayer(player, response);
      } else {
         response.run();
      }
   }

   private boolean handlePreset(CommandSender var1, String var2, String[] var3) {
      if (!var1.hasPermission("misttags.tags.create")) {
         this.plugin.messages().send(var1, "no-permission");
         return true;
      } else if (var2.equals("createtag") && var3.length == 0 && var1 instanceof Player var9) {
         this.creator.begin(var9, null);
         return true;
      } else if (var3.length == 0 || !TagPresetManager.validType(var3[0])) {
         this.plugin.messages().send(var1, "tags-create-usage");
         return true;
      } else if (!var2.equals("createtag")) {
         if (var3.length >= 5 && var3[1].matches("[a-z0-9_-]{1,48}")) {
            String var8 = var3[2].equals("-") ? "misttags.tag." + var3[1] : var3[2];
            if (var8.equals("public")) {
               var8 = "";
            }

            if (!var8.isEmpty() && !var8.matches("[a-zA-Z0-9_.-]{1,128}")) {
               this.plugin.messages().send(var1, "tags-create-failed");
               return true;
            } else {
               String var5 = String.join(" ", Arrays.copyOfRange(var3, 4, var3.length)).trim();
               if (!var3[3].equals("none")) {
                  if (!this.plugin.getAnimations().containsKey(var3[3])) {
                     this.plugin.messages().send(var1, "animation-missing", Map.of("animation", var3[3]));
                     return true;
                  }

                  var5 = new AnimationSpec(var3[3], MiniMessageSanitizer.plainText(var5)).store();
               }

               try {
                  this.plugin.getTagPresets().create(var3[1], var3[0], var5, var8);
                  this.plugin.messages().send(var1, "tags-created", Map.of("tag", var3[1]));
               } catch (IllegalArgumentException | IOException var7) {
                  this.plugin.messages().send(var1, "tags-create-failed");
                  this.plugin.getLogger().warning("Preset creation failed: " + var7.getMessage());
               }

               return true;
            }
         } else {
            this.plugin.messages().send(var1, "tags-create-failed");
            return true;
         }
      } else if (var1 instanceof Player var4) {
         this.creator.begin(var4, var3[0]);
         return true;
      } else {
         this.plugin.messages().send(var1, "check-player-only");
         return true;
      }
   }

   private void sendHelp(CommandSender var1) {
      this.plugin.messages().send(var1, "help-title");
      if (this.canUseRoot(var1, "createtag")) {
         this.plugin.messages().send(var1, "tags-create-usage");
      }

      if (this.canUseRoot(var1, "addprefix")) {
         this.plugin.messages().send(var1, "help-addprefix");
      }

      if (this.canUseRoot(var1, "addsuffix")) {
         this.plugin.messages().send(var1, "help-addsuffix");
      }

      if (this.canUseRoot(var1, "removeprefix")) {
         this.plugin.messages().send(var1, "help-removeprefix");
      }

      if (this.canUseRoot(var1, "removesuffix")) {
         this.plugin.messages().send(var1, "help-removesuffix");
      }

      if (this.canUseRoot(var1, "reload")) {
         this.plugin.messages().send(var1, "help-reload");
      }

      if (this.canUseRoot(var1, "list")) {
         this.plugin.messages().send(var1, "help-list");
      }

      if (this.canUseRoot(var1, "check")) {
         this.plugin.messages().send(var1, "help-check");
      }

      if (this.canUseRoot(var1, "stats")) {
         this.plugin.messages().send(var1, "help-stats");
      }

      if (this.canUseRoot(var1, "preview")) {
         this.plugin.messages().send(var1, "help-preview");
      }
   }

   private boolean handleList(CommandSender var1, String[] var2) {
      if (!this.hasStaffPermission(var1, "misttags.list")) {
         this.plugin.messages().send(var1, "no-permission");
         return true;
      } else if (var2.length > 0) {
         String var6 = var2[0];

         for (PlayerTagData var8 : this.plugin.getAllPlayerData()) {
            if (var8.getName().equalsIgnoreCase(var6)) {
               this.sendListRow(var1, var8, true);
               return true;
            }
         }

         this.plugin.messages().send(var1, "list-missing", Map.of("player", var6));
         return true;
      } else {
         int var3 = 0;
         this.plugin.messages().send(var1, "list-header");

         for (PlayerTagData var5 : this.plugin.getAllPlayerData()) {
            if (!var5.isEmpty()) {
               var3++;
               this.sendListRow(var1, var5, false);
               if (var3 >= 25) {
                  this.plugin.messages().send(var1, "list-more", Map.of("limit", "25"));
                  break;
               }
            }
         }

         if (var3 == 0) {
            this.plugin.messages().send(var1, "list-empty");
         }

         return true;
      }
   }

   private boolean handleCheck(CommandSender var1, String[] var2) {
      if (!this.hasStaffPermission(var1, "misttags.check")) {
         this.plugin.messages().send(var1, "no-permission");
         return true;
      } else if (var1 instanceof Player var3) {
         if (var2.length < 1) {
            this.plugin.messages().send(var1, "usage-check");
            return true;
         } else {
            PlayerTagData var4 = this.findData(var2[0]);
            if (var4 == null) {
               this.plugin.messages().send(var1, "list-missing", Map.of("player", var2[0]));
               return true;
            } else {
               this.plugin.getTagManageMenu().open(var3, var4);
               return true;
            }
         }
      } else {
         this.plugin.messages().send(var1, "check-player-only");
         return true;
      }
   }

   private boolean handleCheckTime(CommandSender var1, String[] var2) {
      if (!this.hasStaffPermission(var1, "misttags.check")) {
         this.plugin.messages().send(var1, "no-permission");
         return true;
      } else if (var2.length < 2) {
         this.plugin.messages().send(var1, "usage-check");
         return true;
      } else {
         PlayerTagData var3 = this.findData(var2[0]);
         if (var3 == null) {
            this.plugin.messages().send(var1, "list-missing", Map.of("player", var2[0]));
            return true;
         } else {
            String var4 = var2[1].equalsIgnoreCase("suffix") ? "suffix" : "prefix";
            String var5 = var4.equals("prefix") ? var3.getPrefix() : var3.getSuffix();
            long var6 = var4.equals("prefix") ? var3.getPrefixExpire() : var3.getSuffixExpire();
            if (var1 instanceof Player var8 && PaperDialogUtil.showTimeDialog(this.plugin, var8, var3, var4)) {
               return true;
            } else {
               this.plugin.messages().send(var1, "check-time", Map.of("player", var3.getName(), "type", var4, "time", this.timeLeft(var5, var6)));
               return true;
            }
         }
      }
   }

   private boolean handleEditSuggestion(CommandSender var1, String var2, String[] var3) {
      if (var1 instanceof Player var4) {
         if (!this.hasStaffPermission(var1, "misttags.check")) {
            this.plugin.messages().send(var1, "no-permission");
            return true;
         } else if (var3.length < 1) {
            this.plugin.messages().send(var1, "usage-check");
            return true;
         } else {
            String var5 = var2.equals("editprefix") ? "prefix" : "suffix";
            PlayerTagData var6 = this.findData(var3[0]);
            if (var6 == null) {
               this.plugin.messages().send(var1, "list-missing", Map.of("player", var3[0]));
               return true;
            } else if (PaperDialogUtil.showEditDialog(this.plugin, var4, var6, var5)) {
               return true;
            } else {
               String var7 = "/mt add" + var5 + " " + var3[0] + " 30m ";
               ClickableMessageUtil.sendSuggestCommand(
                  var4, this.plugin.messages().prefix() + ChatColor.YELLOW + "Click here to edit " + var3[0] + "'s " + var5 + ".", var7
               );
               return true;
            }
         }
      } else {
         this.plugin.messages().send(var1, "check-player-only");
         return true;
      }
   }

   private boolean handleDialogSave(CommandSender var1, String var2, String[] var3) {
      if (!this.hasStaffPermission(var1, "misttags.check")) {
         this.plugin.messages().send(var1, "no-permission");
         return true;
      } else if (var3.length < 2) {
         this.plugin.messages().send(var1, "usage-check");
         return true;
      } else {
         PlayerTagData var4 = this.findData(var3[0]);
         if (var4 == null) {
            this.plugin.messages().send(var1, "list-missing", Map.of("player", var3[0]));
            return true;
         } else {
            String var5 = var2.equals("setprefixraw") ? "prefix" : "suffix";
            String var6 = var3[1];
            boolean var7 = this.isPermanentDuration(var6);
            Duration var8 = var7 ? Duration.ZERO : DurationParser.parse(var6);
            if (var7 || var8 != null && !var8.isZero() && !var8.isNegative()) {
               long var9 = var7 ? 0L : System.currentTimeMillis() + var8.toMillis();
               String var11 = MiniMessageSanitizer.toSafeString(String.join(" ", Arrays.copyOfRange(var3, 2, var3.length)).trim());
               AnimationSpec var12 = AnimationSpec.fromInput(var11);
               if (var12 != null) {
                  if (!this.plugin.getAnimations().containsKey(var12.id())) {
                     this.plugin.messages().send(var1, "animation-missing", Map.of("animation", var12.id()));
                     return true;
                  }

                  var11 = var12.store();
               }

               plugin.tags().assign(var4, TagType.fromLabel(var5), var11.isBlank() ? null : var11, var9, false);
               String var13 = var7 ? "permanent" : "expires in " + DurationParser.describe(var8);
               this.plugin.messages().send(var1, "set-tag", Map.of("type", var5, "player", var4.getName(), "expiry", var13));
               if (var1 instanceof Player var14) {
                  if (!var11.isBlank() && AnimationSpec.parse(var11) == null && PaperDialogUtil.showAnimationDialog(this.plugin, var14, var4, var5)) {
                     return true;
                  }

                  this.plugin.getTagManageMenu().open(var14, var4);
               }

               return true;
            } else {
               this.plugin.messages().send(var1, "invalid-duration");
               return true;
            }
         }
      }
   }

   private boolean handleDialogAnimation(CommandSender var1, String var2, String[] var3) {
      if (!this.hasStaffPermission(var1, "misttags.check")) {
         this.plugin.messages().send(var1, "no-permission");
         return true;
      } else if (var3.length < 2) {
         this.plugin.messages().send(var1, "usage-check");
         return true;
      } else {
         PlayerTagData var4 = this.findData(var3[0]);
         if (var4 == null) {
            this.plugin.messages().send(var1, "list-missing", Map.of("player", var3[0]));
            return true;
         } else {
            String var5 = var2.equals("setprefixanim") ? "prefix" : "suffix";
            String var6 = var3[1].toLowerCase();
            String var7 = var5.equals("prefix") ? var4.getPrefix() : var4.getSuffix();
            long var8 = var5.equals("prefix") ? var4.getPrefixExpire() : var4.getSuffixExpire();
            if (var7 != null && !var7.isBlank()) {
               String var12 = this.plugin.plainTagText(var7);
               if (var6.equals("none")) {
                  String var11 = AnimationSpec.parse(var7) == null ? var7 : var12;
                  plugin.tags().assign(var4, TagType.fromLabel(var5), var11, var8, false);
               } else {
                  if (!this.plugin.getAnimations().containsKey(var6)) {
                     this.plugin.messages().send(var1, "animation-missing", Map.of("animation", var6));
                     if (var1 instanceof Player var16) {
                        PaperDialogUtil.showAnimationDialog(this.plugin, var16, var4, var5);
                     }

                     return true;
                  }

                  if (!this.plugin.getAnimations().get(var6).supportsCustomText()) {
                     this.plugin.messages().send(var1, "animation-template-required");
                     if (var1 instanceof Player var15) {
                        PaperDialogUtil.showAnimationDialog(this.plugin, var15, var4, var5);
                     }

                     return true;
                  }

                  String var13 = new AnimationSpec(var6, var12).store();
                  plugin.tags().assign(var4, TagType.fromLabel(var5), var13, var8, false);
               }


               this.plugin
                  .messages()
                  .send(
                     var1,
                     "set-tag",
                     Map.of("type", var5, "player", var4.getName(), "expiry", var6.equals("none") ? "without animation" : "using anim:" + var6)
                  );
               if (var1 instanceof Player var14) {
                  this.plugin.getTagManageMenu().open(var14, var4);
               }

               return true;
            } else {
               this.plugin.messages().send(var1, "no-active-tag", Map.of("player", var4.getName(), "type", var5));
               if (var1 instanceof Player var10) {
                  this.plugin.getTagManageMenu().open(var10, var4);
               }

               return true;
            }
         }
      }
   }

   private boolean isPermanentDuration(String var1) {
      if (var1 == null) {
         return false;
      } else {
         String var2 = var1.toLowerCase();
         return var2.equals("permanent") || var2.equals("perm") || var2.equals("forever") || var2.equals("never") || var2.equals("0");
      }
   }

   private boolean handleStats(CommandSender var1) {
      if (!this.hasStaffPermission(var1, "misttags.stats")) {
         this.plugin.messages().send(var1, "no-permission");
         return true;
      } else {
         int var2 = 0;
         int var3 = 0;
         int var4 = 0;

         for (PlayerTagData var6 : this.plugin.getAllPlayerData()) {
            boolean var7 = false;
            if (var6.getPrefix() != null) {
               var2++;
               var7 |= AnimationSpec.parse(var6.getPrefix()) != null;
            }

            if (var6.getSuffix() != null) {
               var3++;
               var7 |= AnimationSpec.parse(var6.getSuffix()) != null;
            }

            if (var7) {
               var4++;
            }
         }

         long var8 = this.plugin.getAnimations().values().stream().filter(var0 -> var0.getFrameCount() > 1).count();
         this.plugin
            .messages()
            .send(
               var1,
               "stats",
               Map.of(
                  "active_prefixes",
                  String.valueOf(var2),
                  "active_suffixes",
                  String.valueOf(var3),
                  "animations_loaded",
                  String.valueOf(this.plugin.getAnimations().size()),
                  "animations_running",
                  String.valueOf(var8),
                  "animated_players",
                  String.valueOf(var4)
               )
            );
         return true;
      }
   }

   private boolean handlePreview(CommandSender var1, String[] var2) {
      if (var1 instanceof Player var3) {
         if (!this.hasPluginPermission(var1, "misttags.preview")) {
            this.plugin.messages().send(var1, "no-permission");
            return true;
         } else if (var2.length == 1 && var2[0].equalsIgnoreCase("clear")) {
            this.cancelPreview(var3);
            ActionBarUtil.send(var3, "");
            this.plugin.messages().send(var1, "preview-cleared");
            return true;
         } else if (var2.length < 1) {
            this.plugin.messages().send(var1, "usage-preview");
            return true;
         } else {
            String var4 = MiniMessageSanitizer.toSafeString(String.join(" ", var2));
            AnimationSpec var5 = AnimationSpec.fromInput(var4);
            if (var5 != null) {
               if (!this.plugin.getAnimations().containsKey(var5.id())) {
                  this.plugin.messages().send(var1, "animation-missing", Map.of("animation", var5.id()));
                  return true;
               }

               var4 = var5.store();
            }

            this.startPreview(var3, var4);
            return true;
         }
      } else {
         this.plugin.messages().send(var1, "preview-console-only");
         return true;
      }
   }

   private void startPreview(Player var1, String var2) {
      this.cancelPreview(var1);
      MistTagsScheduler.Handle var4 = this.plugin
         .getScheduler()
         .runForPlayerTimer(var1, () -> ActionBarUtil.send(var1, this.plugin.renderStoredRaw(var2)), 0L, 2L);
      MistTagsCommand.PreviewSession var5 = new MistTagsCommand.PreviewSession(var4);
      this.previews.put(var1.getUniqueId(), var5);
      this.plugin.getScheduler().runGlobalDelayed(() -> {
         if (this.previews.remove(var1.getUniqueId(), var5)) {
            this.plugin.getScheduler().cancel(var5.task());
            MistTagsScheduler.Handle var3 = this.plugin.getScheduler().runForPlayerTimer(var1, () -> ActionBarUtil.send(var1, ""), 0L, 5L);
            this.plugin.getScheduler().runGlobalDelayed(() -> this.plugin.getScheduler().cancel(var3), 25L);
         }
      }, 100L);
      this.plugin.getLogger().info(var1.getName() + " previewed MistTag '" + var2 + "'.");
      this.plugin.messages().send(var1, "preview-started");
   }

   private void cancelPreview(Player var1) {
      MistTagsCommand.PreviewSession var2 = this.previews.remove(var1.getUniqueId());
      if (var2 != null) {
         this.plugin.getScheduler().cancel(var2.task());
      }
   }

   private PlayerTagData findData(String var1) {
      for (PlayerTagData var3 : this.plugin.getAllPlayerData()) {
         if (var3.getName() != null && var3.getName().equalsIgnoreCase(var1)) {
            return var3;
         }
      }

      return null;
   }

   private void sendListRow(CommandSender var1, PlayerTagData var2, boolean var3) {
      String var4 = (var3 ? this.plugin.messages().prefix() + " " : "")
         + ChatColor.YELLOW
         + var2.getName()
         + ChatColor.GRAY
         + " prefix="
         + this.rendered(var2.getPrefix())
         + ChatColor.GRAY
         + " suffix="
         + this.rendered(var2.getSuffix());
      if (var1 instanceof Player var5) {
         ClickableMessageUtil.sendRunCommand(var5, var4, "/mt check " + var2.getName(), ChatColor.YELLOW + "Click to manage " + var2.getName() + "'s MistTags");
      } else {
         var1.sendMessage(var4);
      }
   }

   private String rendered(String var1) {
      return var1 == null ? ChatColor.GRAY + "(none)" : MiniMessageSanitizer.toLegacy(this.plugin.renderStoredRaw(var1));
   }

   private String timeLeft(String var1, long var2) {
      if (var1 == null) {
         return "no active tag";
      } else if (var2 <= 0L) {
         return "permanent";
      } else {
         long var4 = var2 - System.currentTimeMillis();
         return var4 <= 0L ? "expired" : DurationParser.describe(Duration.ofMillis(var4));
      }
   }

   public List<String> onTabComplete(CommandSender var1, Command var2, String var3, String[] var4) {
      if (var4.length == 1) {
         List var9 = ROOT_SUBCOMMANDS.stream().filter(var2x -> this.canUseRoot(var1, var2x)).toList();
         ArrayList var11 = new ArrayList();
         StringUtil.copyPartialMatches(var4[0], var9, var11);
         return var11;
      } else {
         String var5 = var4[0].toLowerCase();
         if (!this.canUseRoot(var1, var5)) {
            return List.of();
         } else if (var5.equals("createtag") && var4.length == 2) {
            return List.of("prefix", "suffix");
         } else if ((var5.equals("list") || var5.equals("check")) && var4.length == 2) {
            return this.tagCommand.playerNameSuggestions(var4[1]);
         } else if (var5.equals("preview") && var4.length == 2) {
            ArrayList var10 = new ArrayList();
            var10.add("<Raw MiniMessage Text>");

            for (String var8 : this.plugin.getAnimations().keySet()) {
               var10.add("anim:" + var8);
            }

            return var10;
         } else if (!ADD_REMOVE_SUBCOMMANDS.contains(var5)) {
            return List.of();
         } else {
            String[] var6 = Arrays.copyOfRange(var4, 1, var4.length);
            return this.tagCommand.complete(var1, var5, var6);
         }
      }
   }

   private boolean canUseRoot(CommandSender var1, String var2) {
      return switch (var2) {
         case "createtag" -> var1.hasPermission("misttags.tags.create");
         case "addprefix" -> this.hasStaffPermission(var1, "misttags.manage.addprefix") || var1.hasPermission("misttags.custom");
         case "addsuffix" -> this.hasStaffPermission(var1, "misttags.manage.addsuffix") || var1.hasPermission("misttags.custom");
         case "removeprefix" -> this.hasStaffPermission(var1, "misttags.manage.removeprefix") || var1.hasPermission("misttags.custom");
         case "removesuffix" -> this.hasStaffPermission(var1, "misttags.manage.removesuffix") || var1.hasPermission("misttags.custom");
         case "list" -> this.hasStaffPermission(var1, "misttags.list");
         case "check" -> this.hasStaffPermission(var1, "misttags.check");
         case "stats" -> this.hasStaffPermission(var1, "misttags.stats");
         case "preview" -> this.hasPluginPermission(var1, "misttags.preview");
         case "reload" -> this.hasPluginPermission(var1, "misttags.reload");
         default -> false;
      };
   }

   private boolean hasStaffPermission(CommandSender var1, String var2) {
      return this.hasPluginPermission(var1, var2) || var1.hasPermission("misttags.manage");
   }

   private boolean hasPluginPermission(CommandSender var1, String var2) {
      return var1.hasPermission(var2) || var1.hasPermission("misttags.admin") || var1.hasPermission("misttags.*") || var1.hasPermission("*");
   }

   private record PreviewSession(MistTagsScheduler.Handle task) {
   }
}
