package com.mistdig.misttags;

import com.mistdig.misttags.tags.AnimationSpec;
import com.mistdig.misttags.format.MiniMessageSanitizer;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

final class PresetCreatorFlow {
   private static final int PAGE_SIZE = 6;
   private final MistTagsRuntime plugin;
   private final BiConsumer<Player, String> preview;
   private final Map<UUID, PresetCreatorFlow.Draft> drafts = new ConcurrentHashMap<>();

   PresetCreatorFlow(MistTagsRuntime var1, BiConsumer<Player, String> var2) {
      this.plugin = var1;
      this.preview = var2;
   }

   void begin(Player var1, String var2) {
      PresetCreatorFlow.Draft var3 = new PresetCreatorFlow.Draft(var2 == null ? "prefix" : var2, "", "-", "");
      this.drafts.put(var1.getUniqueId(), var3);
      if (var2 == null) {
         this.types(var1, var3);
      } else {
         this.name(var1, var3);
      }
   }

   boolean handle(CommandSender var1, String[] var2) {
      if (!var1.hasPermission("misttags.tags.create")) {
         this.plugin.messages().send(var1, "no-permission");
         return true;
      } else if (!(var1 instanceof Player var3)) {
         this.plugin.messages().send(var1, "check-player-only");
         return true;
      } else {
         this.drafts.values().removeIf(var0 -> var0.expires < System.currentTimeMillis());
         PresetCreatorFlow.Draft var4 = this.drafts.get(var3.getUniqueId());
         if (var4 != null && var2.length >= 2 && var4.token.equals(var2[0])) {
            try {
               String var5 = var2[1];
               switch (var5) {
                  case "types":
                     this.types(var3, var4);
                     break;
                  case "type":
                     if (var2.length == 3 && TagPresetManager.validType(var2[2])) {
                        var4.type = var2[2];
                        this.name(var3, var4);
                     }
                     break;
                  case "text":
                     String var9 = String.join(" ", Arrays.copyOfRange(var2, 2, var2.length)).trim();
                     if (!validDetails(var4.type, "tag", "-", var9)) {
                        this.plugin.messages().send(var3, "tags-draft-invalid");
                        this.name(var3, var4);
                        return true;
                     }

                     var4.text = var9;
                     if (var4.id.isEmpty()) {
                        var4.id = this.makeId(var9);
                     }

                     this.animationChoice(var3, var4);
                     break;
                  case "access":
                     this.access(var3, var4);
                     break;
                  case "mode":
                     this.animationChoice(var3, var4);
                     break;
                  case "public":
                     var4.permission = "public";
                     this.review(var3, var4);
                     break;
                  case "restricted":
                     var4.permission = "-";
                     this.review(var3, var4);
                     break;
                  case "customaccess":
                     if (!PaperDialogUtil.showTextQuestion(
                        this.plugin,
                        var3,
                        this.msg("tags-access-title"),
                        this.msg("tags-access-help"),
                        "permission",
                        this.msg("tags-permission-label"),
                        "misttags.tag." + var4.id,
                        128,
                        this.command(var4, "permission $(permission)"),
                        this.button(this.msg("tags-back"), "", var4, "access")
                     )) {
                        this.unavailable(var3);
                     }
                     break;
                  case "permission":
                     if (var2.length == 3 && var2[2].matches("[a-zA-Z0-9_.-]{1,128}")) {
                        var4.permission = var2[2];
                        this.review(var3, var4);
                        break;
                     }

                     this.plugin.messages().send(var3, "tags-draft-invalid");
                     this.access(var3, var4);
                     return true;
                  case "cancel":
                     this.drafts.remove(var3.getUniqueId());
                     PaperDialogUtil.closeDialog(this.plugin, var3);
                     break;
                  case "page":
                     this.animations(var3, var4, var2.length > 2 ? Integer.parseInt(var2[2]) : 0);
                     break;
                  case "edit":
                     this.name(var3, var4);
                     break;
                  case "choose":
                     if (var2.length != 3 || !var2[2].equals("none") && !this.plugin.getAnimations().containsKey(var2[2])) {
                        this.plugin.messages().send(var3, "tags-draft-invalid");
                        return true;
                     }

                     if (!var2[2].equals("none") && !this.plugin.getAnimations().get(var2[2]).supportsCustomText()) {
                        this.plugin.messages().send(var3, "animation-template-required");
                        this.animationChoice(var3, var4);
                        return true;
                     }

                     var4.animation = var2[2];
                     this.access(var3, var4);
                     break;
                  case "review":
                     this.review(var3, var4);
                     break;
                  case "preview":
                     this.preview.accept(var3, var4.stored());
                     ClickableMessageUtil.sendRunCommand(
                        var3, this.msg("tags-return-review"), "/" + this.command(var4, "review"), this.msg("tags-return-review")
                     );
                     break;
                  case "save":
                     if (!validDetails(var4.type, var4.id, var4.permission, var4.text)) {
                        this.plugin.messages().send(var3, "tags-draft-invalid");
                        return true;
                     }

                     String var7 = var4.permission.equals("-") ? "misttags.tag." + var4.id : (var4.permission.equals("public") ? "" : var4.permission);
                     this.plugin.getTagPresets().create(var4.id, var4.type, var4.stored(), var7);
                     this.drafts.remove(var3.getUniqueId(), var4);
                     this.plugin.messages().send(var3, "tags-created", Map.of("tag", var4.id));
                     break;
                  default:
                     this.plugin.messages().send(var3, "tags-draft-invalid");
               }
            } catch (IllegalArgumentException | IOException var8) {
               this.plugin.messages().send(var3, "tags-create-failed");
            }

            return true;
         } else {
            this.plugin.messages().send(var3, "tags-draft-expired");
            return true;
         }
      }
   }

