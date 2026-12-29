package com.mistdig.misttags;

import com.mistdig.misttags.format.MiniMessageSanitizer;
import com.mistdig.misttags.format.NativeAdventure;

import java.lang.reflect.Method;
import org.bukkit.scoreboard.Team;

public final class TeamTagRenderer {
   private TeamTagRenderer() {
   }

   public static void apply(Team var0, String var1, String var2) {
      if (!tryComponents(var0, var1, var2)) {
         setLegacy(var0, var1, true);
         setLegacy(var0, var2, false);
      }
   }

   private static boolean tryComponents(Team var0, String var1, String var2) {
      try {
         Class var3 = NativeAdventure.type("text.Component");
         Method var4 = var0.getClass().getMethod("prefix", var3);
         Method var5 = var0.getClass().getMethod("suffix", var3);
         Object var6 = MiniMessageSanitizer.toComponent(var1);
         Object var7 = MiniMessageSanitizer.toComponent(var2);
         var4.invoke(var0, var6);
         var5.invoke(var0, var7);
         return true;
      } catch (LinkageError | RuntimeException | ReflectiveOperationException var8) {
         return false;
      }
   }

   private static void setLegacy(Team var0, String var1, boolean var2) {
      String var3 = MiniMessageSanitizer.toLegacy(var1);

      try {
         if (var2) {
            var0.setPrefix(var3);
         } else {
            var0.setSuffix(var3);
         }
      } catch (IllegalArgumentException var7) {
         if (var3.length() <= 64) {
            throw var7;
         }

         String var5 = MiniMessageSanitizer.plainText(var1);
         int var6 = var5.offsetByCodePoints(0, Math.min(64, var5.codePointCount(0, var5.length())));
         if (var2) {
            var0.setPrefix(var5.substring(0, var6));
         } else {
            var0.setSuffix(var5.substring(0, var6));
         }
      }
   }
}
