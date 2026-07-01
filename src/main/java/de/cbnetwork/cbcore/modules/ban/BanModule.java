package de.cbnetwork.cbcore.modules.ban;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

import java.util.UUID;

public class BanModule implements Module, Listener {

    private static final String MODULE_NAME = "ban";
    private static final String MESSAGES_PATH = "modules/ban/messages.yml";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private BanManager banManager;
    private MuteManager muteManager;
    private PunishmentHistory history;
    private BanMessages messages;
    private BanCommand banCommand;
    private TempBanCommand tempBanCommand;
    private UnbanCommand unbanCommand;
    private KickCommand kickCommand;
    private MuteCommand muteCommand;
    private UnmuteCommand unmuteCommand;
    private CheckCommand checkCommand;
    private HistoryCommand historyCommand;
    private MuteListener muteListener;

    public BanModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        var messagesConfig = configManager.loadConfig(MESSAGES_PATH);
        this.messages = new BanMessages(messagesConfig);
        this.banManager = new BanManager(plugin);
        this.muteManager = new MuteManager(plugin);
        this.history = new PunishmentHistory(plugin);

        this.banCommand = new BanCommand(plugin, banManager, messages, history);
        this.tempBanCommand = new TempBanCommand(plugin, banManager, messages, history);
        this.unbanCommand = new UnbanCommand(plugin, banManager, messages, history);
        this.kickCommand = new KickCommand(plugin, messages, history);
        this.muteCommand = new MuteCommand(plugin, messages, muteManager, history);
        this.unmuteCommand = new UnmuteCommand(plugin, muteManager, messages, history);
        this.checkCommand = new CheckCommand(plugin, messages, banManager, muteManager);
        this.historyCommand = new HistoryCommand(plugin, messages, history);
        this.muteListener = new MuteListener(muteManager, messages);

        setExecutor("ban", banCommand);
        setExecutor("tempban", tempBanCommand);
        setExecutor("unban", unbanCommand);
        setExecutor("kick", kickCommand);
        setExecutor("mute", muteCommand);
        setExecutor("unmute", unmuteCommand);
        setExecutor("check", checkCommand);
        setExecutor("history", historyCommand);

        Bukkit.getScheduler().runTask(plugin, () -> {
            Bukkit.getPluginManager().registerEvents(this, plugin);
            Bukkit.getPluginManager().registerEvents(muteListener, plugin);
        });

        plugin.getSLF4JLogger().info("Ban module enabled");
    }

    @Override
    public void disable() {
        setExecutor("ban", null);
        setExecutor("tempban", null);
        setExecutor("unban", null);
        setExecutor("kick", null);
        setExecutor("mute", null);
        setExecutor("unmute", null);
        setExecutor("check", null);
        setExecutor("history", null);

        HandlerList.unregisterAll(this);
        HandlerList.unregisterAll(muteListener);
        plugin.getSLF4JLogger().info("Ban module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerPreLogin(AsyncPlayerPreLoginEvent event) {
        UUID uuid = event.getUniqueId();
        if (!banManager.isBanned(uuid)) return;

        var ban = banManager.getBan(uuid);
        if (ban == null) return;

        String date = ban.formattedCreated();
        String kickMsg;
        if (ban.isPermanent()) {
            kickMsg = messages.getJoined("banned-kick-message", "\n",
                    "reason", ban.reason(),
                    "sender", ban.bannedBy(),
                    "date", date);
        } else {
            kickMsg = messages.getJoined("tempbanned-kick-message", "\n",
                    "reason", ban.reason(),
                    "sender", ban.bannedBy(),
                    "remaining", ban.formattedExpires(),
                    "date", date);
        }

        event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED,
                ColorUtils.toComponent(kickMsg));
    }

    private void setExecutor(String commandName, org.bukkit.command.CommandExecutor executor) {
        var cmd = plugin.getCommand(commandName);
        if (cmd != null) {
            cmd.setExecutor(executor);
        }
    }
}
