package de.cbnetwork.cbcore.utils;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;

/**
 * Utility class for sending formatted messages to players and the console.
 * <p>
 * Provides convenience methods that combine a configurable prefix with
 * color-translated messages. The default prefix can be overridden via
 * {@link #setPrefix(String)}.
 */
public final class MessageUtils {

    private static Component PREFIX = ColorUtils.toComponent("&8[&6CBCore&8] &r");

    private MessageUtils() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Overrides the global message prefix. Pass an empty string to reset
     * to the default.
     *
     * @param legacyPrefix the new prefix with &amp; color codes
     */
    public static void setPrefix(String legacyPrefix) {
        PREFIX = legacyPrefix.isEmpty()
                ? ColorUtils.toComponent("&8[&6CBCore&8] &r")
                : ColorUtils.toComponent(legacyPrefix);
    }

    /**
     * Sends a prefixed and color-translated message to an {@link Audience}.
     *
     * @param audience the recipient (player, console, etc.)
     * @param message  the message with &amp; color codes
     */
    public static void send(Audience audience, String message) {
        if (audience == null || message == null) {
            return;
        }
        audience.sendMessage(PREFIX.append(ColorUtils.toComponent(message)));
    }

    /**
     * Sends a prefixed and color-translated message to a {@link CommandSender}.
     *
     * @param sender  the command sender
     * @param message the message with &amp; color codes
     */
    public static void send(CommandSender sender, String message) {
        if (sender == null || message == null) {
            return;
        }
        sender.sendMessage(
                LegacyComponentSerializer.legacySection().serialize(
                        PREFIX.append(ColorUtils.toComponent(message))
                )
        );
    }

    /**
     * Sends a raw (unprefixed) color-translated message to an {@link Audience}.
     *
     * @param audience the recipient
     * @param message  the message with &amp; color codes
     */
    public static void sendRaw(Audience audience, String message) {
        if (audience == null || message == null) {
            return;
        }
        audience.sendMessage(ColorUtils.toComponent(message));
    }

    /**
     * Sends a raw (unprefixed) color-translated message to a {@link CommandSender}.
     *
     * @param sender  the command sender
     * @param message the message with &amp; color codes
     */
    public static void sendRaw(CommandSender sender, String message) {
        if (sender == null || message == null) {
            return;
        }
        sender.sendMessage(ColorUtils.legacy(message));
    }

    /**
     * Returns the plugin prefix as a Component.
     *
     * @return the prefix Component
     */
    public static Component getPrefix() {
        return PREFIX;
    }
}
