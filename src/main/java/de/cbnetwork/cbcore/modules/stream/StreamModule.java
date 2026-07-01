package de.cbnetwork.cbcore.modules.stream;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class StreamModule implements Module {

    private static final String MODULE_NAME = "stream";
    private static final String MESSAGES_PATH = "modules/stream/messages.yml";
    private static final String STREAMERS_PATH = "modules/stream/streamers.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private final Map<String, String> streamerLinks;
    private final Map<UUID, String> livePlayers;
    private StreamMessages messages;

    public StreamModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.streamerLinks = new HashMap<>();
        this.livePlayers = new HashMap<>();
    }

    @Override
    public void enable() {
        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        this.messages = new StreamMessages(messagesConfig);

        loadStreamers();

        plugin.getCommand("live").setExecutor(new StreamCommand(plugin, this, messages));
        plugin.getCommand("setlink").setExecutor(new SetLinkCommand(this, messages));
        plugin.getCommand("streamadmin").setExecutor(new StreamAdminCommand(this, messages));
        plugin.getCommand("streams").setExecutor(new StreamsCommand(this, messages));

        plugin.getSLF4JLogger().info("Stream module enabled");
    }

    @Override
    public void disable() {
        plugin.getCommand("live").setExecutor(null);
        plugin.getCommand("setlink").setExecutor(null);
        plugin.getCommand("streamadmin").setExecutor(null);
        plugin.getCommand("streams").setExecutor(null);

        streamerLinks.clear();
        livePlayers.clear();
        plugin.getSLF4JLogger().info("Stream module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    public boolean isStreamer(String playerName) {
        return streamerLinks.containsKey(playerName.toLowerCase(Locale.ROOT));
    }

    public void addStreamer(String playerName) {
        streamerLinks.put(playerName.toLowerCase(Locale.ROOT), null);
        saveStreamers();
    }

    public void removeStreamer(String playerName) {
        streamerLinks.remove(playerName.toLowerCase(Locale.ROOT));
        livePlayers.entrySet().removeIf(e -> {
            String name = plugin.getServer().getOfflinePlayer(e.getKey()).getName();
            return name != null && name.equalsIgnoreCase(playerName);
        });
        saveStreamers();
    }

    public Set<String> getStreamers() {
        return Set.copyOf(streamerLinks.keySet());
    }

    public String getLink(String playerName) {
        return streamerLinks.get(playerName.toLowerCase(Locale.ROOT));
    }

    public void setLink(String playerName, String url) {
        streamerLinks.put(playerName.toLowerCase(Locale.ROOT), url);
        saveStreamers();
    }

    public String detectPlatform(String url) {
        String lower = url.toLowerCase(Locale.ROOT);
        if (lower.contains("youtube.com") || lower.contains("youtu.be")) {
            return "youtube";
        }
        if (lower.contains("tiktok.com")) {
            return "tiktok";
        }
        if (lower.contains("twitch.tv")) {
            return "twitch";
        }
        return null;
    }

    public boolean toggleLive(UUID uuid, String platform) {
        if (livePlayers.containsKey(uuid)) {
            livePlayers.remove(uuid);
            return false;
        }
        livePlayers.put(uuid, platform);
        return true;
    }

    public boolean isLive(UUID uuid) {
        return livePlayers.containsKey(uuid);
    }

    public String getPlatform(UUID uuid) {
        return livePlayers.get(uuid);
    }

    public Map<UUID, String> getLivePlayers() {
        return Map.copyOf(livePlayers);
    }

    public StreamMessages getMessages() {
        return messages;
    }

    private void loadStreamers() {
        streamerLinks.clear();
        File file = new File(plugin.getDataFolder(), STREAMERS_PATH);
        if (!file.exists()) return;
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = config.getConfigurationSection("streamers");
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            streamerLinks.put(key.toLowerCase(Locale.ROOT), section.getString(key));
        }
    }

    private void saveStreamers() {
        FileConfiguration config = new YamlConfiguration();
        for (var entry : streamerLinks.entrySet()) {
            config.set("streamers." + entry.getKey(), entry.getValue());
        }
        try {
            config.save(new File(plugin.getDataFolder(), STREAMERS_PATH));
        } catch (IOException e) {
            plugin.getSLF4JLogger().warn("Could not save streamers", e);
        }
    }

    public CBCore getPlugin() {
        return plugin;
    }
}
