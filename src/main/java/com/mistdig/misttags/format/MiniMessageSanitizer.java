package com.mistdig.misttags.format;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.Context;
import net.kyori.adventure.text.minimessage.tag.resolver.ArgumentQueue;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MiniMessageSanitizer {
    private static final Pattern LEGACY = Pattern.compile("(?i)[&\u00A7][0-9a-fk-or]");
    private static final String LEGACY_CODES = "0123456789abcdefklmnor";
    private static final String[] LEGACY_TAGS = {
            "black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple",
            "gold", "gray", "dark_gray", "blue", "green", "aqua", "red", "light_purple",
            "yellow", "white", "obfuscated", "bold", "strikethrough", "underlined", "italic", "reset"
    };
    private static final TagResolver COSMETIC = TagResolver.resolver(StandardTags.color(),
            StandardTags.decorations(), StandardTags.gradient(), StandardTags.rainbow(), StandardTags.reset());
    private static final MiniMessage COSMETIC_PARSER = MiniMessage.builder().tags(COSMETIC).build();
    private static final TagResolver OTHER_TAGS = new TagResolver() {
        @Override
        public boolean has(String name) {
            return !COSMETIC.has(name);
        }

        @Override
        public Tag resolve(String name, ArgumentQueue arguments, Context context) {
            return has(name) ? Tag.inserting(Component.empty()) : null;
        }
    };
    private static final MiniMessage STRIPPER = MiniMessage.builder().tags(OTHER_TAGS).build();
    private static final LegacyComponentSerializer LEGACY_SERIALIZER = LegacyComponentSerializer.builder()
            .hexColors().useUnusualXRepeatedCharacterHexFormat().build();

    private MiniMessageSanitizer() {}

    public static String toSafeString(String raw) {
        if (raw == null) return "";
        if (raw.indexOf('<') < 0) return raw;
        String next = STRIPPER.stripTags(raw);
        // Stripping adjacent tokens can expose a new token across the removed text.
        while (!next.equals(raw)) {
            raw = next;
            next = STRIPPER.stripTags(raw);
        }
        return next;
    }

    public static String toLegacy(String raw) {
        return LEGACY_SERIALIZER.serialize(parse(raw));
    }

    public static String plainText(String raw) {
        return PlainTextComponentSerializer.plainText().serialize(parse(raw));
    }

    private static Component parse(String raw) {
        return COSMETIC_PARSER.deserialize(convertLegacy(toSafeString(raw)));
    }

    public static Object toComponent(String raw) throws ReflectiveOperationException {
        // Paper APIs accept Paper's own Adventure types.
        String safe = convertLegacy(toSafeString(raw));
        Class<?> mini = NativeAdventure.type("text.minimessage.MiniMessage");
        Class<?> resolverType = NativeAdventure.type("text.minimessage.tag.resolver.TagResolver");
        Class<?> standard = NativeAdventure.type("text.minimessage.tag.standard.StandardTags");
        Object resolvers = java.lang.reflect.Array.newInstance(resolverType, 5);
        String[] methods = {"color", "decorations", "gradient", "rainbow", "reset"};
        for (int i = 0; i < methods.length; i++) {
            java.lang.reflect.Array.set(resolvers, i, standard.getMethod(methods[i]).invoke(null));
        }
        Object resolver = resolverType.getMethod("resolver", resolvers.getClass()).invoke(null, resolvers);
        Object builder = mini.getMethod("builder").invoke(null);
        Class<?> builderType = NativeAdventure.type("text.minimessage.MiniMessage$Builder");
        builderType.getMethod("tags", resolverType).invoke(builder, resolver);
        Object parser = builderType.getMethod("build").invoke(builder);
        Object empty = resolverType.getMethod("empty").invoke(null);
        return mini.getMethod("deserialize", String.class, resolverType).invoke(parser, safe, empty);
    }

    private static String convertLegacy(String safe) {
        Matcher codes = LEGACY.matcher(safe);
        StringBuilder converted = new StringBuilder();
        while (codes.find()) {
            char code = codes.group().toLowerCase(Locale.ROOT).charAt(1);
            int index = LEGACY_CODES.indexOf(code);
            String reset = index < 16 ? "<reset>" : "";
            codes.appendReplacement(converted, reset + "<" + LEGACY_TAGS[index] + ">");
        }
        return codes.appendTail(converted).toString();
    }
}
