package com.mistdig.misttags.format;

import org.bukkit.Bukkit;

public final class NativeAdventure {
    private NativeAdventure() {}

    public static Class<?> type(String name) throws ClassNotFoundException {
        String namespace = String.join(".", "net", "kyori", "adventure", name);
        return Class.forName(namespace, true, Bukkit.class.getClassLoader());
    }
}
