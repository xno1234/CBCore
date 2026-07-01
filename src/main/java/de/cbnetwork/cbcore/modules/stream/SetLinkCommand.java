package de.cbnetwork.cbcore.modules.stream;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SetLinkCommand implements CommandExecutor {

    private static final String PERM = "cbcore.stream";

    private final StreamModule module;
    private final StreamMessages messages;

    public SetLinkCommand(StreamModule module, StreamMessages messages) {
        this.module = module;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            messages.send(sender, "console-usage");
            return true;
        }

        if (!sender.hasPermission(PERM)) {
            messages.send(sender, "no-permission");
            return true;
        }

        if (!module.isStreamer(sender.getName())) {
            messages.send(sender, "not-a-streamer");
            return true;
        }

        if (args.length == 0) {
            String current = module.getLink(sender.getName());
            if (current != null) {
                messages.send(sender, "current-link", "link", current);
            } else {
                messages.send(sender, "usage-setlink");
            }
            return true;
        }

        String url = args[0];
        String platform = module.detectPlatform(url);
        if (platform == null) {
            messages.send(sender, "invalid-link");
            return true;
        }

        module.setLink(sender.getName(), url);
        messages.send(sender, "link-set", "platform", messages.getRaw("platforms." + platform + ".display"));
        return true;
    }
}
