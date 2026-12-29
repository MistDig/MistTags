package com.mistdig.misttags;

import com.mistdig.misttags.format.NativeAdventure;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import org.bukkit.entity.Player;

public final class ClickableMessageUtil {
   private ClickableMessageUtil() {
   }

   public static void sendRunCommand(Player var0, String var1, String var2, String var3) {
      if (!send(var0, var1, "RUN_COMMAND", var2, var3)) {
         var0.sendMessage(var1);
      }
   }

   public static void sendSuggestCommand(Player var0, String var1, String var2) {
      if (!send(var0, var1, "SUGGEST_COMMAND", var2, null)) {
         var0.sendMessage(var1 + " " + var2);
      }
   }

   private static boolean send(Player var0, String var1, String var2, String var3, String var4) {
      if (sendAdventure(var0, var1, var2, var3, var4)) {
         return true;
      } else {
         try {
            Class var5 = Class.forName("net.md_5.bungee.api.chat.TextComponent");
            Class var6 = Class.forName("net.md_5.bungee.api.chat.BaseComponent");
            Class var7 = Class.forName("net.md_5.bungee.api.chat.ClickEvent");
            Class var8 = Class.forName("net.md_5.bungee.api.chat.ClickEvent$Action");
            Object var9 = var5.getConstructor(String.class).newInstance(var1);
            Enum var10 = Enum.valueOf(var8.asSubclass(Enum.class), var2);
            Object var11 = var7.getConstructor(var8, String.class).newInstance(var10, var3);
            var5.getMethod("setClickEvent", var7).invoke(var9, var11);
            if (var4 != null && !var4.isBlank()) {
               applyHover(var5, var6, var9, var4);
            }

            Object var12 = var0.getClass().getMethod("spigot").invoke(var0);
            Object var13 = Array.newInstance(var6, 1);
            Array.set(var13, 0, var9);
            Method var14 = var12.getClass().getMethod("sendMessage", var13.getClass());
            var14.invoke(var12, var13);
            return true;
         } catch (RuntimeException | ReflectiveOperationException var15) {
            return false;
         }
      }
   }

   private static boolean sendAdventure(Player var0, String var1, String var2, String var3, String var4) {
      try {
         Class var5 = NativeAdventure.type("text.Component");
         Class var6 = NativeAdventure.type("text.event.ClickEvent");
         Class var7 = NativeAdventure.type("text.event.HoverEvent");
         Object var8 = legacyComponent(var1);
         String var9 = var2.equals("SUGGEST_COMMAND") ? "suggestCommand" : "runCommand";
         Object var10 = var6.getMethod(var9, String.class).invoke(null, var3);
         var8 = var5.getMethod("clickEvent", var6).invoke(var8, var10);
         if (var4 != null && !var4.isBlank()) {
            try {
               Object var11 = legacyComponent(var4);
               Object var12 = var7.getMethod("showText", var5).invoke(null, var11);
               var8 = var5.getMethod("hoverEvent", NativeAdventure.type("text.event.HoverEventSource")).invoke(var8, var12);
            } catch (ReflectiveOperationException var13) {
            }
         }

         Class var16 = NativeAdventure.type("audience.Audience");
         var16.getMethod("sendMessage", var5).invoke(var0, var8);
         return true;
      } catch (RuntimeException | ReflectiveOperationException var14) {
         return false;
      }
   }

   private static Object legacyComponent(String var0) throws ReflectiveOperationException {
      Class var1 = NativeAdventure.type("text.Component");

      try {
         Class var2 = NativeAdventure.type("text.serializer.legacy.LegacyComponentSerializer");
         Object var3 = var2.getMethod("legacySection").invoke(null);
         return var3.getClass().getMethod("deserialize", String.class).invoke(var3, var0);
      } catch (RuntimeException | ReflectiveOperationException var4) {
         return var1.getMethod("text", String.class).invoke(null, var0);
      }
   }

   private static void applyHover(Class<?> var0, Class<?> var1, Object var2, String var3) throws ReflectiveOperationException {
      Class var4 = Class.forName("net.md_5.bungee.api.chat.HoverEvent");
      Class var5 = Class.forName("net.md_5.bungee.api.chat.HoverEvent$Action");
      Enum var6 = Enum.valueOf(var5.asSubclass(Enum.class), "SHOW_TEXT");

      try {
         Class var7 = Class.forName("net.md_5.bungee.api.chat.hover.content.Text");
         Object var12 = var7.getConstructor(String.class).newInstance(var3);
         Constructor var13 = var4.getConstructor(var5, Class.forName("net.md_5.bungee.api.chat.hover.content.Content"));
         Object var14 = var13.newInstance(var6, var12);
         var0.getMethod("setHoverEvent", var4).invoke(var2, var14);
      } catch (NoSuchMethodException | ClassNotFoundException var11) {
         Object var8 = var0.getConstructor(String.class).newInstance(var3);
         Object var9 = Array.newInstance(var1, 1);
         Array.set(var9, 0, var8);
         Object var10 = var4.getConstructor(var5, var9.getClass()).newInstance(var6, var9);
         var0.getMethod("setHoverEvent", var4).invoke(var2, var10);
      }
   }
}
