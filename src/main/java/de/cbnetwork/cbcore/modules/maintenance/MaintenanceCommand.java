package de.cbnetwork.cbcore.modules.maintenance;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.List;

public class MaintenanceCommand implements CommandExecutor, TabCompleter {

    private final CBCore plugin;
    private final MaintenanceMessages messages;
    private final MaintenanceModule module;

    public MaintenanceCommand(CBCore plugin, MaintenanceMessages messages, MaintenanceModule module) {
        this.plugin = plugin;
        this.messages = messages;
        this.module = module;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("cbcore.maintenance")) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length < 1) {
            messages.send(sender, "usage");
            return true;
        }

        return switch (args[0].toLowerCase()) {
            case "an", "on", "ein" -> {
                if (module.isEnabled()) {
                    messages.send(sender, "already-enabled");
                } else {
                    module.setEnabled(true);
                    messages.send(sender, "enabled");
                }
                yield true;
            }
            case "aus", "off" -> {
                if (!module.isEnabled()) {
                    messages.send(sender, "already-disabled");
                } else {
                    module.setEnabled(false);
                    messages.send(sender, "disabled");
                }
                yield true;
            }
            default -> {
                messages.send(sender, "usage");
                yield true;
            }
        };
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender.hasPermission("cbcore.maintenance")) {
            return List.of("an", "aus").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}
