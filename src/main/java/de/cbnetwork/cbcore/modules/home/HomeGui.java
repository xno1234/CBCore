package de.cbnetwork.cbcore.modules.home;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

public class HomeGui implements Listener {

    private static final int HOMES_PER_PAGE = 18;

    private final CBCore plugin;
    private final HomeMessages messages;
    private final HomeModule homeModule;
    private final NamespacedKey homeNameKey;
    private final Map<UUID, Integer> playerPages = new HashMap<>();
    private final Set<UUID> namingPlayers = new HashSet<>();

    public HomeGui(CBCore plugin, HomeMessages messages, HomeModule homeModule) {
        this.plugin = plugin;
        this.messages = messages;
        this.homeModule = homeModule;
        this.homeNameKey = new NamespacedKey(plugin, "home_name");
    }

    public void open(Player player) {
        playerPages.put(player.getUniqueId(), 1);
        player.closeInventory();
        Bukkit.getScheduler().runTask(plugin, () -> player.openInventory(buildInventory(player)));
    }

    private Inventory buildInventory(Player player) {
        UUID playerId = player.getUniqueId();
        int page = playerPages.getOrDefault(playerId, 1);
        List<String> homeNames = new ArrayList<>(homeModule.getHomeNames(playerId));
        int totalPages = Math.max(1, (int) Math.ceil((double) homeNames.size() / HOMES_PER_PAGE));
        page = Math.min(page, totalPages);
        playerPages.put(playerId, page);

        int fromIndex = (page - 1) * HOMES_PER_PAGE;
        int toIndex = Math.min(fromIndex + HOMES_PER_PAGE, homeNames.size());
        List<String> pageHomes = homeNames.subList(fromIndex, toIndex);

        String title = "&8├ &#36B577&lHomes &8» &7Seite " + page + "/" + totalPages;
        Inventory inv = Bukkit.createInventory(null, 27, ColorUtils.toComponent(title));

        int slot = 0;
        for (String homeName : pageHomes) {
            if (slot >= 18) break;
            Location loc = homeModule.getHome(playerId, homeName);
            ItemStack item = new ItemStack(Material.LIGHT_BLUE_BED);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(ColorUtils.toComponent("&r&#36B577&l" + homeName));

            List<Component> lore = new ArrayList<>();
            if (loc != null && loc.getWorld() != null) {
                lore.add(ColorUtils.toComponent("&r&7Welt: &#36B577" + loc.getWorld().getName()));
                lore.add(ColorUtils.toComponent("&r&7X: &#36B577" + loc.getBlockX()
                        + " &r&7Y: &#36B577" + loc.getBlockY()
                        + " &r&7Z: &#36B577" + loc.getBlockZ()));
            }
            lore.add(Component.empty());
            lore.add(ColorUtils.toComponent("&r&#36B577&lLinksklick &7\u2192 Teleportieren"));
            lore.add(ColorUtils.toComponent("&r&#36B577&lRechtsklick &7\u2192 L\u00f6schen"));
            meta.lore(lore);

            meta.getPersistentDataContainer().set(homeNameKey, PersistentDataType.STRING, homeName);
            item.setItemMeta(meta);
            inv.setItem(slot++, item);
        }

        for (int i = 18; i < 27; i++) {
            inv.setItem(i, makePlaceholder());
        }

        if (totalPages > 1 && page > 1) {
            ItemStack prev = new ItemStack(Material.ARROW);
            ItemMeta prevMeta = prev.getItemMeta();
            prevMeta.displayName(ColorUtils.toComponent("&r&#36B577&l\u25c0 Vorherige Seite"));
            prev.setItemMeta(prevMeta);
            inv.setItem(18, prev);
        }

        if (totalPages > 1 && page < totalPages) {
            ItemStack next = new ItemStack(Material.ARROW);
            ItemMeta nextMeta = next.getItemMeta();
            nextMeta.displayName(ColorUtils.toComponent("&r&#36B577&lN\u00e4chste Seite \u25b6"));
            next.setItemMeta(nextMeta);
            inv.setItem(24, next);
        }

        {
            ItemStack setHome = new ItemStack(Material.ANVIL);
            ItemMeta setMeta = setHome.getItemMeta();
            setMeta.displayName(ColorUtils.toComponent("&r&#36B577&l\u2692 Home setzen"));
            List<Component> setLore = new ArrayList<>();
            setLore.add(ColorUtils.toComponent("&r&7Setze ein neues Home an"));
            setLore.add(ColorUtils.toComponent("&r&7deiner aktuellen Position."));
            if (homeModule.getHomeCount(playerId) >= homeModule.getMaxHomes()) {
                setLore.add(Component.empty());
                setLore.add(ColorUtils.toComponent("&r&c&l\u2718 Limit erreicht (" + homeModule.getMaxHomes() + ")"));
            }
            setMeta.lore(setLore);
            setHome.setItemMeta(setMeta);
            inv.setItem(20, setHome);
        }

        {
            ItemStack close = new ItemStack(Material.BARRIER);
            ItemMeta closeMeta = close.getItemMeta();
            closeMeta.displayName(ColorUtils.toComponent("&r&c&l\u2715 Schlie\u00dfen"));
            close.setItemMeta(closeMeta);
            inv.setItem(22, close);
        }

        return inv;
    }

