package de.cbnetwork.cbcore.commands;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.managers.ModuleManager;
import de.cbnetwork.cbcore.modules.help.HelpModule;
import de.cbnetwork.cbcore.modules.rtp.RTPModule;
import de.cbnetwork.cbcore.utils.MessageUtils;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;

/**
 * Main plugin command handler for /cbcore.
 * <p>
 * Provides the following subcommands:
 * <ul>
 *   <li><b>reload</b> - Reloads all configurations and modules</li>
 *   <li><b>info</b> - Displays plugin version and module status</li>
 * </ul>
 */
public class CBCoreCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("reload", "info", "rtp", "getbook");

    private final CBCore plugin;
    private final ModuleManager moduleManager;

    /**
     * Creates a new CBCoreCommand.
     *
     * @param plugin        the main plugin instance
     * @param moduleManager the module manager
     */
    public CBCoreCommand(CBCore plugin, ModuleManager moduleManager) {
        this.plugin = plugin;
        this.moduleManager = moduleManager;
    }

    /**
     * Executes the /cbcore command.
     *
     * @param sender  the command sender
     * @param command the command
     * @param label   the alias used
     * @param args    the command arguments
     * @return true if the command was handled
     */
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            MessageUtils.send(sender, "&7Use &6/cbcore help &7for a list of commands");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> handleReload(sender);
            case "info" -> handleInfo(sender);
            case "rtp" -> handleRtp(sender, args);
            case "getbook" -> handleGetBook(sender);
            case "help" -> handleHelp(sender);
            default -> MessageUtils.send(sender, "&cUnknown subcommand. Use &6/cbcore help&c.");
        }

        return true;
    }

    /**
     * Reloads all plugin configurations and modules.
     *
     * @param sender the command sender
     */
    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("cbcore.reload")) {
            MessageUtils.send(sender, getMessage("messages.reload.no-permission", "&cDu hast keine Berechtigung, das Plugin zu reloaden."));
            return;
        }

        long startTime = System.currentTimeMillis();
        MessageUtils.send(sender, getMessage("messages.reload.start", "&7Lade CBCore neu..."));

        try {
            moduleManager.reloadModules();
            var rootConfig = plugin.getConfigManager().getConfig("config.yml");
            MessageUtils.setPrefix(rootConfig.getString("prefix", ""));
            long elapsed = System.currentTimeMillis() - startTime;
            MessageUtils.send(sender, getMessage("messages.reload.success", "&aCBCore erfolgreich neugeladen in %time%ms").replace("%time%", String.valueOf(elapsed)));
        } catch (Exception e) {
            MessageUtils.send(sender, getMessage("messages.reload.error", "&cBeim Neuladen ist ein Fehler aufgetreten. Bitte Konsolen-Log prüfen."));
            plugin.getSLF4JLogger().warn("Reload failed", e);
        }
    }

    private String getMessage(String path, String fallback) {
        var config = plugin.getConfigManager().getConfig("config.yml");
        if (config == null) return fallback;
        return config.getString(path, fallback);
    }

    /**
     * Displays plugin information and enabled module status.
     *
     * @param sender the command sender
     */
    private void handleInfo(CommandSender sender) {
        MessageUtils.send(sender, "&6&lCBCore &7v" + plugin.getDescription().getVersion());
        MessageUtils.send(sender, "&7Author: &f" + String.join(", ", plugin.getDescription().getAuthors()));
        MessageUtils.send(sender, "&7Modules: &f" + moduleManager.getModules().size());

        for (var module : moduleManager.getModules()) {
            MessageUtils.send(sender, "  &8- &f" + module.getName());
        }
    }

    /**
     * Handles the /cbcore rtp subcommand to disable/enable/list RTP worlds.
     *
     * @param sender the command sender
     * @param args   the command arguments
     */
    private void handleRtp(CommandSender sender, String[] args) {
        if (!sender.hasPermission("cbcore.rtp.admin")) {
            MessageUtils.send(sender, "&cDu hast dafür keine Berechtigung!");
            return;
        }

        Optional<de.cbnetwork.cbcore.api.Module> opt = moduleManager.getModule("rtp");
        if (opt.isEmpty()) {
            MessageUtils.send(sender, "&cDas RTP-Modul ist nicht aktiviert.");
            return;
        }

        RTPModule rtpModule = (RTPModule) opt.get();

        if (args.length < 2) {
            MessageUtils.send(sender, "&7Nutze: &6/cbcore rtp <disable|enable|list> [welt]");
            return;
        }

        switch (args[1].toLowerCase()) {
            case "disable" -> {
                if (args.length < 3) {
                    MessageUtils.send(sender, "&7Nutze: &6/cbcore rtp disable <welt>");
                    return;
                }
                String worldName = args[2];
                World world = Bukkit.getWorld(worldName);
                if (world == null) {
                    MessageUtils.send(sender, "&cDie Welt &7" + worldName + " &cwurde nicht gefunden!");
                    return;
                }
                if (rtpModule.isWorldDisabled(world.getName())) {
                    rtpModule.getMessages().send(sender, "already-disabled", "world", world.getName());
                    return;
                }
                rtpModule.setWorldDisabled(world.getName(), true);
                rtpModule.getMessages().send(sender, "disabled", "world", world.getName());
            }
            case "enable" -> {
                if (args.length < 3) {
                    MessageUtils.send(sender, "&7Nutze: &6/cbcore rtp enable <welt>");
                    return;
                }
                String worldName = args[2];
                World world = Bukkit.getWorld(worldName);
                if (world == null) {
                    MessageUtils.send(sender, "&cDie Welt &7" + worldName + " &cwurde nicht gefunden!");
                    return;
                }
                if (!rtpModule.isWorldDisabled(world.getName())) {
                    rtpModule.getMessages().send(sender, "already-enabled", "world", world.getName());
                    return;
                }
                rtpModule.setWorldDisabled(world.getName(), false);
                rtpModule.getMessages().send(sender, "enabled", "world", world.getName());
            }
            case "list" -> {
                var disabled = rtpModule.getDisabledWorlds();
                if (disabled.isEmpty()) {
                    rtpModule.getMessages().send(sender, "no-disabled-worlds");
                } else {
                    rtpModule.getMessages().send(sender, "list-header", "count", String.valueOf(disabled.size()));
                    for (String w : disabled) {
                        rtpModule.getMessages().send(sender, "list-entry", "world", w);
                    }
                }
            }
            default -> MessageUtils.send(sender, "&7Nutze: &6/cbcore rtp <disable|enable|list> [welt]");
        }
    }

    /**
     * Gibt dem Spieler das Help-Buch als Item.
     *
     * @param sender the command sender
     */
    private void handleGetBook(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            MessageUtils.send(sender, "&cDieser Befehl kann nur ingame ausgeführt werden!");
            return;
        }

        if (!player.hasPermission("cbcore.help")) {
            MessageUtils.send(sender, "&cDu hast dafür keine Berechtigung!");
            return;
        }

        Optional<de.cbnetwork.cbcore.api.Module> opt = moduleManager.getModule("help");
        if (opt.isEmpty()) {
            MessageUtils.send(sender, "&cDas Help-Modul ist nicht aktiviert.");
            return;
        }

        HelpModule helpModule = (HelpModule) opt.get();
        var book = helpModule.getHelpCommand().buildBook();

        var leftover = player.getInventory().addItem(book);
        if (!leftover.isEmpty()) {
            var world = player.getWorld();
            for (var item : leftover.values()) {
                world.dropItemNaturally(player.getLocation(), item);
            }
        }

        MessageUtils.send(sender, "&7Du hast das &6Help-Buch &7erhalten!");
    }

    /**
     * Displays the help message.
     *
     * @param sender the command sender
     */
    private void handleHelp(CommandSender sender) {
        MessageUtils.send(sender, "&6&lCBCore Commands:");
        MessageUtils.send(sender, "  &6/cbcore reload &7- Reload the plugin");
        MessageUtils.send(sender, "  &6/cbcore info &7- Show plugin information");
        MessageUtils.send(sender, "  &6/cbcore rtp <disable|enable|list> &7- RTP-Welten verwalten");
        MessageUtils.send(sender, "  &6/cbcore help &7- Show this help message");
    }

    /**
     * Provides tab completion for the /cbcore command.
     *
     * @param sender  the command sender
     * @param command the command
     * @param label   the alias used
     * @param args    the command arguments
     * @return list of completion suggestions
     */
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String input = args[0].toLowerCase();
            return SUBCOMMANDS.stream()
                    .filter(s -> s.startsWith(input))
                    .toList();
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("rtp")) {
            String input = args[1].toLowerCase();
            return List.of("disable", "enable", "list").stream()
                    .filter(s -> s.startsWith(input))
                    .toList();
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("rtp")
                && (args[1].equalsIgnoreCase("disable") || args[1].equalsIgnoreCase("enable"))) {
            String input = args[2].toLowerCase();
            return plugin.getServer().getWorlds().stream()
                    .map(World::getName)
                    .filter(name -> name.toLowerCase().startsWith(input))
                    .toList();
        }

        return List.of();
    }
}
