package de.cbnetwork.cbcore.modules.message;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MessageManager {

    private final Map<UUID, String> lastConversation;
    private final Set<UUID> socialSpies;

    public MessageManager() {
        this.lastConversation = new ConcurrentHashMap<>();
        this.socialSpies = new HashSet<>();
    }

    public void setLastConversation(Player player, Player target) {
        lastConversation.put(player.getUniqueId(), target.getName());
        lastConversation.put(target.getUniqueId(), player.getName());
    }

    public Player getLastConversation(Player player) {
        String targetName = lastConversation.get(player.getUniqueId());
        if (targetName == null) return null;
        return Bukkit.getPlayer(targetName);
    }

    public boolean isSocialSpy(Player player) {
        return socialSpies.contains(player.getUniqueId());
    }

    public boolean toggleSocialSpy(Player player) {
        UUID uuid = player.getUniqueId();
        if (socialSpies.contains(uuid)) {
            socialSpies.remove(uuid);
            return false;
        } else {
            socialSpies.add(uuid);
            return true;
        }
    }

    public Set<UUID> getSocialSpies() {
        return socialSpies;
    }
}
