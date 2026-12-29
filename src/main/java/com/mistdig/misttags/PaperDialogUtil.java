package com.mistdig.misttags;

import com.mistdig.misttags.tags.PlayerTagData;
import com.mistdig.misttags.tags.AnimationSpec;
import com.mistdig.misttags.format.MiniMessageSanitizer;
import com.mistdig.misttags.format.NativeAdventure;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

public final class PaperDialogUtil {
   private PaperDialogUtil() {
   }

   public static boolean showTagsDialog(MistTagsRuntime var0, Player var1, String var2, int var3, List<TagPresetManager.Preset> var4, boolean var5) {
      return showDialog(
         var0,
         var1,
         () -> {
            String var6 = var0.messages().raw("tags-title", Map.of("type", var2, "page", var3 + 1 + ""));
            PlayerTagData var7 = var0.getData(var1.getUniqueId());
            ArrayList var8 = new ArrayList();

            for (String var10 : List.of("prefix", "suffix")) {
               TagPresetManager.Preset var11 = var0.getTagPresets().selected(var1, var7, var10.equals("prefix"));
               String var12 = var11 == null ? var0.messages().raw("tags-none-value", Map.of()) : var0.renderStoredRaw(var11.text());
               var8.add(plainBody(mini(var0.messages().raw("tags-selected-" + var10, Map.of("tag", var12))), 300));
            }

            if (var7 != null && (var7.getPrefix() != null && !var7.isPrefixExpired() || var7.getSuffix() != null && !var7.isSuffixExpired())) {
               var8.add(plainBody(legacy(var0.messages().raw("tags-assignment-notice", Map.of())), 300));
            }

            if (var4.isEmpty()) {
               var8.add(plainBody(legacy(var0.messages().raw("tags-empty", Map.of())), 300));
            }

            Object var16 = dialogBaseBuilder(var6, var8, List.of());
            ArrayList var17 = new ArrayList();
            var17.add(creatorButton(new PaperDialogUtil.CreatorButton(var0.messages().raw("tags-prefix-selector", Map.of()), "", "tags prefix"), 150));
            var17.add(creatorButton(new PaperDialogUtil.CreatorButton(var0.messages().raw("tags-suffix-selector", Map.of()), "", "tags suffix"), 150));
            var17.add(runButton(var0.messages().raw("tags-none-button", Map.of()), "", "tags clear " + var2));

            for (TagPresetManager.Preset var20 : var4) {
               Class var13 = NativeAdventure.type("text.event.ClickEvent");
               Object var14 = staticAction(var13.getMethod("runCommand", String.class).invoke(null, "/tags equip " + var20.id()));
               Object var15 = actionButtonClass().getMethod("builder", componentClass()).invoke(null, mini(var0.renderStoredRaw(var20.text())));
               invoke(var15, "width", 300);
               invoke(var15, "tooltip", mini(var20.id() + "\n" + var0.renderStoredRaw(var20.text())));
               invoke(var15, "action", var14);
               var17.add(var15.getClass().getMethod("build").invoke(var15));
            }

            if (var3 > 0) {
               var17.add(runButton(var0.messages().raw("tags-previous", Map.of()), "", "tags " + var2 + " " + (var3 - 1)));
            }

            if (var5) {
               var17.add(runButton(var0.messages().raw("tags-next", Map.of()), "", "tags " + var2 + " " + (var3 + 1)));
            }

            Object var19 = Class.forName("io.papermc.paper.registry.data.dialog.type.DialogType")
               .getMethod("multiAction", List.class, actionButtonClass(), int.class)
               .invoke(null, var17, null, 1);
            return createDialog(var16.getClass().getMethod("build").invoke(var16), var19);
         }
      );
   }

   static boolean showCreatorPage(
      MistTagsRuntime var0, Player var1, String var2, List<String> var3, List<PaperDialogUtil.CreatorButton> var4, PaperDialogUtil.CreatorButton var5, int var6
   ) {
      return showDialog(
         var0,
         var1,
         () -> {
            ArrayList var5x = new ArrayList();

            for (String var7 : var3) {
               var5x.add(plainBody(mini(var7), 300));
            }

            Object var10 = dialogBaseBuilder(var2, var5x, List.of());
            ArrayList var11 = new ArrayList();

            for (PaperDialogUtil.CreatorButton var9 : var4) {
               var11.add(creatorButton(var9, var6 == 1 ? 300 : 150));
            }

            Object var12 = var5 == null ? null : creatorButton(var5, 300);
            Object var13 = Class.forName("io.papermc.paper.registry.data.dialog.type.DialogType")
               .getMethod("multiAction", List.class, actionButtonClass(), int.class)
               .invoke(null, var11, var12, var6);
            return createDialog(var10.getClass().getMethod("build").invoke(var10), var13);
         }
      );
   }

