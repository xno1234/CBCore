package de.cbnetwork.cbcore.modules.gamemode;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.GameMode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public class GamemodeCommand implements CommandExecutor {

    private static final String PERM_PREFIX = "cbcore.gamemode";

    private final CBCore plugin;
    private final GamemodeMessages messages;
    private final Set<UUID> spyPlayers;

    public GamemodeCommand(CBCore plugin, GamemodeMessages messages, Set<UUID> spyPlayers) {
        this.plugin = plugin;
        this.messages = messages;
        this.spyPlayers = spyPlayers;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String labelLower = label.toLowerCase(Locale.ROOT);
        GameMode gamemode;
        int argOffset = 0;

        if (labelLower.equals("gamemode") || labelLower.equals("gm")) {
            if (args.length == 0) {
                return false;
            }
            gamemode = parseGameMode(args[0]);
            if (gamemode == null) {
                return false;
            }
            argOffset = 1;
        } else {
            gamemode = switch (labelLower) {
                case "gmc" -> GameMode.CREATIVE;
                case "gms" -> GameMode.SURVIVAL;
                case "gmsp" -> GameMode.SPECTATOR;
                case "gma" -> GameMode.ADVENTURE;
                default -> null;
            };
            if (gamemode == null) {
                return false;
            }
        }

        if (!sender.hasPermission(PERM_PREFIX + "." + gamemode.name().toLowerCase(Locale.ROOT))) {
            messages.send(sender, "no-permission");
            return true;
        }

        String[] remaining = Arrays.copyOfRange(args, argOffset, args.length);
        Player target;
        if (remaining.length > 0) {
            if (!sender.hasPermission(PERM_PREFIX + ".others")) {
                messages.send(sender, "no-permission-others");
                return true;
            }
            target = plugin.getServer().getPlayer(remaining[0]);
            if (target == null) {
                messages.send(sender, "player-not-found", "player", remaining[0]);
                return true;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            messages.send(sender, "console-usage", "label", label);
            return true;
        }

        target.setGameMode(gamemode);

        String modeName = messages.modeName(gamemode);
        String senderName = sender.getName();
        String targetName = target.getName();

        if (target.equals(sender)) {
            messages.send(sender, "mode-self", "mode", modeName);
        } else {
            messages.send(target, "mode-target", "mode", modeName, "sender", senderName);
            messages.send(sender, "mode-sender", "mode", modeName, "target", targetName);
        }

        for (UUID spyUuid : spyPlayers) {
            Player spy = plugin.getServer().getPlayer(spyUuid);
            if (spy != null && !spy.equals(sender) && !spy.equals(target)) {
                messages.send(spy, "spy-message",
                        "sender", senderName,
                        "target", targetName,
                        "mode", modeName);
            }
        }

        return true;
    }

    private GameMode parseGameMode(String input) {
        return switch (input.toLowerCase(Locale.ROOT)) {
            case "creative", "c", "1" -> GameMode.CREATIVE;
            case "survival", "s", "0" -> GameMode.SURVIVAL;
            case "adventure", "a", "2" -> GameMode.ADVENTURE;
            case "spectator", "sp", "3" -> GameMode.SPECTATOR;
            default -> null;
        };
    }
}