   private String makeId(String var1) {
      String var2 = MiniMessageSanitizer.plainText(var1).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
      if (var2.isEmpty()) {
         var2 = "tag";
      }

      if (var2.length() > 32) {
         var2 = var2.substring(0, 32);
      }

      String var3;
      do {
         var3 = var2 + "_" + UUID.randomUUID().toString().substring(0, 8);
      } while (this.plugin.getTagPresets().get(var3) != null);

      return var3;
   }

   private void types(Player var1, PresetCreatorFlow.Draft var2) {
      if (!PaperDialogUtil.showCreatorPage(
         this.plugin,
         var1,
         this.msg("tags-type-title"),
         List.of(this.msg("tags-type-help")),
         List.of(this.button(this.msg("tags-type-prefix"), "", var2, "type prefix"), this.button(this.msg("tags-type-suffix"), "", var2, "type suffix")),
         this.button(this.msg("tags-cancel"), "", var2, "cancel"),
         2
      )) {
         this.unavailable(var1);
      }
   }

   private void name(Player var1, PresetCreatorFlow.Draft var2) {
      if (!PaperDialogUtil.showTextQuestion(
         this.plugin,
         var1,
         this.msg("tags-name-title"),
         this.msg("tags-name-help"),
         "tag",
         this.msg("tags-text-label"),
         var2.text,
         256,
         this.command(var2, "text $(tag)"),
         this.button(this.msg("tags-back"), "", var2, "types")
      )) {
         this.unavailable(var1);
      }
   }

   private void access(Player var1, PresetCreatorFlow.Draft var2) {
      if (!PaperDialogUtil.showCreatorPage(
         this.plugin,
         var1,
         this.msg("tags-access-title"),
         List.of(this.msg("tags-access-help")),
         List.of(
            this.button(this.msg("tags-access-everyone"), "", var2, "public"),
            this.button(this.msg("tags-access-restricted"), "misttags.tag." + var2.id, var2, "restricted"),
            this.button(this.msg("tags-access-custom"), "", var2, "customaccess")
         ),
         this.button(this.msg("tags-back"), "", var2, "mode"),
         1
      )) {
         this.unavailable(var1);
      }
   }

   private void animationChoice(Player var1, PresetCreatorFlow.Draft var2) {
      if (!PaperDialogUtil.showCreatorPage(
         this.plugin,
         var1,
         this.msg("animation-choice-title"),
         List.of(this.msg("animation-choice-help")),
         List.of(
            this.button(this.msg("tags-animation-none"), var2.text, var2, "choose none"),
            this.button(this.msg("animation-choice-browse", Map.of("count", this.plugin.getTemplateAnimationIds().size() + "")), "", var2, "page 0")
         ),
         this.button(this.msg("tags-back"), "", var2, "edit"),
         2
      )) {
         this.unavailable(var1);
      }
   }

