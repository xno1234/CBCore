package de.cbnetwork.cbcore.modules.vanish;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import de.cbnetwork.cbcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.server.ServerListPingEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class VanishModule implements Module, Listener {

    private static final String MODULE_NAME = "vanish";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private final Set<UUID> vanished = new HashSet<>();
    private BukkitRunnable actionbarTask;
    private VanishMessages messages;
    private String actionbarText;

    public VanishModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        var moduleConfig = configManager.loadConfig("modules/vanish/config.yml");
        boolean actionbarEnabled = moduleConfig.getBoolean("actionbar.enabled", true);
        this.actionbarText = moduleConfig.getString("actionbar.text", "&c&lVANISH &8- &7Du bist unsichtbar");

        var messagesConfig = configManager.loadConfig("modules/vanish/messages.yml");
        this.messages = new VanishMessages(messagesConfig);

        var vanishCmd = plugin.getCommand("vanish");
        if (vanishCmd != null) {
            vanishCmd.setExecutor(new VanishCommand(messages, this));
        }

        // Delay to avoid PlugmanX classloader deadlock
        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().registerEvents(this, plugin));

        if (actionbarEnabled) {
            actionbarTask = new BukkitRunnable() {
                @Override
                public void run() {
                    Component comp = ColorUtils.toComponent(actionbarText);
                    for (UUID id : vanished) {
                        Player p = Bukkit.getPlayer(id);
                        if (p != null && p.isOnline()) {
                            p.sendActionBar(comp);
                        }
                    }
                }
            };
            actionbarTask.runTaskTimer(plugin, 0, moduleConfig.getInt("actionbar.interval-ticks", 20));
        }

        plugin.getSLF4JLogger().info("Vanish module enabled");
    }

    @Override
    public void disable() {
        var vanishCmd = plugin.getCommand("vanish");
        if (vanishCmd != null) {
            vanishCmd.setExecutor(null);
        }

        if (actionbarTask != null) {
            actionbarTask.cancel();
            actionbarTask = null;
        }

        // Show all vanished players again
        for (UUID id : vanished) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                showPlayer(p);
            }
        }
        vanished.clear();

        HandlerList.unregisterAll(this);
        plugin.getSLF4JLogger().info("Vanish module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    public boolean isVanished(UUID playerId) {
        return vanished.contains(playerId);
    }

    public boolean isVanished(Player player) {
        return vanished.contains(player.getUniqueId());
    }

    public boolean toggleVanish(Player player) {
        UUID id = player.getUniqueId();
        if (vanished.contains(id)) {
            vanished.remove(id);
            showPlayer(player);
            return false;
        } else {
            vanished.add(id);
            hidePlayer(player);
            return true;
        }
    }

    private void hidePlayer(Player player) {
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (!other.equals(player) && !other.hasPermission("cbcore.vanish.see")) {
                other.hidePlayer(plugin, player);
            }
        }
        player.setPlayerListName(null);
    }

    private void showPlayer(Player player) {
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (!other.equals(player)) {
                other.showPlayer(plugin, player);
            }
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player joined = event.getPlayer();
        // Hide all vanished players from the joining player (unless they have see permission)
        if (!joined.hasPermission("cbcore.vanish.see")) {
            for (UUID id : vanished) {
                Player vanishedPlayer = Bukkit.getPlayer(id);
                if (vanishedPlayer != null) {
                    joined.hidePlayer(plugin, vanishedPlayer);
                }
            }
        }
    }

    @EventHandler
    public void onServerListPing(ServerListPingEvent event) {
        if (vanished.isEmpty()) return;

        Set<UUID> vanishedCopy = Set.copyOf(vanished);
        int adjustedCount = Bukkit.getOnlinePlayers().size() - vanishedCopy.size();

        if (event instanceof PaperServerListPingEvent paperEvent) {
            // Paper API — direct methods, no reflection needed
            paperEvent.setNumPlayers(adjustedCount);

            var listed = paperEvent.getListedPlayers();
            var keep = new ArrayList<>(listed);
            keep.removeIf(info -> vanishedCopy.contains(info.id()));
            listed.clear();
            listed.addAll(keep);

            plugin.getSLF4JLogger().info("Vanish: paper ping adjusted count={} sample={}",
                    adjustedCount, keep.size());
        } else {
            // Fallback via reflection for non-Paper servers
            try {
                Method setNum = event.getClass().getMethod("numPlayers", int.class);
                setNum.invoke(event, adjustedCount);
            } catch (NoSuchMethodException e) {
                plugin.getSLF4JLogger().warn("Vanish: numPlayers(int) not found on {}", event.getClass().getName());
            } catch (InvocationTargetException | IllegalAccessException e) {
                plugin.getSLF4JLogger().warn("Vanish: failed to set numPlayers", e);
            }

            try {
                Method playersMethod = event.getClass().getMethod("players");
                @SuppressWarnings("unchecked")
                var players = (List<Object>) playersMethod.invoke(event);
                List<Object> keep = new ArrayList<>();
                for (Object data : players) {
                    try {
                        var getProfile = data.getClass().getMethod("getProfile");
                        Object profile = getProfile.invoke(data);
                        var getId = profile.getClass().getMethod("getId");
                        UUID uuid = (UUID) getId.invoke(profile);
                        if (!vanishedCopy.contains(uuid)) {
                            keep.add(data);
                        }
                    } catch (Exception ex) {
                        keep.add(data);
                    }
                }
                int removed = players.size() - keep.size();
                players.clear();
                players.addAll(keep);
                plugin.getSLF4JLogger().info("Vanish: reflection ping sample removed={} remaining={}",
                        removed, keep.size());
            } catch (NoSuchMethodException e) {
                plugin.getSLF4JLogger().warn("Vanish: players() not found on {} (not Paper?)", event.getClass().getName());
            } catch (InvocationTargetException | IllegalAccessException e) {
                plugin.getSLF4JLogger().warn("Vanish: failed to modify ping sample list", e);
            }
        }
    }
}
