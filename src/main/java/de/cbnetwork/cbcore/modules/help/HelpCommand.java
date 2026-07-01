package de.cbnetwork.cbcore.modules.help;

import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;

import java.util.List;

public class HelpCommand implements CommandExecutor {

    private final HelpMessages messages;
    private final String title;
    private final String author;
    private final List<String> pages;

    public HelpCommand(HelpMessages messages, String title, String author, List<String> pages) {
        this.messages = messages;
        this.title = title;
        this.author = author;
        this.pages = pages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "no-console");
            return true;
        }

        if (!player.hasPermission("cbcore.help")) {
            messages.send(sender, "no-permission");
            return true;
        }

        player.openBook(buildBook());
        return true;
    }

    public ItemStack buildBook() {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();

        meta.setTitle(ColorUtils.legacy(title));
        meta.setAuthor(ColorUtils.legacy(author));

        for (String page : pages) {
            meta.addPage(ColorUtils.legacy(page));
        }

        book.setItemMeta(meta);
        return book;
    }
}
