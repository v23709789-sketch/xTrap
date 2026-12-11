package me.xtrap.skin;

import me.xtrap.XTrap;
import me.xtrap.util.ColorUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import java.io.File;
import java.util.*;

public class SkinMenu implements Listener {

    private final XTrap plugin;
    private final Inventory inventory;
    private final Player player;
    private final FileConfiguration menuConfig;

    public SkinMenu(XTrap plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.menuConfig = loadMenuConfig();
        this.inventory = createInventory();
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    private FileConfiguration loadMenuConfig() {
        File menuFile = new File(plugin.getDataFolder(), "menu.yml");
        if (!menuFile.exists()) {
            plugin.saveResource("menu.yml", false);
        }
        return YamlConfiguration.loadConfiguration(menuFile);
    }

    private Component parseComponent(String text) {
        String colored = ColorUtil.colorize(text);
        Component component = LegacyComponentSerializer.legacySection().deserialize(colored);
        return component.decoration(TextDecoration.ITALIC, false);
    }

    private Inventory createInventory() {
        ConfigurationSection menuSection = menuConfig.getConfigurationSection("skins_menu");
        if (menuSection == null) {
            return Bukkit.createInventory(null, 45, Component.text("Скины"));
        }

        String title = menuSection.getString("title", "&8Скины");
        int size = menuSection.getInt("size", 45);

        Component titleComponent = parseComponent(title);

        Inventory inv = Bukkit.createInventory(null, size, titleComponent);

        ConfigurationSection items = menuSection.getConfigurationSection("items");
        if (items == null) return inv;

        for (String key : items.getKeys(false)) {
            ConfigurationSection itemSection = items.getConfigurationSection(key);
            if (itemSection == null) continue;

            if (key.startsWith("background")) {
                setBackgroundItems(inv, itemSection);
            } else if (key.equals("info_panel")) {
                setInfoPanel(inv, itemSection);
            } else if (key.equals("back")) {
                setBackButton(inv, itemSection);
            } else {
                setSkinItem(inv, key, itemSection);
            }
        }

        return inv;
    }

    private void setBackgroundItems(Inventory inv, ConfigurationSection section) {
        String materialName = section.getString("material", "BLACK_STAINED_GLASS_PANE");
        Material material = Material.getMaterial(materialName);
        if (material == null) material = Material.BLACK_STAINED_GLASS_PANE;

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String displayName = section.getString("display_name", " ");
            meta.displayName(parseComponent(displayName));
            item.setItemMeta(meta);
        }

        List<Integer> slots = section.getIntegerList("slots");
        for (int slot : slots) {
            if (slot >= 0 && slot < inv.getSize()) {
                inv.setItem(slot, item);
            }
        }
    }

    private void setInfoPanel(Inventory inv, ConfigurationSection section) {
        String materialName = section.getString("material", "BELL");
        Material material = Material.getMaterial(materialName);
        if (material == null) material = Material.BELL;

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        String displayName = section.getString("display_name", "&6Информация");
        meta.displayName(parseComponent(displayName));

        List<String> loreStrings = section.getStringList("lore");
        List<Component> lore = new ArrayList<>();
        for (String line : loreStrings) {
            lore.add(parseComponent(line));
        }
        meta.lore(lore);

        item.setItemMeta(meta);

        int slot = section.getInt("slot", 4);
        if (slot >= 0 && slot < inv.getSize()) {
            inv.setItem(slot, item);
        }
    }

    private void setBackButton(Inventory inv, ConfigurationSection section) {
        String materialName = section.getString("material", "ARROW");
        Material material = Material.getMaterial(materialName);
        if (material == null) material = Material.ARROW;

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        String displayName = section.getString("display_name", "&cВыход");
        meta.displayName(parseComponent(displayName));
        item.setItemMeta(meta);

        int slot = section.getInt("slot", 40);
        if (slot >= 0 && slot < inv.getSize()) {
            inv.setItem(slot, item);
        }
    }

