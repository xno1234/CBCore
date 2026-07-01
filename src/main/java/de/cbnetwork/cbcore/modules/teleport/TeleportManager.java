package de.cbnetwork.cbcore.modules.teleport;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public class TeleportManager {

    private final CBCore plugin;
    private final Map<UUID, TpaRequest> requests;
    private final Map<UUID, Long> cooldowns;
    private final int cooldownSeconds;
    private final int timeoutSeconds;

    public TeleportManager(CBCore plugin, int cooldownSeconds, int timeoutSeconds) {
        this.plugin = plugin;
        this.requests = new HashMap<>();
        this.cooldowns = new HashMap<>();
        this.cooldownSeconds = cooldownSeconds;
        this.timeoutSeconds = timeoutSeconds;
    }

    public boolean hasCooldown(Player player) {
        Long expiry = cooldowns.get(player.getUniqueId());
        return expiry != null && System.currentTimeMillis() < expiry;
    }

    public int getCooldownRemaining(Player player) {
        Long expiry = cooldowns.get(player.getUniqueId());
        if (expiry == null) return 0;
        int remaining = (int) ((expiry - System.currentTimeMillis()) / 1000);
        return Math.max(0, remaining);
    }

    public void startCooldown(Player player) {
        cooldowns.put(player.getUniqueId(),
                System.currentTimeMillis() + cooldownSeconds * 1000L);
    }

    public boolean sendRequest(Player sender, Player target) {
        return sendRequest(sender, target, false);
    }

    public boolean sendRequest(Player sender, Player target, boolean tpaHere) {
        if (requests.containsKey(sender.getUniqueId())) {
            return false;
        }
        TpaRequest req = new TpaRequest(sender.getUniqueId(), target.getUniqueId(), System.currentTimeMillis());
        req.tpaHere = tpaHere;
        requests.put(sender.getUniqueId(), req);
        return true;
    }

    public TpaRequest getRequestTo(Player target) {
        for (TpaRequest req : requests.values()) {
            if (req.target.equals(target.getUniqueId())) {
                return req;
            }
        }
        return null;
    }

    public TpaRequest getRequestFrom(Player sender) {
        return requests.get(sender.getUniqueId());
    }

    public TpaRequest removeRequest(UUID senderUuid) {
        return requests.remove(senderUuid);
    }

    public void expireOldRequests() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, TpaRequest>> it = requests.entrySet().iterator();
        while (it.hasNext()) {
            TpaRequest req = it.next().getValue();
            if (now - req.timestamp > timeoutSeconds * 1000L) {
                it.remove();
            }
        }
    }

    public void teleport(Player player, Location location) {
        player.teleport(location);
    }

    public static class TpaRequest {
        public final UUID sender;
        public final UUID target;
        public final long timestamp;
        public boolean tpaHere;
        public Player senderBukkit;
        public Player targetBukkit;

        public TpaRequest(UUID sender, UUID target, long timestamp) {
            this.sender = sender;
            this.target = target;
            this.timestamp = timestamp;
        }

        public boolean isExpired(int timeoutSeconds) {
            return System.currentTimeMillis() - timestamp > timeoutSeconds * 1000L;
        }
    }
}