    private ItemStack makePlaceholder() {
        ItemStack item = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.empty());
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!playerPages.containsKey(player.getUniqueId())) return;

        event.setCancelled(true);

        if (event.getCurrentItem() == null || !event.getCurrentItem().hasItemMeta()) return;

        ItemStack clicked = event.getCurrentItem();
        ItemMeta meta = clicked.getItemMeta();

        if (meta == null || meta.displayName() == null) return;

        Material type = clicked.getType();

        if (type == Material.LIGHT_BLUE_BED) {
            String homeName = meta.getPersistentDataContainer().get(homeNameKey, PersistentDataType.STRING);
            if (homeName == null || homeName.isEmpty()) return;

            if (event.isRightClick()) {
                handleDelete(player, homeName);
            } else {
                handleTeleport(player, homeName);
            }
            return;
        }

        String displayName = LegacyComponentSerializer.legacySection().serialize(meta.displayName());

        if (type == Material.ANVIL) {
            handleSetHomeClick(player);
        } else if (type == Material.BARRIER) {
            player.closeInventory();
        } else if (type == Material.ARROW) {
            int page = playerPages.getOrDefault(player.getUniqueId(), 1);
            if (displayName.contains("Vorherige")) {
                playerPages.put(player.getUniqueId(), page - 1);
            } else if (displayName.contains("N\u00e4chste")) {
                playerPages.put(player.getUniqueId(), page + 1);
            }
            player.closeInventory();
            Bukkit.getScheduler().runTask(plugin, () -> player.openInventory(buildInventory(player)));
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            playerPages.remove(player.getUniqueId());
        }
    }

    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (!namingPlayers.remove(player.getUniqueId())) return;

        event.setCancelled(true);
        String name = event.getMessage().strip();

        if (name.equalsIgnoreCase("cancel") || name.equalsIgnoreCase("abbrechen")) {
            messages.send(player, "gui-name-cancelled");
            return;
        }

        if (homeModule.homeExists(player.getUniqueId(), name)) {
            messages.send(player, "gui-name-exists", "home", name);
            namingPlayers.add(player.getUniqueId());
            messages.send(player, "gui-name-prompt");
            return;
        }

        if (homeModule.getHomeCount(player.getUniqueId()) >= homeModule.getMaxHomes()) {
            messages.send(player, "max-homes", "max", String.valueOf(homeModule.getMaxHomes()));
            return;
        }

        Bukkit.getScheduler().runTask(plugin, () -> {
            homeModule.setHome(player.getUniqueId(), name, player.getLocation());
            messages.send(player, "gui-set", "home", name);
        });
    }

    private void handleTeleport(Player player, String homeName) {
        Location loc = homeModule.getHome(player.getUniqueId(), homeName);
        if (loc == null) {
            messages.send(player, "not-found", "home", homeName);
            return;
        }
        player.teleport(loc);
        messages.send(player, "teleported", "home", homeName);
        player.closeInventory();
    }

    private void handleDelete(Player player, String homeName) {
        homeModule.removeHome(player.getUniqueId(), homeName);
        messages.send(player, "gui-delete", "home", homeName);
        player.closeInventory();
        if (homeModule.getHomeCount(player.getUniqueId()) > 0) {
            Bukkit.getScheduler().runTask(plugin, () -> player.openInventory(buildInventory(player)));
        }
    }

    private void handleSetHomeClick(Player player) {
        if (homeModule.getHomeCount(player.getUniqueId()) >= homeModule.getMaxHomes()) {
            messages.send(player, "max-homes", "max", String.valueOf(homeModule.getMaxHomes()));
            return;
        }
        player.closeInventory();
        namingPlayers.add(player.getUniqueId());
        messages.send(player, "gui-name-prompt");
    }
}