    private void setSkinItem(Inventory inv, String skinId, ConfigurationSection section) {
        SkinData skin = plugin.getSkinManager().getSkin(skinId);
        if (skin == null) return;

        String materialName = section.getString("material", "PAPER");
        Material material = Material.getMaterial(materialName);
        if (material == null) material = Material.PAPER;

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        String displayName = section.getString("display_name", skin.getName());
        meta.displayName(parseComponent(displayName));

        if (section.contains("custom_model_data")) {
            meta.setCustomModelData(section.getInt("custom_model_data"));
        }

        int skinCount = plugin.getSkinManager().getSkinCount(player, skinId);
        String activeSkin = plugin.getSkinManager().getActiveSkin(player);

        List<String> loreStrings = section.getStringList("lore");
        List<Component> lore = new ArrayList<>();
        for (String line : loreStrings) {
            String formattedLine = line
                    .replace("%skin_count%", String.valueOf(skinCount))
                    .replace("%status%", getStatus(skinId, activeSkin, skinCount));
            lore.add(parseComponent(formattedLine));
        }
        meta.lore(lore);

        item.setItemMeta(meta);

        int slot = section.getInt("slot", 21);
        if (slot >= 0 && slot < inv.getSize()) {
            inv.setItem(slot, item);
        }
    }

    private String getStatus(String skinId, String activeSkin, int count) {
        if (activeSkin != null && activeSkin.equals(skinId)) {
            return "&a✓ АКТИВЕН";
        } else if (count > 0) {
            return "&e● ДОСТУПЕН";
        } else {
            return "&c✗ НЕТУ";
        }
    }

    public void open() {
        player.openInventory(inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!event.getInventory().equals(inventory)) return;
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player clicker)) return;

        int slot = event.getSlot();
        ConfigurationSection items = menuConfig.getConfigurationSection("skins_menu.items");
        if (items == null) return;

        for (String key : items.getKeys(false)) {
            if (key.startsWith("background") || key.equals("info_panel")) continue;

            ConfigurationSection itemSection = items.getConfigurationSection(key);
            if (itemSection == null) continue;

            if (key.equals("back") && itemSection.getInt("slot") == slot) {
                clicker.closeInventory();
                clicker.playSound(clicker.getLocation(), Sound.BLOCK_LEVER_CLICK, 1.0f, 1.0f);
                return;
            }

            if (itemSection.getInt("slot") == slot) {
                String skinId = itemSection.getString("skin_id", key);
                handleSkinClick(clicker, skinId);
                return;
            }
        }
    }

    private void handleSkinClick(Player player, String skinId) {
        int skinCount = plugin.getSkinManager().getSkinCount(player, skinId);
        String activeSkin = plugin.getSkinManager().getActiveSkin(player);

        if (skinCount <= 0 && (activeSkin == null || !activeSkin.equals(skinId))) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        if (activeSkin != null && activeSkin.equals(skinId)) {
            plugin.getSkinManager().setActiveSkin(player, null);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
        } else {
            plugin.getSkinManager().setActiveSkin(player, skinId);
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
        }

        updateInventory();
    }

    private void updateInventory() {
        inventory.clear();

        ConfigurationSection menuSection = menuConfig.getConfigurationSection("skins_menu");
        if (menuSection == null) return;

        ConfigurationSection items = menuSection.getConfigurationSection("items");
        if (items == null) return;

        for (String key : items.getKeys(false)) {
            ConfigurationSection itemSection = items.getConfigurationSection(key);
            if (itemSection == null) continue;

            if (key.startsWith("background")) {
                setBackgroundItems(inventory, itemSection);
            } else if (key.equals("info_panel")) {
                setInfoPanel(inventory, itemSection);
            } else if (key.equals("back")) {
                setBackButton(inventory, itemSection);
            } else {
                setSkinItem(inventory, key, itemSection);
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().equals(inventory)) {
            HandlerList.unregisterAll(this);
        }
    }
}