package de.cbnetwork.cbcore.modules.chat;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ChatManager {

    private final Map<UUID, Long> lastMessageTimes;
    private final Set<UUID> chatToggledOff;
    private final Set<UUID> commandSpies;
    private int cooldownSeconds;
    private int slowModeCooldown;

    public ChatManager(int cooldownSeconds) {
        this.lastMessageTimes = new HashMap<>();
        this.chatToggledOff = new HashSet<>();
        this.commandSpies = new HashSet<>();
        this.cooldownSeconds = cooldownSeconds;
        this.slowModeCooldown = 0;
    }

    public boolean isSpamming(Player player) {
        int effective = slowModeCooldown > 0 ? slowModeCooldown : cooldownSeconds;
        if (effective <= 0) return false;
        Long lastTime = lastMessageTimes.get(player.getUniqueId());
        if (lastTime == null) return false;
        return System.currentTimeMillis() - lastTime < effective * 1000L;
    }

    public int getRemainingCooldown(Player player) {
        int effective = slowModeCooldown > 0 ? slowModeCooldown : cooldownSeconds;
        if (effective <= 0) return 0;
        Long lastTime = lastMessageTimes.get(player.getUniqueId());
        if (lastTime == null) return 0;
        return Math.max(0, effective - (int) ((System.currentTimeMillis() - lastTime) / 1000));
    }

    public void logMessage(Player player) {
        lastMessageTimes.put(player.getUniqueId(), System.currentTimeMillis());
    }

    public boolean hasChatToggledOff(Player player) {
        return chatToggledOff.contains(player.getUniqueId());
    }

    public boolean toggleChat(Player player) {
        UUID uuid = player.getUniqueId();
        if (chatToggledOff.contains(uuid)) {
            chatToggledOff.remove(uuid);
            return false;
        }
        chatToggledOff.add(uuid);
        return true;
    }

    public boolean isCommandSpy(Player player) {
        return commandSpies.contains(player.getUniqueId());
    }

    public boolean toggleCommandSpy(Player player) {
        UUID uuid = player.getUniqueId();
        if (commandSpies.contains(uuid)) {
            commandSpies.remove(uuid);
            return false;
        }
        commandSpies.add(uuid);
        return true;
    }

    public Set<UUID> getCommandSpies() {
        return commandSpies;
    }

    public int getSlowModeCooldown() {
        return slowModeCooldown;
    }

    public void setSlowModeCooldown(int seconds) {
        this.slowModeCooldown = seconds;
    }

    public void clear() {
        lastMessageTimes.clear();
    }
}
