package de.cbnetwork.cbcore.modules.juwelen;

import de.cbnetwork.cbcore.CBCore;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class JuwelenShopManager {

    private final CBCore plugin;
    private final File shopFile;
    private YamlConfiguration shopConfig;
    private List<Category> categories;
    private List<ShopItem> items;

    public JuwelenShopManager(CBCore plugin) {
        this.plugin = plugin;
        this.shopFile = new File(plugin.getDataFolder(), "modules/juwelen/shop.yml");
        this.categories = new ArrayList<>();
        this.items = new ArrayList<>();
    }

    public void load() {
        if (!shopFile.exists()) {
            shopFile.getParentFile().mkdirs();
            shopConfig = new YamlConfiguration();
            save();
            return;
        }
        shopConfig = YamlConfiguration.loadConfiguration(shopFile);
        categories.clear();
        items.clear();

        for (String key : shopConfig.getKeys(false)) {
            int catId = Integer.parseInt(key);
            String name = shopConfig.getString(key + ".name", "Unbenannt");
            String prefix = shopConfig.getString(key + ".prefix", "&f");
            int slot = shopConfig.getInt(key + ".slot", 0);
            categories.add(new Category(catId, name, prefix, slot));

            var itemsSection = shopConfig.getConfigurationSection(key + ".items");
            if (itemsSection != null) {
                for (String itemKey : itemsSection.getKeys(false)) {
                    int itemId = Integer.parseInt(itemKey);
                    String itemName = itemsSection.getString(itemKey + ".name", "Unbenannt");
                    String itemPrefix = itemsSection.getString(itemKey + ".prefix", "&f");
                    double price = itemsSection.getDouble(itemKey + ".price", 0);
                    int itemSlot = itemsSection.getInt(itemKey + ".slot", 0);
                    ItemStack itemStack = itemsSection.getItemStack(itemKey + ".item");
                    if (itemStack == null) continue;
                    items.add(new ShopItem(itemId, catId, itemName, itemPrefix, price, itemSlot, itemStack));
                }
            }
        }
    }

    public void save() {
        shopConfig = new YamlConfiguration();
        for (Category cat : categories) {
            String path = String.valueOf(cat.id());
            shopConfig.set(path + ".name", cat.name());
            shopConfig.set(path + ".prefix", cat.prefix());
            shopConfig.set(path + ".slot", cat.slot());
        }
        for (ShopItem si : items) {
            String path = si.categoryId() + ".items." + si.id();
            shopConfig.set(path + ".name", si.name());
            shopConfig.set(path + ".prefix", si.prefix());
            shopConfig.set(path + ".price", si.price());
            shopConfig.set(path + ".slot", si.slot());
            shopConfig.set(path + ".item", si.itemStack());
        }
        try {
            shopConfig.save(shopFile);
        } catch (Exception e) {
            plugin.getSLF4JLogger().warn("Could not save shop.yml", e);
        }
    }

    private int nextCategoryId() {
        return categories.stream().mapToInt(Category::id).max().orElse(0) + 1;
    }

    private int nextItemId() {
        return items.stream().mapToInt(ShopItem::id).max().orElse(0) + 1;
    }

    public void createCategory(String name, String prefix, int slot) {
        int id = nextCategoryId();
        categories.add(new Category(id, name, prefix, slot));
        save();
    }

    public List<Category> getCategories() {
        return List.copyOf(categories);
    }

    public Optional<Category> getCategory(int id) {
        return categories.stream().filter(c -> c.id() == id).findFirst();
    }

    public void createItem(int categoryId, String name, String prefix, double price, int slot, ItemStack item) {
        int id = nextItemId();
        items.add(new ShopItem(id, categoryId, name, prefix, price, slot, item.clone()));
        save();
    }

    public List<ShopItem> getItems(int categoryId) {
        return items.stream().filter(i -> i.categoryId() == categoryId).toList();
    }

    public Optional<ShopItem> getItem(int id) {
        return items.stream().filter(i -> i.id() == id).findFirst();
    }

    public boolean isCategorySlotTaken(int slot) {
        return categories.stream().anyMatch(c -> c.slot() == slot);
    }

    public boolean isItemSlotTaken(int categoryId, int slot) {
        return items.stream().anyMatch(i -> i.categoryId() == categoryId && i.slot() == slot);
    }

    public record Category(int id, String name, String prefix, int slot) {}
    public record ShopItem(int id, int categoryId, String name, String prefix, double price, int slot, ItemStack itemStack) {}
}
