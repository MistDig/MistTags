package com.mistdig.misttags.format;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.ChatColor;

public final class TagColorUtil {
   private static final Pattern MINI_COLOR = Pattern.compile("<(/?)(#[0-9a-fA-F]{6}|[a-zA-Z_]+)(:[^>]*)?>");
   private static final Pattern LEGACY_COLOR = Pattern.compile("(?i)[&\\u00A7]([0-9a-f])");
   private static final Map<Character, ChatColor> LEGACY = Map.ofEntries(
      Map.entry('0', ChatColor.BLACK),
      Map.entry('1', ChatColor.DARK_BLUE),
      Map.entry('2', ChatColor.DARK_GREEN),
      Map.entry('3', ChatColor.DARK_AQUA),
      Map.entry('4', ChatColor.DARK_RED),
      Map.entry('5', ChatColor.DARK_PURPLE),
      Map.entry('6', ChatColor.GOLD),
      Map.entry('7', ChatColor.GRAY),
      Map.entry('8', ChatColor.DARK_GRAY),
      Map.entry('9', ChatColor.BLUE),
      Map.entry('a', ChatColor.GREEN),
      Map.entry('b', ChatColor.AQUA),
      Map.entry('c', ChatColor.RED),
      Map.entry('d', ChatColor.LIGHT_PURPLE),
      Map.entry('e', ChatColor.YELLOW),
      Map.entry('f', ChatColor.WHITE)
   );
   private static final Map<String, ChatColor> NAMED = Map.ofEntries(
      Map.entry("black", ChatColor.BLACK),
      Map.entry("dark_blue", ChatColor.DARK_BLUE),
      Map.entry("dark_green", ChatColor.DARK_GREEN),
      Map.entry("dark_aqua", ChatColor.DARK_AQUA),
      Map.entry("dark_red", ChatColor.DARK_RED),
      Map.entry("dark_purple", ChatColor.DARK_PURPLE),
      Map.entry("gold", ChatColor.GOLD),
      Map.entry("gray", ChatColor.GRAY),
      Map.entry("grey", ChatColor.GRAY),
      Map.entry("dark_gray", ChatColor.DARK_GRAY),
      Map.entry("dark_grey", ChatColor.DARK_GRAY),
      Map.entry("blue", ChatColor.BLUE),
      Map.entry("green", ChatColor.GREEN),
      Map.entry("aqua", ChatColor.AQUA),
      Map.entry("red", ChatColor.RED),
      Map.entry("light_purple", ChatColor.LIGHT_PURPLE),
      Map.entry("yellow", ChatColor.YELLOW),
      Map.entry("white", ChatColor.WHITE)
   );

   private TagColorUtil() {
   }

   public static ChatColor deriveLastColor(String var0) {
      if (var0 == null) {
         return null;
      } else {
         ChatColor var1 = null;
         Matcher var2 = LEGACY_COLOR.matcher(var0);

         while (var2.find()) {
            var1 = LEGACY.get(Character.toLowerCase(var2.group(1).charAt(0)));
         }

         Matcher var3 = MINI_COLOR.matcher(var0);

         while (var3.find()) {
            if (var3.group(1).isEmpty()) {
               String var4 = var3.group(2).toLowerCase(Locale.ROOT);
               if (!var4.startsWith("#") && NAMED.containsKey(var4)) {
                  var1 = NAMED.get(var4);
               }
            }
         }

         return var1;
      }
   }

   public static String colorTagForMiniMessage(String var0) {
      ChatColor var1 = deriveLastColor(var0);
      return var1 == null ? "" : var1.toString();
   }
}
