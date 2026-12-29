package com.mistdig.misttags;

import com.mistdig.misttags.format.MiniMessageSanitizer;
import com.mistdig.misttags.format.NativeAdventure;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.entity.Player;

public final class ActionBarUtil {
    private ActionBarUtil() {}

    @SuppressWarnings("deprecation")
    public static void send(Player player, String value) {
        try {
            Object component = MiniMessageSanitizer.toComponent(value);
            NativeAdventure.type("audience.Audience")
                    .getMethod("sendActionBar", NativeAdventure.type("text.Component"))
                    .invoke(player, component);
            return;
        } catch (LinkageError | RuntimeException | ReflectiveOperationException ignored) {
            // The native Adventure API is optional on older Bukkit implementations.
        }

        String legacy = MiniMessageSanitizer.toLegacy(value);
        try {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(legacy));
        } catch (LinkageError | UnsupportedOperationException ignored) {
            player.sendMessage(legacy);
        }
    }
}