   private void animations(Player var1, PresetCreatorFlow.Draft var2, int var3) {
      List var4 = this.plugin.getTemplateAnimationIds();
      if (var4.isEmpty()) {
         this.plugin.messages().send(var1, "animation-browser-empty");
         this.animationChoice(var1, var2);
      } else {
         int var5 = Math.max(0, (var4.size() - 1) / 6);
         int var6 = Math.max(0, Math.min(var3, var5));
         List var7 = var4.subList(var6 * 6, Math.min(var4.size(), (var6 + 1) * 6));
         this.plugin
            .animatedDialogs()
            .start(
               var1,
               () -> var1.hasPermission("misttags.tags.create") && this.drafts.get(var1.getUniqueId()) == var2 && var2.expires >= System.currentTimeMillis(),
               () -> this.animationFrame(var1, var2, var7, var6, var5)
            );
      }
   }

   private boolean animationFrame(Player var1, PresetCreatorFlow.Draft var2, List<String> var3, int var4, int var5) {
      ArrayList var6 = new ArrayList();

      for (String var8 : var3) {
         String var9 = this.plugin.renderStoredRaw(new AnimationSpec(var8, MiniMessageSanitizer.plainText(var2.text)).store());
         var6.add(this.button(this.msg("animation-sample-label", Map.of("animation", var8, "sample", var9)), var8 + "\n" + var9, var2, "choose " + var8));
      }

      if (var4 > 0) {
         var6.add(this.button(this.msg("tags-previous"), "", var2, "page " + (var4 - 1)));
      }

      if (var4 < var5) {
         var6.add(this.button(this.msg("tags-next"), "", var2, "page " + (var4 + 1)));
      }

      boolean var10 = PaperDialogUtil.showCreatorPage(
         this.plugin,
         var1,
         this.msg("animated-picker-title", Map.of("page", var4 + 1 + "", "pages", var5 + 1 + "")),
         List.of(this.msg("animation-browser-help")),
         var6,
         this.button(this.msg("tags-back"), "", var2, "mode"),
         1
      );
      if (!var10) {
         this.unavailable(var1);
      }

      return var10;
   }

   private void review(Player var1, PresetCreatorFlow.Draft var2) {
      String var3 = var2.permission.equals("public")
         ? this.msg("tags-access-public")
         : (var2.permission.equals("-") ? "misttags.tag." + var2.id : var2.permission);
      List var4 = List.of(
         this.plugin.renderStoredRaw(var2.stored()),
         this.msg("tags-review-details", Map.of("id", var2.id, "type", var2.type, "permission", var3, "animation", var2.animation))
      );
      List var5 = List.of(
         this.button(this.msg("tags-save"), "", var2, "save"),
         this.button(this.msg("tags-live-preview"), this.msg("tags-live-preview-help"), var2, "preview"),
         this.button(this.msg("tags-change-animation"), "", var2, "mode"),
         this.button(this.msg("tags-change-access"), "", var2, "access"),
         this.button(this.msg("tags-back-details"), "", var2, "edit")
      );
      if (!PaperDialogUtil.showCreatorPage(
         this.plugin, var1, this.msg("tags-review-title"), var4, var5, this.button(this.msg("tags-cancel"), "", var2, "cancel"), 1
      )) {
         this.unavailable(var1);
      }
   }

   private PaperDialogUtil.CreatorButton button(String var1, String var2, PresetCreatorFlow.Draft var3, String var4) {
      return new PaperDialogUtil.CreatorButton(var1, var2, this.command(var3, var4));
   }

   private String command(PresetCreatorFlow.Draft var1, String var2) {
      return "mt presetflow " + var1.token + " " + var2;
   }

   static boolean validDetails(String var0, String var1, String var2, String var3) {
      return TagPresetManager.validType(var0)
         && var1.matches("[a-z0-9_-]{1,48}")
         && var2.matches("[a-zA-Z0-9_.-]{1,128}")
         && !var3.isBlank()
         && var3.length() <= 256
         && var3.chars().noneMatch(Character::isISOControl);
   }

   private String msg(String var1) {
      return this.msg(var1, Map.of());
   }

   private String msg(String var1, Map<String, String> var2) {
      return this.plugin.messages().raw(var1, var2);
   }

   private void unavailable(Player var1) {
      this.plugin.messages().send(var1, "tags-create-fallback");
   }

   private static final class Draft {
      final String token = UUID.randomUUID().toString();
      final long expires = System.currentTimeMillis() + 600000L;
      String type;
      String id;
      String permission;
      String text;
      String animation = "none";

      Draft(String var1, String var2, String var3, String var4) {
         this.type = var1;
         this.id = var2;
         this.permission = var3;
         this.text = var4;
      }

      String stored() {
         return this.animation.equals("none") ? this.text : new AnimationSpec(this.animation, MiniMessageSanitizer.plainText(this.text)).store();
      }
   }
}
