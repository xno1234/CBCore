package de.cbnetwork.cbcore.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.md_5.bungee.api.ChatColor;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility class for color and text formatting operations.
 * <p>
 * Provides methods to translate Minecraft color codes (&amp; and hex &#RRGGBB)
 * into both Adventure {@link Component} instances and legacy §-encoded strings.
 * Also supports MiniMessage format parsing (with fallback to legacy on errors).
 */
public final class ColorUtils {

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final LegacyComponentSerializer AMPERSAND_SERIALIZER =
            LegacyComponentSerializer.builder()
                    .character('&')
                    .hexColors()
                    .build();

    private ColorUtils() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Translates a string with &amp; color codes into a Component using the legacy parser.
     *
     * @param message the input string
     * @return the corresponding Component
     */
    public static Component toComponent(String message) {
        if (message == null || message.isEmpty()) {
            return Component.empty();
        }
        return AMPERSAND_SERIALIZER.deserialize(message);
    }

    /**
     * Translates a list of strings (with color codes) into a single Component
     * with newline separators.
     *
     * @param messages the list of color-coded strings
     * @return a Component with each line joined by newlines
     */
    public static Component toComponent(List<String> messages) {
        if (messages == null || messages.isEmpty()) {
            return Component.empty();
        }
        TextComponent.Builder builder = Component.text();
        for (int i = 0; i < messages.size(); i++) {
            builder.append(toComponent(messages.get(i)));
            if (i < messages.size() - 1) {
                builder.append(Component.newline());
            }
        }
        return builder.build();
    }

    /**
     * Parses a string that may contain MiniMessage tags ({@code <tag>})
     * mixed with legacy color codes ({@code &amp;}, {@code &#RRGGBB}).
     * <p>
     * Legacy codes are converted to MiniMessage format before parsing.
     * If MiniMessage parsing fails, falls back to legacy parsing.
     *
     * @param message the input string with mixed formats
     * @return the corresponding Component
     */
    public static Component toComponentMiniMessage(String message) {
        if (message == null || message.isEmpty()) {
            return Component.empty();
        }
        try {
            String converted = convertLegacyToMiniMessage(message);
            return MiniMessage.miniMessage().deserialize(converted);
        } catch (Exception e) {
            return toComponent(message);
        }
    }

    /**
     * Parses a list of strings (MiniMessage + legacy mixed) into a single
     * Component with newline separators.
     *
     * @param messages the list of formatted strings
     * @return a Component with each line joined by newlines
     */
    public static Component toComponentMiniMessage(List<String> messages) {
        if (messages == null || messages.isEmpty()) {
            return Component.empty();
        }
        TextComponent.Builder builder = Component.text();
        for (int i = 0; i < messages.size(); i++) {
            builder.append(toComponentMiniMessage(messages.get(i)));
            if (i < messages.size() - 1) {
                builder.append(Component.newline());
            }
        }
        return builder.build();
    }

    /**
     * Converts color codes to the legacy §-based format.
     *
     * @param message the input string
     * @return the legacy §-encoded string
     */
    public static String legacy(String message) {
        if (message == null) {
            return "";
        }
        return translateHexCodes(message);
    }

    /**
     * Strips all color codes from the input string.
     *
     * @param message the input string
     * @return the string without formatting codes
     */
    public static String stripColors(String message) {
        if (message == null) {
            return "";
        }
        return ChatColor.stripColor(translateHexCodes(message));
    }

    private static String translateHexCodes(String message) {
        Matcher matcher = HEX_PATTERN.matcher(message);
        StringBuilder buffer = new StringBuilder();
        while (matcher.find()) {
            StringBuilder replacement = new StringBuilder("§x");
            for (char c : matcher.group(1).toCharArray()) {
                replacement.append('§').append(c);
            }
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement.toString()));
        }
        matcher.appendTail(buffer);
        return ChatColor.translateAlternateColorCodes('&', buffer.toString());
    }

    /**
     * Converts legacy color codes to MiniMessage tag format,
     * leaving existing MiniMessage tags untouched.
     */
    private static String convertLegacyToMiniMessage(String input) {
        String processed = HEX_PATTERN.matcher(input)
                .replaceAll(mr -> "<#" + mr.group(1) + ">");

        StringBuilder sb = new StringBuilder();
        boolean inTag = false;

        for (int i = 0; i < processed.length(); i++) {
            char c = processed.charAt(i);

            if (c == '<') {
                inTag = true;
                sb.append(c);
                continue;
            }
            if (c == '>') {
                inTag = false;
                sb.append(c);
                continue;
            }

            if (!inTag && c == '&' && i + 1 < processed.length()) {
                String mm = legacyCodeToMiniMessage(processed.charAt(i + 1));
                if (mm != null) {
                    sb.append(mm);
                    i++;
                    continue;
                }
            }
            sb.append(c);
        }

        return sb.toString();
    }

    private static String legacyCodeToMiniMessage(char code) {
        return switch (code) {
            case '0' -> "<black>";
            case '1' -> "<dark_blue>";
            case '2' -> "<dark_green>";
            case '3' -> "<dark_aqua>";
            case '4' -> "<dark_red>";
            case '5' -> "<dark_purple>";
            case '6' -> "<gold>";
            case '7' -> "<gray>";
            case '8' -> "<dark_gray>";
            case '9' -> "<blue>";
            case 'a' -> "<green>";
            case 'b' -> "<aqua>";
            case 'c' -> "<red>";
            case 'd' -> "<light_purple>";
            case 'e' -> "<yellow>";
            case 'f' -> "<white>";
            case 'k' -> "<obf>";
            case 'l' -> "<b>";
            case 'm' -> "<st>";
            case 'n' -> "<u>";
            case 'o' -> "<i>";
            case 'r' -> "<reset>";
            default -> null;
        };
    }
}
