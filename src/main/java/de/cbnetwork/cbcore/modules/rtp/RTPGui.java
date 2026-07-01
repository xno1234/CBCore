package de.cbnetwork.cbcore.modules.rtp;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class RTPGui implements Listener {

    private static final int OVERWORLD_SLOT = 11;
    private static final int NETHER_SLOT = 13;
    private static final int END_SLOT = 15;

    private final CBCore plugin;
    private final RTPMessages messages;
    private final RTPModule rtpModule;
    private final ConfigManager configManager;
    private final Set<UUID> openPlayers = new HashSet<>();

    public RTPGui(CBCore plugin, RTPMessages messages, RTPModule rtpModule, ConfigManager configManager) {
        this.plugin = plugin;
        this.messages = messages;
        this.rtpModule = rtpModule;
        this.configManager = configManager;
    }

    public void open(Player player) {
        player.closeInventory();
        Bukkit.getScheduler().runTask(plugin, () -> {
            openPlayers.add(player.getUniqueId());
            player.openInventory(buildInventory(player));
        });
    }

    private Inventory buildInventory(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27,
                ColorUtils.toComponent(messages.get("gui-title")).decoration(TextDecoration.ITALIC, false));

        var moduleConfig = configManager.getConfig("modules/rtp/config.yml");

        for (int i = 0; i < 27; i++) {
            ItemStack bg = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
            ItemMeta bgMeta = bg.getItemMeta();
            bgMeta.displayName(Component.empty().decoration(TextDecoration.ITALIC, false));
            bg.setItemMeta(bgMeta);
            inv.setItem(i, bg);
        }

        World overworld = Bukkit.getWorld(rtpModule.getOverworldName());
        World nether = Bukkit.getWorld(rtpModule.getNetherName());
        World end = Bukkit.getWorld(rtpModule.getEndName());

        setWorldItem(inv, OVERWORLD_SLOT, player, overworld, Material.GRASS_BLOCK, "Oberwelt", rtpModule.getOverworldName(), moduleConfig);
        setWorldItem(inv, NETHER_SLOT, player, nether, Material.NETHERRACK, "Nether", rtpModule.getNetherName(), moduleConfig);
        setWorldItem(inv, END_SLOT, player, end, Material.END_STONE, "End", rtpModule.getEndName(), moduleConfig);

        return inv;
    }

    private void setWorldItem(Inventory inv, int slot, Player player, World world, Material material, String displayName, String worldName,
                               org.bukkit.configuration.file.FileConfiguration moduleConfig) {
        if (world == null) {
            ItemStack item = new ItemStack(Material.BARRIER);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(ColorUtils.toComponent("&r&c&lKeine Welt").decoration(TextDecoration.ITALIC, false));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty().decoration(TextDecoration.ITALIC, false));
            lore.add(ColorUtils.toComponent("&r&7Diese Dimension existiert nicht auf diesem Server.").decoration(TextDecoration.ITALIC, false));
            meta.lore(lore);
            item.setItemMeta(meta);
            inv.setItem(slot, item);
            return;
        }

        boolean disabled = rtpModule.isWorldDisabled(worldName);
        boolean isCurrentWorld = player.getWorld().equals(world);

        ItemStack item;
        if (disabled) {
            item = new ItemStack(Material.RED_STAINED_GLASS_PANE);
        } else if (isCurrentWorld) {
            item = new ItemStack(Material.LIME_STAINED_GLASS_PANE);
        } else {
            item = new ItemStack(material);
        }

        ItemMeta meta = item.getItemMeta();
        meta.displayName(ColorUtils.toComponent("&r&#36B577&l" + displayName).decoration(TextDecoration.ITALIC, false));

        String worldPath = "world-settings." + worldName;
        int minRadius = moduleConfig != null && moduleConfig.isSet(worldPath + ".min-radius")
                ? moduleConfig.getInt(worldPath + ".min-radius")
                : (moduleConfig != null ? moduleConfig.getInt("min-radius", 500) : 500);
        int maxRadius = moduleConfig != null && moduleConfig.isSet(worldPath + ".max-radius")
                ? moduleConfig.getInt(worldPath + ".max-radius")
                : (moduleConfig != null ? moduleConfig.getInt("max-radius", 10000) : 10000);

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty().decoration(TextDecoration.ITALIC, false));
        if (disabled) {
            lore.add(ColorUtils.toComponent("&r&c" + messages.get("gui-disabled-lore")).decoration(TextDecoration.ITALIC, false));
        } else {
            lore.add(ColorUtils.toComponent("&r&a" + messages.get("gui-teleport")).decoration(TextDecoration.ITALIC, false));
        }
        if (isCurrentWorld) {
            lore.add(ColorUtils.toComponent("&r&7" + messages.get("gui-you-are-here")).decoration(TextDecoration.ITALIC, false));
        }
        lore.add(ColorUtils.toComponent("&r&7" + messages.get("gui-radius",
                "min", String.valueOf(minRadius), "max", String.valueOf(maxRadius))).decoration(TextDecoration.ITALIC, false));

        meta.lore(lore);
        item.setItemMeta(meta);
        inv.setItem(slot, item);
    }

    private World getWorldBySlot(int slot) {
        return switch (slot) {
            case OVERWORLD_SLOT -> Bukkit.getWorld(rtpModule.getOverworldName());
            case NETHER_SLOT -> Bukkit.getWorld(rtpModule.getNetherName());
            case END_SLOT -> Bukkit.getWorld(rtpModule.getEndName());
            default -> null;
        };
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!openPlayers.contains(player.getUniqueId())) return;

        event.setCancelled(true);

        int slot = event.getSlot();
        World world = getWorldBySlot(slot);
        if (world == null) return;

        if (rtpModule.isWorldDisabled(world.getName())) {
            messages.send(player, "disabled-world");
            return;
        }

        if (rtpModule.isOnCooldown(player.getUniqueId())) {
            int remaining = rtpModule.getRemainingCooldown(player.getUniqueId());
            messages.send(player, "cooldown", "time", String.valueOf(remaining));
            player.closeInventory();
            return;
        }

        messages.send(player, "searching");
        player.closeInventory();
        rtpModule.findSafeLocationAsync(world).thenAccept(loc -> {
            if (loc == null) {
                messages.send(player, "no-safe-location");
                return;
            }
            rtpModule.setCooldown(player.getUniqueId());
            player.teleport(loc);
            messages.send(player, "teleported", "world", rtpModule.getDisplayName(world.getName()));
        });
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            openPlayers.remove(player.getUniqueId());
        }
    }
}
