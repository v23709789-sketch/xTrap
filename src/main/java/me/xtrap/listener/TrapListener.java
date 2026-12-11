package me.xtrap.listener;

import me.xtrap.XTrap;
import me.xtrap.config.ConfigManager;
import me.xtrap.cooldown.CooldownManager;
import me.xtrap.util.ColorUtil;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;

public class TrapListener implements Listener {

    private final XTrap plugin;

    public TrapListener(XTrap plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;

        if (event.getAction() != Action.RIGHT_CLICK_AIR &&
                event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();

        if (item == null || item.getType() == Material.AIR) return;

        String trapType = getTrapTypeFromItem(item);
        if (trapType == null) return;

        event.setCancelled(true);

        CooldownManager cooldownManager = plugin.getTrapManager().getCooldownManager();

        if (cooldownManager.hasCooldown(player.getUniqueId(), trapType)) {
            long remainingCooldown = cooldownManager.getRemainingSeconds(player.getUniqueId(), trapType);
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("cooldown", String.valueOf(remainingCooldown));
            plugin.getMessages().sendMessage(player, "trap-cooldown", placeholders);
            return;
        }

        boolean success = plugin.getTrapManager().placeTrap(player, trapType);

        if (success) {
            item.setAmount(item.getAmount() - 1);

            ConfigManager configManager = plugin.getConfigManager();
            ConfigurationSection trapConfig = configManager.getTrapConfig(trapType);
            int cooldown = trapConfig.getInt("cooldown", 10);

            startItemCooldown(player, cooldown, trapType);
        }
    }

    private void startItemCooldown(Player player, int cooldownSeconds, String trapType) {
        new BukkitRunnable() {
            int ticks = 0;
            int totalTicks = cooldownSeconds * 20;

            @Override
            public void run() {
                if (ticks >= totalTicks) {
                    cancel();
                    return;
                }

                float progress = (float) ticks / totalTicks;

                for (ItemStack item : player.getInventory().getContents()) {
                    if (item == null || item.getType() == Material.AIR) continue;

                    String itemTrapType = getTrapTypeFromItem(item);
                    if (itemTrapType != null && itemTrapType.equals(trapType)) {
                        ItemMeta meta = item.getItemMeta();
                        if (meta instanceof Damageable damageable) {
                            int maxDurability = item.getType().getMaxDurability();

                            if (maxDurability > 0) {
                                int damage = (int) (maxDurability * progress);
                                damage = Math.max(0, Math.min(damage, maxDurability - 1));
                                damageable.setDamage(damage);
                            }

                            item.setItemMeta(meta);
                        }
                    }
                }

                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private String getTrapTypeFromItem(ItemStack item) {
        ConfigManager configManager = plugin.getConfigManager();

        for (String trapName : configManager.getTrapNames()) {
            ConfigurationSection trapConfig = configManager.getTrapConfig(trapName);
            if (trapConfig == null) continue;

            String materialName = trapConfig.getString("material", "NETHERITE_SCRAP");
            Material material = Material.getMaterial(materialName);

            if (item.getType() != material) continue;

            ItemMeta meta = item.getItemMeta();
            if (meta == null) continue;

            String displayName = trapConfig.getString("name", "");
            String itemDisplayName = meta.getDisplayName();

            if (ColorUtil.colorize(displayName).equals(itemDisplayName)) {
                return trapName;
            }
        }

        return null;
    }
}