package de.cbnetwork.cbcore.modules.starter;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import de.cbnetwork.cbcore.modules.help.HelpModule;
import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public class StarterModule implements Module, Listener {

    private static final String MODULE_NAME = "starter";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private StarterMessages messages;
    private List<StarterItem> starterItems;
    private List<String> starterCommands;

    public StarterModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        var moduleConfig = configManager.loadConfig("modules/starter/config.yml");
        this.starterItems = loadItems(moduleConfig);
        this.starterCommands = moduleConfig.getStringList("commands");

        var messagesConfig = configManager.loadConfig("modules/starter/messages.yml");
        this.messages = new StarterMessages(messagesConfig);

        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().registerEvents(this, plugin));

        plugin.getSLF4JLogger().info("Starter module enabled ({} items, {} commands)",
                starterItems.size(), starterCommands.size());
    }

    @Override
    public void disable() {
        starterItems.clear();
        starterCommands.clear();
        HandlerList.unregisterAll(this);
        plugin.getSLF4JLogger().info("Starter module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (player.hasPlayedBefore()) return;

        // Give configured starter items
        for (StarterItem si : starterItems) {
            ItemStack item = si.build();
            var leftover = player.getInventory().addItem(item);
            if (!leftover.isEmpty()) {
                var world = player.getWorld();
                for (var drop : leftover.values()) {
                    world.dropItemNaturally(player.getLocation(), drop);
                }
            }
        }

        // Give the help book if the HelpModule is enabled
        var moduleManager = plugin.getModuleManager();
        if (moduleManager != null) {
            moduleManager.getModule("help").ifPresent(mod -> {
                HelpModule help = (HelpModule) mod;
                var book = help.getHelpCommand().buildBook();
                var leftover = player.getInventory().addItem(book);
                if (!leftover.isEmpty()) {
                    var world = player.getWorld();
                    for (var drop : leftover.values()) {
                        world.dropItemNaturally(player.getLocation(), drop);
                    }
                }
            });
        }

        // Execute console commands
        for (String cmd : starterCommands) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                    cmd.replace("{player}", player.getName()));
        }

        messages.send(player, "welcome", "player", player.getName());
    }

    private List<StarterItem> loadItems(FileConfiguration config) {
        var list = new java.util.ArrayList<StarterItem>();
        for (var section : config.getMapList("items")) {
            try {
                String matName = (String) section.get("material");
                Material mat = Material.valueOf(matName.toUpperCase());
                int amount = section.containsKey("amount") ? ((Number) section.get("amount")).intValue() : 1;
                String name = (String) section.get("name");
                @SuppressWarnings("unchecked")
                List<String> lore = (List<String>) section.get("lore");
                list.add(new StarterItem(mat, amount, name, lore));
            } catch (Exception e) {
                plugin.getSLF4JLogger().warn("Starter: invalid item entry: {}", section, e);
            }
        }
        return list;
    }

    private record StarterItem(Material material, int amount, String name, List<String> lore) {
        ItemStack build() {
            ItemStack item = new ItemStack(material, amount);
            if (name != null || lore != null) {
                ItemMeta meta = item.getItemMeta();
                if (name != null) meta.setDisplayName(ColorUtils.legacy(name));
                if (lore != null) meta.setLore(lore.stream().map(ColorUtils::legacy).toList());
                item.setItemMeta(meta);
            }
            return item;
        }
    }
}
