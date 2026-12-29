package com.mistdig.misttags;

import java.time.Duration;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DurationParser {
    private static final Pattern SEGMENT = Pattern.compile("(\\d+)([smhdw])");

    private DurationParser() {}

    public static Duration parse(String input) {
        if (input == null || input.isEmpty()) return null;
        Matcher matcher = SEGMENT.matcher(input.toLowerCase(Locale.ROOT));
        int end = 0;
        long seconds = 0;
        try {
            while (matcher.find()) {
                if (matcher.start() != end) return null;
                long factor = switch (matcher.group(2)) {
                    case "m" -> 60;
                    case "h" -> 3600;
                    case "d" -> 86400;
                    case "w" -> 604800;
                    default -> 1;
                };
                seconds = Math.addExact(seconds, Math.multiplyExact(Long.parseLong(matcher.group(1)), factor));
                end = matcher.end();
            }
            if (end != input.length() || seconds == 0) return null;
            Duration duration = Duration.ofSeconds(seconds);
            Math.addExact(System.currentTimeMillis(), duration.toMillis());
            return duration;
        } catch (NumberFormatException | ArithmeticException ignored) {
            return null;
        }
    }

    public static String describe(Duration duration) {
        long seconds = duration.getSeconds();
        StringBuilder description = new StringBuilder();
        if (seconds >= 86400) description.append(seconds / 86400).append("d ");
        if (seconds % 86400 >= 3600) description.append(seconds % 86400 / 3600).append("h ");
        if (seconds % 3600 >= 60) description.append(seconds % 3600 / 60).append("m ");
        if (seconds % 60 > 0 || description.isEmpty()) description.append(seconds % 60).append("s");
        return description.toString().trim();
    }
}
