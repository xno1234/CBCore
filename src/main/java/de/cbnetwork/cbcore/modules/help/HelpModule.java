package de.cbnetwork.cbcore.modules.help;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;

import java.util.ArrayList;
import java.util.List;

public class HelpModule implements Module {

    private static final String MODULE_NAME = "help";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private HelpCommand helpCommand;
    private String title;
    private String author;
    private List<String> pages;

    public HelpModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void enable() {
        var moduleConfig = configManager.loadConfig("modules/help/config.yml");
        var rootConfig = configManager.getConfig("config.yml");

        this.title = moduleConfig.getString("title", "&6&lHelp");
        if (rootConfig != null && rootConfig.isString("book-title")) {
            this.title = rootConfig.getString("book-title");
        }

        this.author = moduleConfig.getString("author", "&6Server");
        if (rootConfig != null && rootConfig.isString("book-author")) {
            this.author = rootConfig.getString("book-author");
        }

        var rawPages = (List<List<String>>) moduleConfig.getList("pages");
        this.pages = new ArrayList<>();
        if (rawPages != null) {
            for (var pageLines : rawPages) {
                pages.add(String.join("\n", pageLines));
            }
        }

        var messagesConfig = configManager.loadConfig("modules/help/messages.yml");
        var messages = new HelpMessages(messagesConfig);

        this.helpCommand = new HelpCommand(messages, title, author, pages);

        var helpCmd = plugin.getCommand("help");
        if (helpCmd != null) {
            helpCmd.setExecutor(helpCommand);
        }

        plugin.getSLF4JLogger().info("Help module enabled ({} pages)", pages.size());
    }

    @Override
    public void disable() {
        var helpCmd = plugin.getCommand("help");
        if (helpCmd != null) {
            helpCmd.setExecutor(null);
        }

        plugin.getSLF4JLogger().info("Help module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    public HelpCommand getHelpCommand() {
        return helpCommand;
    }

    public void reload() {
        disable();
        enable();
    }
}
