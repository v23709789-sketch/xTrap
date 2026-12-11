package me.xtrap.util;

import net.md_5.bungee.api.ChatColor;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ColorUtil {

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final Pattern HEX_PATTERN_2 = Pattern.compile("#([A-Fa-f0-9]{6})");
    private static final Pattern LEGACY_PATTERN = Pattern.compile("&([0-9a-fk-or])", Pattern.CASE_INSENSITIVE);

    public static String colorize(String message) {
        if (message == null) return "";

        message = applyHexColors(message);
        message = applyLegacyColors(message);

        return message;
    }

    private static String applyHexColors(String message) {
        Matcher hexMatcher = HEX_PATTERN.matcher(message);
        StringBuilder buffer = new StringBuilder();

        while (hexMatcher.find()) {
            String hex = hexMatcher.group(1);
            try {
                ChatColor color = ChatColor.of("#" + hex);
                hexMatcher.appendReplacement(buffer, color.toString());
            } catch (Exception e) {
                hexMatcher.appendReplacement(buffer, "");
            }
        }
        hexMatcher.appendTail(buffer);

        String result = buffer.toString();

        hexMatcher = HEX_PATTERN_2.matcher(result);
        buffer = new StringBuilder();

        while (hexMatcher.find()) {
            String hex = hexMatcher.group(1);
            try {
                ChatColor color = ChatColor.of("#" + hex);
                hexMatcher.appendReplacement(buffer, color.toString());
            } catch (Exception e) {
                hexMatcher.appendReplacement(buffer, "");
            }
        }
        hexMatcher.appendTail(buffer);

        return buffer.toString();
    }

    private static String applyLegacyColors(String message) {
        Matcher legacyMatcher = LEGACY_PATTERN.matcher(message);
        StringBuilder buffer = new StringBuilder();

        while (legacyMatcher.find()) {
            char colorChar = legacyMatcher.group(1).toLowerCase().charAt(0);
            ChatColor color = ChatColor.getByChar(colorChar);
            if (color != null) {
                legacyMatcher.appendReplacement(buffer, color.toString());
            } else {
                legacyMatcher.appendReplacement(buffer, legacyMatcher.group());
            }
        }
        legacyMatcher.appendTail(buffer);

        return buffer.toString();
    }

    public static String[] colorize(String... messages) {
        String[] colored = new String[messages.length];
        for (int i = 0; i < messages.length; i++) {
            colored[i] = colorize(messages[i]);
        }
        return colored;
    }
}