   static boolean showTextQuestion(
      MistTagsRuntime var0, Player var1, String var2, String var3, String var4, String var5, String var6, int var7, String var8, PaperDialogUtil.CreatorButton var9
   ) {
      return showDialog(
         var0,
         var1,
         () -> {
            Object var9x = dialogBaseBuilder(var2, List.of(plainBody(legacy(var3), 300)), List.of(textInput(var4, var5, var6, var7)));
            Object var10 = commandTemplateButton(var0.messages().raw("tags-continue-short", Map.of()), "", var8);
            Object var11 = Class.forName("io.papermc.paper.registry.data.dialog.type.DialogType")
               .getMethod("multiAction", List.class, actionButtonClass(), int.class)
               .invoke(null, List.of(var10), creatorButton(var9, 300), 1);
            return createDialog(var9x.getClass().getMethod("build").invoke(var9x), var11);
         }
      );
   }

   static boolean closeDialog(MistTagsRuntime var0, Player var1) {
      try {
         NativeAdventure.type("audience.Audience").getMethod("closeDialog").invoke(var1);
         return true;
      } catch (LinkageError | RuntimeException | ReflectiveOperationException var3) {
         var0.getLogger().warning("Could not close Paper dialog: " + var3.getClass().getSimpleName() + ": " + var3.getMessage());
         return false;
      }
   }

   private static Object creatorButton(PaperDialogUtil.CreatorButton var0, int var1) throws ReflectiveOperationException {
      Object var2 = NativeAdventure.type("text.event.ClickEvent").getMethod("runCommand", String.class).invoke(null, "/" + var0.command());
      Object var3 = actionButtonClass().getMethod("builder", componentClass()).invoke(null, mini(var0.label()));
      invoke(var3, "tooltip", mini(var0.tooltip()));
      invoke(var3, "width", var1);
      invoke(var3, "action", staticAction(var2));
      return var3.getClass().getMethod("build").invoke(var3);
   }

   public static boolean showManageDialog(MistTagsRuntime var0, Player var1, PlayerTagData var2) {
      return showDialog(var0, var1, () -> createDialog(buildManageBase(var0, var2), buildManageType(var2)));
   }

   public static boolean showEditDialog(MistTagsRuntime var0, Player var1, PlayerTagData var2, String var3) {
      return showDialog(var0, var1, () -> createDialog(buildEditBase(var2, var3), buildEditType(var2, var3)));
   }

   public static boolean showTimeDialog(MistTagsRuntime var0, Player var1, PlayerTagData var2, String var3) {
      return showDialog(var0, var1, () -> createDialog(buildTimeBase(var2, var3), buildTimeType(var2)));
   }

   public static boolean showAnimationDialog(MistTagsRuntime var0, Player var1, PlayerTagData var2, String var3) {
      return showCreatorPage(
         var0,
         var1,
         var0.messages().raw("animation-choice-title", Map.of()),
         List.of(var0.messages().raw("animation-choice-help", Map.of())),
         List.of(
            new PaperDialogUtil.CreatorButton(var0.messages().raw("tags-animation-none", Map.of()), "", "mt set" + var3 + "anim " + var2.getName() + " none"),
            new PaperDialogUtil.CreatorButton(
               var0.messages().raw("animation-choice-browse", Map.of("count", var0.getTemplateAnimationIds().size() + "")),
               "",
               "mt animationpage " + var2.getName() + " " + var3 + " 0"
            )
         ),
         new PaperDialogUtil.CreatorButton(var0.messages().raw("tags-back", Map.of()), "", "mt check " + var2.getName()),
         2
      );
   }

