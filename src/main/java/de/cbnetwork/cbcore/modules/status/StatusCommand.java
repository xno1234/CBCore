package de.cbnetwork.cbcore.modules.status;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class StatusCommand implements CommandExecutor {

    private final StatusMessages messages;

    public StatusCommand(StatusMessages messages) {
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "console-usage", "label", label);
            return true;
        }

        if (!player.hasPermission("cbcore.status")) {
            messages.send(player, "no-permission");
            return true;
        }

        int onlinePlayers = Bukkit.getOnlinePlayers().size();
        int maxPlayers = Bukkit.getMaxPlayers();
        String version = Bukkit.getVersion();
        String bukkitVersion = Bukkit.getBukkitVersion();
        String motd = Bukkit.getMotd();

        double[] tps;
        try {
            tps = Bukkit.getTPS();
        } catch (Exception e) {
            tps = new double[]{20.0, 20.0, 20.0};
        }

        long uptime = System.currentTimeMillis() - getStartTime();

        messages.sendStatus(player, onlinePlayers, maxPlayers, version, bukkitVersion, motd, tps, uptime);
        return true;
    }

    private long getStartTime() {
        return java.lang.management.ManagementFactory.getRuntimeMXBean().getStartTime();
    }
}
