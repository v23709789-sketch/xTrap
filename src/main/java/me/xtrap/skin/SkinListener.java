package me.xtrap.skin;

import me.xtrap.XTrap;
import me.xtrap.util.ColorUtil;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.Map;

public class SkinListener implements Listener {

    private final XTrap plugin;

    public SkinListener(XTrap plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onSkinItemUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();

        if (item == null || item.getType() == Material.AIR) return;

        String skinId = getSkinIdFromItem(item);
        if (skinId == null) return;

        event.setCancelled(true);

        SkinData skin = plugin.getSkinManager().getSkin(skinId);
        if (skin == null) return;

        if (player.isSneaking()) {
            int itemAmount = item.getAmount();
            plugin.getSkinManager().addSkinCount(player, skinId, itemAmount);
            player.getInventory().setItemInMainHand(null);

            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);

            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("amount", String.valueOf(itemAmount));
            placeholders.put("skin_name", skin.getColoredName());
            plugin.getMessages().sendMessage(player, "skin-received", placeholders);
        } else {
            item.setAmount(item.getAmount() - 1);
            plugin.getSkinManager().addSkinCount(player, skinId, 1);

            String activeSkin = plugin.getSkinManager().getActiveSkin(player);
            if (activeSkin != null && activeSkin.equals(skinId)) {
                plugin.getMessages().sendMessage(player, "skin-already-active");
            } else {
                plugin.getSkinManager().setActiveSkin(player, skinId);

                Map<String, String> placeholders = new HashMap<>();
                placeholders.put("skin_name", skin.getColoredName());
                plugin.getMessages().sendMessage(player, "skin-activated", placeholders);
            }

            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
        }
    }

    private String getSkinIdFromItem(ItemStack item) {
        for (String skinId : plugin.getSkinManager().getSkinIds()) {
            SkinData skin = plugin.getSkinManager().getSkin(skinId);
            if (skin == null || skin.getItemSkin() == null) continue;

            ConfigurationSection itemConfig = skin.getItemSkin();
            String materialName = itemConfig.getString("material", "PAPER");
            Material material = Material.getMaterial(materialName);

            if (item.getType() != material) continue;

            ItemMeta meta = item.getItemMeta();
            if (meta == null) continue;

            if (itemConfig.contains("custom_model_data")) {
                if (!meta.hasCustomModelData()) continue;
                if (meta.getCustomModelData() != itemConfig.getInt("custom_model_data")) continue;
            }

            String expectedName = ColorUtil.colorize(itemConfig.getString("name", ""));
            if (meta.hasDisplayName() && meta.getDisplayName().equals(expectedName)) {
                return skinId;
            }
        }
        return null;
    }
}