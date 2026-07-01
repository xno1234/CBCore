package de.cbnetwork.cbcore.modules.weather;

import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

public class WeatherCommand implements CommandExecutor {

    private static final Map<String, String> COMMAND_MESSAGE_KEYS = Map.of(
            "day", "day",
            "night", "night",
            "noon", "noon",
            "midnight", "midnight",
            "sun", "weather-clear",
            "rain", "weather-rain",
            "storm", "weather-storm"
    );

    private static final String PERMISSION_BASE = "cbcore.weather";

    private final WeatherMessages messages;

    public WeatherCommand(WeatherMessages messages) {
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "console-usage");
            return true;
        }

        String commandName = command.getName().toLowerCase();

        if (!player.hasPermission(PERMISSION_BASE + "." + commandName)) {
            messages.send(player, "no-permission");
            return true;
        }

        World world = player.getWorld();

        switch (commandName) {
            case "day" -> world.setTime(1000);
            case "night" -> world.setTime(13000);
            case "noon" -> world.setTime(6000);
            case "midnight" -> world.setTime(18000);
            case "sun" -> {
                world.setStorm(false);
                world.setThundering(false);
            }
            case "rain" -> {
                world.setStorm(true);
                world.setThundering(false);
            }
            case "storm" -> {
                world.setStorm(true);
                world.setThundering(true);
            }
            default -> {
                return false;
            }
        }

        String messageKey = COMMAND_MESSAGE_KEYS.get(commandName);
        if (messageKey != null) {
            messages.send(player, messageKey);
        }

        return true;
    }
}
