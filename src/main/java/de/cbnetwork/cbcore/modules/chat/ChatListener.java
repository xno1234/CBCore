package de.cbnetwork.cbcore.modules.chat;

import de.cbnetwork.cbcore.utils.ColorUtils;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.regex.Pattern;

public class ChatListener implements Listener {

    private final ChatMessages messages;
    private final ChatManager chatManager;
    private final String format;
    private final String joinMessage;
    private final String firstJoinMessage;
    private final String quitMessage;
    private final boolean antiSpamEnabled;
    private final String antiSpamBypassPermission;
    private final boolean filterEnabled;
    private final String filterBypassPermission;
    private final String filterNotifyPermission;
    private final List<Pattern> blockedPatterns;

    public ChatListener(ChatMessages messages, ChatManager chatManager, ChatConfig config) {
        this.messages = messages;
        this.chatManager = chatManager;
        this.format = config.format();
        this.joinMessage = config.joinMessage();
        this.firstJoinMessage = config.firstJoinMessage();
        this.quitMessage = config.quitMessage();
        this.antiSpamEnabled = config.antiSpamEnabled();
        this.antiSpamBypassPermission = config.antiSpamBypassPermission();
        this.filterEnabled = config.filterEnabled();
        this.filterBypassPermission = config.filterBypassPermission();
        this.filterNotifyPermission = config.filterNotifyPermission();
        this.blockedPatterns = config.blockedPatterns().stream()
                .map(Pattern::compile)
                .toList();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        String msg = player.hasPlayedBefore() ? joinMessage : firstJoinMessage;
        String formatted = msg.replace("{player}", player.getName());
        event.joinMessage(ColorUtils.toComponentMiniMessage(formatted));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        String formatted = quitMessage.replace("{player}", player.getName());
        event.quitMessage(ColorUtils.toComponentMiniMessage(formatted));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        String plainMessage = PlainTextComponentSerializer.plainText().serialize(event.message());

        if (chatManager.hasChatToggledOff(player)) {
            event.setCancelled(true);
            messages.send(player, "chat-toggled-off");
            return;
        }

        if (filterEnabled && !player.hasPermission(filterBypassPermission)) {
            for (Pattern pattern : blockedPatterns) {
                if (pattern.matcher(plainMessage).find()) {
                    event.setCancelled(true);
                    messages.send(player, "filter-blocked");
                    notifyStaff(player, plainMessage);
                    return;
                }
            }
        }

        if (antiSpamEnabled && !player.hasPermission(antiSpamBypassPermission)) {
            if (chatManager.isSpamming(player)) {
                event.setCancelled(true);
                messages.send(player, "spam-warning", "seconds", String.valueOf(chatManager.getRemainingCooldown(player)));
                return;
            }
            chatManager.logMessage(player);
        }

        Component messageComponent = buildMessageWithItem(player, plainMessage);
        event.renderer(createRenderer(player, messageComponent));
    }

    private Component buildMessageWithItem(Player player, String plainMessage) {
        String lower = plainMessage.toLowerCase();
        int index = lower.indexOf("[item]");
        if (index == -1) {
            return ColorUtils.toComponent(plainMessage);
        }

        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.isEmpty()) {
            String replaced = plainMessage.substring(0, index)
                    + messages.get("item-empty")
                    + plainMessage.substring(index + 6);
            return ColorUtils.toComponent(replaced);
        }

        Component itemComponent = item.displayName().hoverEvent(item.asHoverEvent());

        Component before = ColorUtils.toComponent(plainMessage.substring(0, index));
        Component after = ColorUtils.toComponent(plainMessage.substring(index + 6));

        return before.append(itemComponent).append(after);
    }

    private ChatRenderer createRenderer(Player player, Component message) {
        return (source, sourceDisplayName, sourceMessage, viewer) -> {
            String formatted = format.replace("{player}", player.getName());

            if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
                formatted = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, formatted);
            }

            int msgIndex = formatted.indexOf("{message}");
            if (msgIndex == -1) {
                return ColorUtils.toComponentMiniMessage(formatted);
            }

            Component before = ColorUtils.toComponentMiniMessage(formatted.substring(0, msgIndex));
            Component after = ColorUtils.toComponentMiniMessage(formatted.substring(msgIndex + 9));

            return before.append(message).append(after);
        };
    }

    private void notifyStaff(Player player, String message) {
        String notifyMsg = messages.get("filter-notify", "player", player.getName(), "message", message);
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.hasPermission(filterNotifyPermission) && !online.equals(player)) {
                online.sendMessage(ColorUtils.legacy(notifyMsg));
            }
        }
        Bukkit.getConsoleSender().sendMessage(ColorUtils.legacy(notifyMsg));
    }

}
