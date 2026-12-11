package me.xtrap.skin;

import me.xtrap.XTrap;
import me.xtrap.skin.database.SkinDatabase;
import me.xtrap.util.ColorUtil;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import java.io.File;
import java.util.*;

public class SkinManager {

    private final XTrap plugin;
    private final SkinDatabase database;
    public FileConfiguration skinsConfig;
    private final Map<String, SkinData> skins;

    public SkinManager(XTrap plugin) {
        this.plugin = plugin;
        this.database = new SkinDatabase(plugin);
        this.skins = new HashMap<>();
        loadSkins();
    }

    private void loadSkins() {
        File skinsFile = new File(plugin.getDataFolder(), "skins.yml");
        if (!skinsFile.exists()) {
            plugin.saveResource("skins.yml", false);
        }

        skinsConfig = YamlConfiguration.loadConfiguration(skinsFile);
        ConfigurationSection skinsSection = skinsConfig.getConfigurationSection("");

        if (skinsSection != null) {
            for (String key : skinsSection.getKeys(false)) {
                ConfigurationSection skinSection = skinsConfig.getConfigurationSection(key);
                if (skinSection != null) {
                    skins.put(key, new SkinData(key, skinSection));
                }
            }
        }
    }

    public SkinData getSkin(String skinId) {
        return skins.get(skinId);
    }

    public Set<String> getSkinIds() {
        return skins.keySet();
    }

    public String getActiveSkin(Player player) {
        return database.getActiveSkin(player.getUniqueId());
    }

    public void setActiveSkin(Player player, String skinId) {
        database.setActiveSkin(player.getUniqueId(), skinId);
    }

    public int getSkinCount(Player player, String skinId) {
        return database.getSkinCount(player.getUniqueId(), skinId);
    }

    public void addSkinCount(Player player, String skinId, int amount) {
        database.addSkinCount(player.getUniqueId(), skinId, amount);
    }

    public void removeSkinCount(Player player, String skinId, int amount) {
        database.removeSkinCount(player.getUniqueId(), skinId, amount);
    }

    public ItemStack createSkinItem(String skinId, int amount) {
        SkinData skin = getSkin(skinId);
        if (skin == null || skin.getItemSkin() == null) return null;

        ConfigurationSection itemConfig = skin.getItemSkin();
        String materialName = itemConfig.getString("material", "PAPER");
        Material material = Material.getMaterial(materialName);
        if (material == null) material = Material.PAPER;

        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        String displayName = itemConfig.getString("name", skin.getName());
        meta.setDisplayName(ColorUtil.colorize(displayName));

        List<String> lore = itemConfig.getStringList("lore");
        List<String> coloredLore = new ArrayList<>();
        for (String line : lore) {
            coloredLore.add(ColorUtil.colorize(line));
        }
        meta.setLore(coloredLore);

        if (itemConfig.contains("custom_model_data")) {
            meta.setCustomModelData(itemConfig.getInt("custom_model_data"));
        }

        if (itemConfig.getBoolean("enchanted", false)) {
            meta.addEnchant(org.bukkit.enchantments.Enchantment.DURABILITY, 1, true);
        }

        if (itemConfig.getBoolean("hide_enchants", true)) {
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }

        if (itemConfig.getBoolean("hide_attributes", true)) {
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        }

        item.setItemMeta(meta);
        return item;
    }

    public void reload() {
        skins.clear();
        loadSkins();
    }

    public void close() {
        database.close();
    }
}