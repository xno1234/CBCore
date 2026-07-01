package de.cbnetwork.cbcore.modules.sign;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SignModule implements Module {

    private static final String MODULE_NAME = "sign";
    private static final String MESSAGES_PATH = "modules/sign/messages.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private SignMessages messages;
    private NamespacedKey signatureKey;
    private int cooldownSeconds;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public SignModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        var moduleConfig = configManager.loadConfig("modules/sign/config.yml");
        this.cooldownSeconds = moduleConfig.getInt("cooldown-seconds", 5);

        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        this.messages = new SignMessages(messagesConfig);

        this.signatureKey = new NamespacedKey(plugin, "signed");

        plugin.getCommand("sign").setExecutor(new SignCommand(plugin, messages, this));
        plugin.getCommand("sign").setTabCompleter(new SignCommand(plugin, messages, this));
        plugin.getCommand("rename").setExecutor(new RenameCommand(plugin, messages, this));
        plugin.getCommand("lore").setExecutor(new LoreCommand(plugin, messages));
        plugin.getCommand("lore").setTabCompleter(new LoreCommand(plugin, messages));

        plugin.getSLF4JLogger().info("Sign module enabled (cooldown: {}s)", cooldownSeconds);
    }

    @Override
    public void disable() {
        plugin.getCommand("sign").setExecutor(null);
        plugin.getCommand("sign").setTabCompleter(null);
        plugin.getCommand("rename").setExecutor(null);
        plugin.getCommand("lore").setExecutor(null);
        plugin.getCommand("lore").setTabCompleter(null);

        cooldowns.clear();

        plugin.getSLF4JLogger().info("Sign module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    public SignMessages getMessages() {
        return messages;
    }

    public NamespacedKey getSignatureKey() {
        return signatureKey;
    }

    public boolean isOnCooldown(UUID playerId) {
        Long expiry = cooldowns.get(playerId);
        if (expiry == null) return false;
        if (System.currentTimeMillis() >= expiry) {
            cooldowns.remove(playerId);
            return false;
        }
        return true;
    }

    public long getCooldownRemaining(UUID playerId) {
        Long expiry = cooldowns.get(playerId);
        if (expiry == null) return 0;
        long remaining = (expiry - System.currentTimeMillis()) / 1000;
        return Math.max(0, remaining);
    }

    public void setCooldown(UUID playerId) {
        cooldowns.put(playerId, System.currentTimeMillis() + (cooldownSeconds * 1000L));
    }
}
