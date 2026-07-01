package de.cbnetwork.cbcore.modules.rtp;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class RTPCommand implements CommandExecutor {

    private static final String PERM_RTP = "cbcore.rtp";

    private final CBCore plugin;
    private final RTPMessages messages;
    private final RTPModule rtpModule;
    private final RTPGui gui;
    private final boolean useDeluxeMenus;

    public RTPCommand(CBCore plugin, RTPMessages messages, RTPModule rtpModule, RTPGui gui, boolean useDeluxeMenus) {
        this.plugin = plugin;
        this.messages = messages;
        this.rtpModule = rtpModule;
        this.gui = gui;
        this.useDeluxeMenus = useDeluxeMenus;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "no-console");
            return true;
        }

        if (!player.hasPermission(PERM_RTP)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (args.length == 0) {
            if (useDeluxeMenus) {
                Plugin dmPlugin = Bukkit.getPluginManager().getPlugin("DeluxeMenus");
                if (dmPlugin != null && dmPlugin.isEnabled()) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "dm open rtp " + player.getName());
                    return true;
                }
            }
            gui.open(player);
            return true;
        }

        String worldName = args[0];
        World world = plugin.getServer().getWorld(worldName);

        if (world == null) {
            messages.send(player, "world-not-found", "world", worldName);
            return true;
        }

        if (rtpModule.isWorldDisabled(world.getName())) {
            messages.send(player, "disabled-world");
            return true;
        }

        if (rtpModule.isOnCooldown(player.getUniqueId())) {
            int remaining = rtpModule.getRemainingCooldown(player.getUniqueId());
            messages.send(player, "cooldown", "time", String.valueOf(remaining));
            return true;
        }

        messages.send(player, "searching");
        rtpModule.findSafeLocationAsync(world).thenAccept(loc -> {
            if (loc == null) {
                messages.send(player, "no-safe-location");
                return;
            }
            rtpModule.setCooldown(player.getUniqueId());
            player.teleport(loc);
            messages.send(player, "teleported", "world", rtpModule.getDisplayName(world.getName()));
        });
        return true;
    }
}
