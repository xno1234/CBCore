package de.cbnetwork.cbcore.modules.juwelen;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.Bukkit;

public class JuwelenModule implements Module {

    private static final String MODULE_NAME = "juwelen";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private JuwelenManager manager;
    private JuwelenMessages messages;
    private JuwelenPlaceholderExpansion expansion;
    private JuwelenShopManager shopManager;
    private JuwelenShopGUI shopGUI;

    public JuwelenModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        var db = plugin.getDatabaseManager();
        this.manager = new JuwelenManager(db);
        manager.initTable();

        this.shopManager = new JuwelenShopManager(plugin);
        shopManager.load();

        var messagesConfig = configManager.loadConfig("modules/juwelen/messages.yml");
        this.messages = new JuwelenMessages(messagesConfig);

        this.shopGUI = new JuwelenShopGUI(plugin, shopManager, manager);
        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().registerEvents(shopGUI, plugin));

        var juwelenCmd = plugin.getCommand("juwelen");
        if (juwelenCmd != null) {
            juwelenCmd.setExecutor(new JuwelenCommand(messages, manager, shopGUI, shopManager));
        }

        var adminCmd = plugin.getCommand("juwelenadmin");
        if (adminCmd != null) {
            var executor = new JuwelenAdminCommand(plugin, messages, manager);
            adminCmd.setExecutor(executor);
            adminCmd.setTabCompleter(executor);
        }

        var shopCmd = plugin.getCommand("juwelenshop");
        if (shopCmd != null) {
            shopCmd.setExecutor((sender, cmd, label, args) -> {
                if (!(sender instanceof org.bukkit.entity.Player player)) {
                    messages.send(sender, "player-only");
                    return true;
                }
                shopGUI.openMainShop(player);
                return true;
            });
        }

        // Register PAPI expansion if PlaceholderAPI is present
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            this.expansion = new JuwelenPlaceholderExpansion(manager);
            expansion.register();
        }

        plugin.getSLF4JLogger().info("Juwelen module enabled");
    }

    @Override
    public void disable() {
        var juwelenCmd = plugin.getCommand("juwelen");
        if (juwelenCmd != null) {
            juwelenCmd.setExecutor(null);
        }

        var adminCmd = plugin.getCommand("juwelenadmin");
        if (adminCmd != null) {
            adminCmd.setExecutor(null);
            adminCmd.setTabCompleter(null);
        }

        var shopCmd = plugin.getCommand("juwelenshop");
        if (shopCmd != null) {
            shopCmd.setExecutor(null);
        }

        if (expansion != null) {
            expansion.unregister();
            expansion = null;
        }

        plugin.getSLF4JLogger().info("Juwelen module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }
}