   static boolean showAnimationDialog(MistTagsRuntime var0, Player var1, PlayerTagData var2, String var3, int var4) {
      if (var4 < 0) {
         return showAnimationDialog(var0, var1, var2, var3);
      } else {
         List var5 = var0.getTemplateAnimationIds();
         if (var5.isEmpty()) {
            var0.messages().send(var1, "animation-browser-empty");
            return showAnimationDialog(var0, var1, var2, var3);
         } else {
            int var6 = Math.max(0, Math.min(var4, Math.max(0, (var5.size() - 1) / 6)));
            List<String> var7 = var5.subList(var6 * 6, Math.min(var5.size(), (var6 + 1) * 6));
            return var0.animatedDialogs()
               .start(
                  var1,
                  () -> var1.hasPermission("misttags.check")
                     || var1.hasPermission("misttags.manage")
                     || var1.hasPermission("misttags.admin")
                     || var1.hasPermission("misttags.*"),
                  () -> {
                     String var7x = var3.equals("prefix") ? var2.getPrefix() : var2.getSuffix();
                     String var8 = var0.plainTagText(var7x);
                     String var9 = "mt set" + var3 + "anim " + var2.getName() + " ";
                     ArrayList var10 = new ArrayList();

                     for (String var12 : var7) {
                        String var13 = var0.renderStoredRaw(new AnimationSpec(var12, var8).store());
                        var10.add(
                           new PaperDialogUtil.CreatorButton(
                              var0.messages().raw("animation-sample-label", Map.of("animation", var12, "sample", var13)), var12 + "\n" + var13, var9 + var12
                           )
                        );
                     }

                     String var14 = "mt animationpage " + var2.getName() + " " + var3 + " ";
                     if (var6 > 0) {
                        var10.add(new PaperDialogUtil.CreatorButton(var0.messages().raw("tags-previous", Map.of()), "", var14 + (var6 - 1)));
                     }

                     if ((var6 + 1) * 6 < var5.size()) {
                        var10.add(new PaperDialogUtil.CreatorButton(var0.messages().raw("tags-next", Map.of()), "", var14 + (var6 + 1)));
                     }

                     return showCreatorPage(
                        var0,
                        var1,
                        var0.messages().raw("animated-picker-title", Map.of("page", var6 + 1 + "", "pages", Math.max(1, (var5.size() + 5) / 6) + "")),
                        List.of(var0.messages().raw("animation-browser-help", Map.of())),
                        var10,
                        new PaperDialogUtil.CreatorButton(var0.messages().raw("tags-back", Map.of()), "", var14 + "-1"),
                        1
                     );
                  }
               );
         }
      }
   }

   private static boolean showDialog(MistTagsRuntime var0, Player var1, PaperDialogUtil.DialogSupplier var2) {
      try {
         Object var3 = var2.get();
         Class var4 = NativeAdventure.type("audience.Audience");
         Class var5 = NativeAdventure.type("dialog.DialogLike");
         var4.getMethod("showDialog", var5).invoke(var1, var3);
         return true;
      } catch (LinkageError | RuntimeException | ReflectiveOperationException var6) {
         var0.getLogger().warning("Paper Dialog UI unavailable, falling back to inventory GUI: " + var6.getClass().getSimpleName() + ": " + var6.getMessage());
         return false;
      }
   }

   private static Object createDialog(Object var0, Object var1) throws ReflectiveOperationException {
      Class var2 = Class.forName("io.papermc.paper.dialog.Dialog");
      return var2.getMethod("create", Consumer.class).invoke(null, (Consumer<Object>)var2x -> {
         try {
            Object var3 = var2x.getClass().getMethod("empty").invoke(var2x);
            invoke(var3, "base", var0);
            invoke(var3, "type", var1);
         } catch (ReflectiveOperationException var4) {
            throw new IllegalStateException(var4);
         }
      });
   }

   private static Object buildManageBase(MistTagsRuntime var0, PlayerTagData var1) throws ReflectiveOperationException {
      List var2 = List.of(
         plainBody(mini("Prefix: " + renderedMini(var0, var1.getPrefix())), 300), plainBody(mini("Suffix: " + renderedMini(var0, var1.getSuffix())), 300)
      );
      Object var3 = dialogBaseBuilder("MistTags: " + var1.getName(), var2, List.of());
      return var3.getClass().getMethod("build").invoke(var3);
   }

   private static Object buildManageType(PlayerTagData var0) throws ReflectiveOperationException {
      Class var1 = Class.forName("io.papermc.paper.registry.data.dialog.type.DialogType");
      List var2 = List.of(
         runButton("Delete Prefix", "Remove this prefix", "mt removeprefix " + var0.getName()),
         runButton("Delete Suffix", "Remove this suffix", "mt removesuffix " + var0.getName()),
         runButton("Edit Prefix", "Open prefix editor", "mt editprefix " + var0.getName()),
         runButton("Edit Suffix", "Open suffix editor", "mt editsuffix " + var0.getName()),
         runButton("Prefix Time", "Show prefix time left", "mt checktime " + var0.getName() + " prefix"),
         runButton("Suffix Time", "Show suffix time left", "mt checktime " + var0.getName() + " suffix")
      );
      return var1.getMethod("multiAction", List.class, actionButtonClass(), int.class).invoke(null, var2, null, 2);
   }

