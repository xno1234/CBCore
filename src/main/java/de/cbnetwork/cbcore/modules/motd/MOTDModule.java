package de.cbnetwork.cbcore.modules.motd;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import de.cbnetwork.cbcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerListPingEvent;

import java.util.Arrays;
import java.util.List;

public class MOTDModule implements Module, Listener {

    private static final String MODULE_NAME = "motd";
    private static final int SPACE_WIDTH = 5;

    private static final int[] CHAR_WIDTH = new int[128];

    static {
        Arrays.fill(CHAR_WIDTH, 7);
        CHAR_WIDTH[' '] = 5;
        CHAR_WIDTH['!'] = 3;
        CHAR_WIDTH['"'] = 6;
        CHAR_WIDTH['\''] = 4;
        CHAR_WIDTH['('] = 6;
        CHAR_WIDTH[')'] = 6;
        CHAR_WIDTH['*'] = 5;
        CHAR_WIDTH[','] = 3;
        CHAR_WIDTH['-'] = 7;
        CHAR_WIDTH['.'] = 3;
        CHAR_WIDTH['/'] = 7;
        CHAR_WIDTH[':'] = 3;
        CHAR_WIDTH[';'] = 3;
        CHAR_WIDTH['<'] = 6;
        CHAR_WIDTH['>'] = 6;
        CHAR_WIDTH['?'] = 7;
        CHAR_WIDTH['@'] = 8;
        CHAR_WIDTH['I'] = 5;
        CHAR_WIDTH['['] = 5;
        CHAR_WIDTH[']'] = 5;
        CHAR_WIDTH['`'] = 4;
        CHAR_WIDTH['f'] = 6;
        CHAR_WIDTH['i'] = 3;
        CHAR_WIDTH['j'] = 6;
        CHAR_WIDTH['k'] = 6;
        CHAR_WIDTH['l'] = 4;
        CHAR_WIDTH['t'] = 5;
        CHAR_WIDTH['{'] = 6;
        CHAR_WIDTH['|'] = 3;
        CHAR_WIDTH['}'] = 6;
        CHAR_WIDTH['~'] = 8;
    }

    private final CBCore plugin;
    private final ConfigManager configManager;
    private MOTDMessages messages;
    private List<String> motdLines;
    private int centerWidth;

    public MOTDModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        var moduleConfig = configManager.loadConfig("modules/motd/config.yml");
        this.motdLines = moduleConfig.getStringList("lines");
        this.centerWidth = moduleConfig.getInt("center-width", 265);

        var messagesConfig = configManager.loadConfig("modules/motd/messages.yml");
        this.messages = new MOTDMessages(messagesConfig);

        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().registerEvents(this, plugin));

        var log = plugin.getSLF4JLogger();
        log.info("MOTD module enabled (center-width: {})", centerWidth);
        for (int i = 0; i < motdLines.size(); i++) {
            log.info("  Line {}: width={}px text=\"{}\"",
                     i + 1, calcWidth(motdLines.get(i)),
                     ColorUtils.stripColors(motdLines.get(i)));
        }
    }

    @Override
    public void disable() {
        HandlerList.unregisterAll(this);
        plugin.getSLF4JLogger().info("MOTD module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    @EventHandler
    public void onServerListPing(ServerListPingEvent event) {
        if (motdLines == null || motdLines.isEmpty()) return;

        try {
            Component motd = Component.empty();
            double center = -1;

            for (int i = 0; i < motdLines.size(); i++) {
                if (i > 0) {
                    motd = motd.append(Component.newline());
                }

                String text = motdLines.get(i);
                int width = calcWidth(text);

                int s;
                if (i == 0) {
                    s = Math.max(0, (centerWidth - width) / (SPACE_WIDTH * 2));
                    double textStart = s * SPACE_WIDTH;
                    center = textStart + width / 2.0;
                } else {
                    double idealStart = Math.max(0, center - width / 2.0);
                    s = (int) Math.round(idealStart / SPACE_WIDTH);
                }

                motd = motd.append(Component.text(" ".repeat(s)))
                           .append(ColorUtils.toComponent(text));
            }
            event.motd(motd);
        } catch (Exception e) {
            plugin.getSLF4JLogger().error("Failed to set MOTD", e);
        }
    }

    private int calcWidth(String text) {
        boolean bold = text.contains("&l") || text.contains("§l");
        String stripped = ColorUtils.stripColors(text);
        int width = 0;
        for (char c : stripped.toCharArray()) {
            int w = c < 128 ? CHAR_WIDTH[c] : 6;
            if (bold && c != ' ') {
                w++;
            }
            width += w;
        }
        return width;
    }
}
