package de.cbnetwork.cbcore.modules.juwelen;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class JuwelenShopGUI implements Listener {

    private static final int GUI_SIZE = 54;

    private final CBCore plugin;
    private final JuwelenShopManager shopManager;
    private final JuwelenManager juwelenManager;
    private final Map<UUID, String> guiModes = new HashMap<>();
    private final Map<UUID, PendingCreation> pendingCreations = new HashMap<>();

    public JuwelenShopGUI(CBCore plugin, JuwelenShopManager shopManager, JuwelenManager juwelenManager) {
        this.plugin = plugin;
        this.shopManager = shopManager;
        this.juwelenManager = juwelenManager;
    }

    public void openMainShop(Player player) {
        Inventory inv = Bukkit.createInventory(null, GUI_SIZE, ColorUtils.toComponent("&8&lJuwelen Shop"));
        for (JuwelenShopManager.Category cat : shopManager.getCategories()) {
            ItemStack item = new ItemStack(Material.PAPER);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(ColorUtils.legacy(cat.prefix() + " &r" + cat.name()));
            meta.setLore(List.of(ColorUtils.legacy("&7Klicke um die Kategorie zu öffnen")));
            item.setItemMeta(meta);
            if (cat.slot() >= 0 && cat.slot() < GUI_SIZE) {
                inv.setItem(cat.slot(), item);
            }
        }
        guiModes.put(player.getUniqueId(), "shop");
        player.openInventory(inv);
    }

    public void openCategoryItems(Player player, int categoryId) {
        var opt = shopManager.getCategory(categoryId);
        if (opt.isEmpty()) return;
        var cat = opt.get();

        Inventory inv = Bukkit.createInventory(null, GUI_SIZE,
                ColorUtils.toComponent("&8&l" + cat.prefix() + " &r" + cat.name()));

        for (JuwelenShopManager.ShopItem si : shopManager.getItems(categoryId)) {
            ItemStack display = si.itemStack().clone();
            ItemMeta meta = display.getItemMeta();
            List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
            lore.add("");
            lore.add(ColorUtils.legacy("&#AF5BFF✧ &7Preis: &#AF5BFF" + String.format("%,.0f", si.price()) + " &7Juwelen"));
            lore.add(ColorUtils.legacy("&7Klicke um zu kaufen"));
            meta.setLore(lore);
            meta.setDisplayName(ColorUtils.legacy(si.prefix() + " &r" + si.name()));
            display.setItemMeta(meta);

            if (si.slot() >= 0 && si.slot() < GUI_SIZE) {
                inv.setItem(si.slot(), display);
            }
        }

        ItemStack back = new ItemStack(Material.BARRIER);
        ItemMeta backMeta = back.getItemMeta();
        backMeta.setDisplayName(ColorUtils.legacy("&c&lZurück"));
        back.setItemMeta(backMeta);
        inv.setItem(49, back);

        guiModes.put(player.getUniqueId(), "items:" + categoryId);
        player.openInventory(inv);
    }

    public void openSlotSelection(Player player, PendingCreation pending) {
        boolean isCategory = pending.type.equals("category");
        List<JuwelenShopManager.Category> categories = shopManager.getCategories();
        List<JuwelenShopManager.ShopItem> items = isCategory ? List.of() : shopManager.getItems(pending.categoryId);

        Inventory inv = Bukkit.createInventory(null, GUI_SIZE,
                ColorUtils.toComponent(isCategory ? "&8&lSlot wählen (Kategorie)" : "&8&lSlot wählen (Item)"));

        for (int slot = 0; slot < GUI_SIZE; slot++) {
            boolean taken;
            String occupiedName;
            if (isCategory) {
                taken = shopManager.isCategorySlotTaken(slot);
                int s = slot;
                occupiedName = categories.stream()
                        .filter(c -> c.slot() == s)
                        .map(c -> c.prefix() + " " + c.name())
                        .findFirst().orElse("");
            } else {
                taken = shopManager.isItemSlotTaken(pending.categoryId, slot);
                int s = slot;
                occupiedName = items.stream()
                        .filter(i -> i.slot() == s)
                        .map(i -> i.prefix() + " " + i.name())
                        .findFirst().orElse("");
            }

            if (taken) {
                ItemStack icon = new ItemStack(Material.RED_STAINED_GLASS_PANE);
                ItemMeta meta = icon.getItemMeta();
                meta.setDisplayName(ColorUtils.legacy("&cBereits belegt"));
                meta.setLore(List.of(ColorUtils.legacy("&7" + occupiedName)));
                icon.setItemMeta(meta);
                inv.setItem(slot, icon);
            } else {
                ItemStack icon = new ItemStack(Material.LIME_STAINED_GLASS_PANE);
                ItemMeta meta = icon.getItemMeta();
                meta.setDisplayName(ColorUtils.legacy("&aSlot " + slot));
                meta.setLore(List.of(ColorUtils.legacy("&7Klicke um hier zu platzieren")));
                icon.setItemMeta(meta);
                inv.setItem(slot, icon);
            }
        }

        pendingCreations.put(player.getUniqueId(), pending);
        guiModes.put(player.getUniqueId(), isCategory ? "slot_category" : "slot_item");
        player.openInventory(inv);
    }

    public void openCategorySelection(Player player, PendingCreation pending) {
        Inventory inv = Bukkit.createInventory(null, GUI_SIZE,
                ColorUtils.toComponent("&8&lKategorie wählen"));

        for (JuwelenShopManager.Category cat : shopManager.getCategories()) {
            ItemStack item = new ItemStack(Material.CHEST);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(ColorUtils.legacy(cat.prefix() + " &r" + cat.name()));
            meta.setLore(List.of(ColorUtils.legacy("&7Klicke um das Item hier zuzuordnen")));
            item.setItemMeta(meta);
            if (cat.slot() >= 0 && cat.slot() < GUI_SIZE) {
                inv.setItem(cat.slot(), item);
            }
        }

        pendingCreations.put(player.getUniqueId(), pending);
        guiModes.put(player.getUniqueId(), "category_select");
        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String mode = guiModes.get(player.getUniqueId());
        if (mode == null) return;

        event.setCancelled(true);

        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        int slot = event.getSlot();
        if (slot < 0 || slot >= GUI_SIZE) return;

        if (mode.startsWith("items:")) {
            int categoryId = Integer.parseInt(mode.substring(6));
            handleItemsClick(player, categoryId, slot);
            return;
        }

        switch (mode) {
            case "shop" -> handleShopClick(player, slot);
            case "slot_category" -> handleSlotCategoryClick(player, slot);
            case "category_select" -> handleCategorySelectClick(player, slot);
            case "slot_item" -> handleSlotItemClick(player, slot);
        }
    }

    private void handleShopClick(Player player, int slot) {
        for (JuwelenShopManager.Category cat : shopManager.getCategories()) {
            if (cat.slot() == slot) {
                openCategoryItems(player, cat.id());
                return;
            }
        }
    }

    private void handleItemsClick(Player player, int categoryId, int slot) {
        if (slot == 49) {
            openMainShop(player);
            return;
        }
        for (JuwelenShopManager.ShopItem si : shopManager.getItems(categoryId)) {
            if (si.slot() == slot) {
                buyItem(player, si);
                return;
            }
        }
    }

    private void handleSlotCategoryClick(Player player, int slot) {
        PendingCreation pending = pendingCreations.get(player.getUniqueId());
        if (pending == null) return;

        if (shopManager.isCategorySlotTaken(slot)) {
            player.sendMessage(ColorUtils.legacy("&cDieser Slot ist bereits belegt!"));
            return;
        }
        shopManager.createCategory(pending.name, pending.prefix, slot);
        pendingCreations.remove(player.getUniqueId());
        guiModes.remove(player.getUniqueId());
        player.closeInventory();
        player.sendMessage(ColorUtils.legacy("&7Kategorie &f" + pending.name + " &7wurde auf Slot &f" + slot + " &7erstellt!"));
    }

    private void handleCategorySelectClick(Player player, int slot) {
        PendingCreation pending = pendingCreations.get(player.getUniqueId());
        if (pending == null) return;

        for (JuwelenShopManager.Category cat : shopManager.getCategories()) {
            if (cat.slot() == slot) {
                pending.categoryId = cat.id();
                openSlotSelection(player, pending);
                return;
            }
        }
        player.sendMessage(ColorUtils.legacy("&cUngültige Kategorie!"));
    }

    private void handleSlotItemClick(Player player, int slot) {
        PendingCreation pending = pendingCreations.get(player.getUniqueId());
        if (pending == null) return;

        if (shopManager.isItemSlotTaken(pending.categoryId, slot)) {
            player.sendMessage(ColorUtils.legacy("&cDieser Slot ist bereits belegt!"));
            return;
        }
        shopManager.createItem(pending.categoryId, pending.name, pending.prefix,
                pending.price, slot, pending.handItem);
        pendingCreations.remove(player.getUniqueId());
        guiModes.remove(player.getUniqueId());
        player.closeInventory();
        player.sendMessage(ColorUtils.legacy("&7Item &f" + pending.name + " &7wurde in der Kategorie auf Slot &f" + slot + " &7erstellt!"));
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        Player player = (Player) event.getPlayer();
        String mode = guiModes.remove(player.getUniqueId());
        if (mode != null && (mode.equals("slot_category") || mode.equals("category_select") || mode.equals("slot_item"))) {
            pendingCreations.remove(player.getUniqueId());
        }
    }

    private void buyItem(Player player, JuwelenShopManager.ShopItem si) {
        double balance = juwelenManager.getBalance(player.getUniqueId());
        if (balance < si.price()) {
            player.sendMessage(ColorUtils.legacy("&cDu hast nicht genügend Juwelen! (&7Benötigt: &c"
                    + String.format("%,.0f", si.price()) + "&7, Besitzt: &c" + String.format("%,.0f", balance) + "&7)"));
            player.closeInventory();
            return;
        }

        if (si.itemStack() == null) {
            player.sendMessage(ColorUtils.legacy("&cDieses Item ist fehlerhaft und kann nicht gekauft werden."));
            return;
        }

        juwelenManager.withdraw(player.getUniqueId(), si.price());
        var leftover = player.getInventory().addItem(si.itemStack().clone());
        if (!leftover.isEmpty()) {
            var world = player.getWorld();
            for (var drop : leftover.values()) {
                world.dropItemNaturally(player.getLocation(), drop);
            }
        }
        player.sendMessage(ColorUtils.legacy("&7Du hast &f" + si.name() + " &7für &f"
                + String.format("%,.0f", si.price()) + " &7Juwelen gekauft!"));
    }

    public static class PendingCreation {
        public final String type;
        public final String name;
        public final String prefix;
        public final double price;
        public final ItemStack handItem;
        public int categoryId = -1;

        public PendingCreation(String name, String prefix) {
            this.type = "category";
            this.name = name;
            this.prefix = prefix;
            this.price = 0;
            this.handItem = null;
        }

        public PendingCreation(String name, String prefix, double price, ItemStack handItem) {
            this.type = "item";
            this.name = name;
            this.prefix = prefix;
            this.price = price;
            this.handItem = handItem;
        }
    }
}