   private static Object buildEditBase(PlayerTagData var0, String var1) throws ReflectiveOperationException {
      String var2 = var1.equals("prefix") ? var0.getPrefix() : var0.getSuffix();
      long var3 = var1.equals("prefix") ? var0.getPrefixExpire() : var0.getSuffixExpire();
      Object var5 = textInput("tag", "New " + capitalize(var1), raw(var2), 256);
      Object var6 = textInput("duration", "Duration", defaultDuration(var2, var3), 32);
      List<Object> var7 = List.of(plainBody(text("Use 30m, 1h, 7d, 2w, or perm."), 300));
      Object var8 = dialogBaseBuilder("Edit " + capitalize(var1), var7, List.of(var5, var6));
      return var8.getClass().getMethod("build").invoke(var8);
   }

   private static Object buildEditType(PlayerTagData var0, String var1) throws ReflectiveOperationException {
      Class var2 = Class.forName("io.papermc.paper.registry.data.dialog.type.DialogType");
      Object var3 = commandTemplateButton("Save Timed", "Save using the duration field", "mt set" + var1 + "raw " + var0.getName() + " $(duration) $(tag)");
      Object var4 = commandTemplateButton("Save Permanent", "Save with no expiry", "mt set" + var1 + "raw " + var0.getName() + " perm $(tag)");
      Object var5 = runButton("Cancel", "Back to tag menu", "mt check " + var0.getName());
      return var2.getMethod("multiAction", List.class, actionButtonClass(), int.class).invoke(null, List.of(var3, var4), var5, 2);
   }

   private static Object buildTimeBase(PlayerTagData var0, String var1) throws ReflectiveOperationException {
      String var2 = var1.equals("prefix") ? var0.getPrefix() : var0.getSuffix();
      long var3 = var1.equals("prefix") ? var0.getPrefixExpire() : var0.getSuffixExpire();
      List var5 = List.of(plainBody(text(var0.getName() + "'s " + var1 + " time left:"), 300), plainBody(text(timeLeft(var2, var3)), 300));
      Object var6 = dialogBaseBuilder(capitalize(var1) + " Time", var5, List.of());
      return var6.getClass().getMethod("build").invoke(var6);
   }

   private static Object buildTimeType(PlayerTagData var0) throws ReflectiveOperationException {
      Class var1 = Class.forName("io.papermc.paper.registry.data.dialog.type.DialogType");
      Object var2 = runButton("Back", "Back to tag menu", "mt check " + var0.getName());
      Object var3 = runButton("Close", "Close this dialog", "mt noop");
      return var1.getMethod("confirmation", actionButtonClass(), actionButtonClass()).invoke(null, var2, var3);
   }

   private static Object dialogBaseBuilder(String var0, List<Object> var1, List<Object> var2) throws ReflectiveOperationException {
      Class var3 = Class.forName("io.papermc.paper.registry.data.dialog.DialogBase");
      Object var4 = var3.getMethod("builder", componentClass()).invoke(null, text(var0));
      invoke(var4, "body", var1);
      invoke(var4, "inputs", var2);
      return var4;
   }

   private static Object textInput(String var0, String var1, String var2, int var3) throws ReflectiveOperationException {
      Class var4 = Class.forName("io.papermc.paper.registry.data.dialog.input.DialogInput");
      Object var5 = var4.getMethod("text", String.class, componentClass()).invoke(null, var0, text(var1));
      invoke(var5, "width", 300);
      invoke(var5, "initial", var2);
      invoke(var5, "maxLength", var3);
      return var5.getClass().getMethod("build").invoke(var5);
   }

   private static Object plainBody(Object var0, int var1) throws ReflectiveOperationException {
      Class var2 = Class.forName("io.papermc.paper.registry.data.dialog.body.DialogBody");
      return var2.getMethod("plainMessage", componentClass(), int.class).invoke(null, var0, var1);
   }

