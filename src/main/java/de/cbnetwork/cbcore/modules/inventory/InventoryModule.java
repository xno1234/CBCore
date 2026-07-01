package de.cbnetwork.cbcore.modules.inventory;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.api.Module;
import de.cbnetwork.cbcore.config.ConfigManager;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class InventoryModule implements Module, Listener {

    private static final String MODULE_NAME = "inventory";

    private final CBCore plugin;
    private final ConfigManager configManager;
    private final Map<UUID, UUID> invseeViews = new HashMap<>();
    private InventoryMessages messages;

    public InventoryModule(CBCore plugin, ConfigManager configManager, PlayerDataManager playerDataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    @Override
    public void enable() {
        configManager.loadConfig("modules/inventory/config.yml");
        var messagesConfig = configManager.loadConfig("modules/inventory/messages.yml");
        this.messages = new InventoryMessages(messagesConfig);

        var ecCmd = plugin.getCommand("ec");
        if (ecCmd != null) {
            ecCmd.setExecutor(new EnderChestCommand(messages));
        }

        var invseeCmd = plugin.getCommand("invsee");
        if (invseeCmd != null) {
            invseeCmd.setExecutor(new InvSeeCommand(messages, this));
        }

        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().registerEvents(this, plugin));
        plugin.getSLF4JLogger().info("Inventory module enabled");
    }

    @Override
    public void disable() {
        var ecCmd = plugin.getCommand("ec");
        if (ecCmd != null) {
            ecCmd.setExecutor(null);
        }
        var invseeCmd = plugin.getCommand("invsee");
        if (invseeCmd != null) {
            invseeCmd.setExecutor(null);
        }

        invseeViews.clear();
        HandlerList.unregisterAll(this);
        plugin.getSLF4JLogger().info("Inventory module disabled");
    }

    @Override
    public String getName() {
        return MODULE_NAME;
    }

    public void openInvSee(Player viewer, Player target, boolean admin) {
        Inventory inv = Bukkit.createInventory(null, 45, "§8Inventory of §6" + target.getName());

        for (int i = 0; i < 36; i++) {
            inv.setItem(i, target.getInventory().getItem(i));
        }
        inv.setItem(36, target.getInventory().getBoots());
        inv.setItem(37, target.getInventory().getLeggings());
        inv.setItem(38, target.getInventory().getChestplate());
        inv.setItem(39, target.getInventory().getHelmet());
        inv.setItem(40, target.getInventory().getItemInOffHand());

        invseeViews.put(viewer.getUniqueId(), target.getUniqueId());
        viewer.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player viewer)) return;
        UUID targetId = invseeViews.get(viewer.getUniqueId());
        if (targetId == null) return;

        event.setCancelled(!viewer.hasPermission("cbcore.invsee.admin"));

        if (!event.isCancelled() && event.getClickedInventory() != null
                && event.getClickedInventory().equals(event.getView().getTopInventory())) {
            Player target = Bukkit.getPlayer(targetId);
            if (target != null) {
                Bukkit.getScheduler().runTask(plugin, () -> syncToTarget(target, event.getView().getTopInventory()));
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player viewer)) return;
        UUID targetId = invseeViews.get(viewer.getUniqueId());
        if (targetId == null) return;

        event.setCancelled(!viewer.hasPermission("cbcore.invsee.admin"));

        if (!event.isCancelled()) {
            Player target = Bukkit.getPlayer(targetId);
            if (target != null) {
                Bukkit.getScheduler().runTask(plugin, () -> syncToTarget(target, event.getView().getTopInventory()));
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player viewer)) return;
        UUID targetId = invseeViews.remove(viewer.getUniqueId());
        if (targetId == null) return;

        Player target = Bukkit.getPlayer(targetId);
        if (target != null) {
            syncToTarget(target, event.getInventory());
        }
    }

    private void syncToTarget(Player target, Inventory inv) {
        for (int i = 0; i < 36; i++) {
            target.getInventory().setItem(i, inv.getItem(i));
        }
        target.getInventory().setBoots(inv.getItem(36));
        target.getInventory().setLeggings(inv.getItem(37));
        target.getInventory().setChestplate(inv.getItem(38));
        target.getInventory().setHelmet(inv.getItem(39));
        target.getInventory().setItemInOffHand(inv.getItem(40));
    }
}