   private static Object runButton(String var0, String var1, String var2) throws ReflectiveOperationException {
      Class var3 = NativeAdventure.type("text.event.ClickEvent");
      Object var4 = var3.getMethod("runCommand", String.class).invoke(null, "/" + var2);
      return button(var0, var1, staticAction(var4));
   }

   private static Object commandTemplateButton(String var0, String var1, String var2) throws ReflectiveOperationException {
      Class var3 = Class.forName("io.papermc.paper.registry.data.dialog.action.DialogAction");
      Object var4 = var3.getMethod("commandTemplate", String.class).invoke(null, var2);
      return button(var0, var1, var4);
   }

   private static Object staticAction(Object var0) throws ReflectiveOperationException {
      Class var1 = Class.forName("io.papermc.paper.registry.data.dialog.action.DialogAction");
      Class var2 = NativeAdventure.type("text.event.ClickEvent");
      return var1.getMethod("staticAction", var2).invoke(null, var0);
   }

   private static Object button(String var0, String var1, Object var2) throws ReflectiveOperationException {
      Object var3 = actionButtonClass().getMethod("builder", componentClass()).invoke(null, text(var0));
      invoke(var3, "tooltip", text(var1));
      invoke(var3, "width", 150);
      if (var2 != null) {
         invoke(var3, "action", var2);
      }

      return var3.getClass().getMethod("build").invoke(var3);
   }

   private static Class<?> componentClass() throws ClassNotFoundException {
      return NativeAdventure.type("text.Component");
   }

   private static Class<?> actionButtonClass() throws ClassNotFoundException {
      return Class.forName("io.papermc.paper.registry.data.dialog.ActionButton");
   }

   private static Object text(String var0) throws ReflectiveOperationException {
      return componentClass().getMethod("text", String.class).invoke(null, var0);
   }

   private static Object mini(String var0) throws ReflectiveOperationException {
      try {
         return MiniMessageSanitizer.toComponent(var0);
      } catch (RuntimeException | ReflectiveOperationException var2) {
         return legacy(MiniMessageSanitizer.toLegacy(var0));
      }
   }

   private static Object legacy(String var0) throws ReflectiveOperationException {
      try {
         Class var1 = NativeAdventure.type("text.serializer.legacy.LegacyComponentSerializer");
         Object var2 = var1.getMethod("legacySection").invoke(null);
         return var2.getClass().getMethod("deserialize", String.class).invoke(var2, var0);
      } catch (RuntimeException | ReflectiveOperationException var3) {
         return text(MiniMessageSanitizer.plainText(var0));
      }
   }

   private static void invoke(Object var0, String var1, Object var2) throws ReflectiveOperationException {
      for (Method var6 : var0.getClass().getMethods()) {
         if (var6.getName().equals(var1) && var6.getParameterCount() == 1) {
            Class var7 = var6.getParameterTypes()[0];
            if (var2 == null || var7.isInstance(var2) || var7 == int.class && var2 instanceof Integer || var7 == boolean.class && var2 instanceof Boolean) {
               var6.invoke(var0, var2);
               return;
            }
         }
      }

      throw new NoSuchMethodException(var0.getClass().getName() + "." + var1);
   }

   private static String renderedMini(MistTagsRuntime var0, String var1) {
      return var1 == null ? "<gray>(none)</gray>" : var0.renderStoredRaw(var1);
   }

   private static String raw(String var0) {
      return var0 == null ? "" : var0;
   }

   private static String timeLeft(String var0, long var1) {
      if (var0 == null) {
         return "no active tag";
      } else if (var1 <= 0L) {
         return "permanent";
      } else {
         long var3 = var1 - System.currentTimeMillis();
         return var3 <= 0L ? "expired" : DurationParser.describe(Duration.ofMillis(var3));
      }
   }

   private static String defaultDuration(String var0, long var1) {
      if (var0 != null && var1 <= 0L) {
         return "perm";
      } else {
         if (var0 != null && var1 > 0L) {
            long var3 = var1 - System.currentTimeMillis();
            if (var3 > 0L) {
               return Math.max(1L, var3 / 1000L) + "s";
            }
         }

         return "30m";
      }
   }

   private static String capitalize(String var0) {
      return var0 != null && !var0.isEmpty() ? var0.substring(0, 1).toUpperCase() + var0.substring(1) : "";
   }

   record CreatorButton(String label, String tooltip, String command) {
   }

   private interface DialogSupplier {
      Object get() throws ReflectiveOperationException;
   }
}
