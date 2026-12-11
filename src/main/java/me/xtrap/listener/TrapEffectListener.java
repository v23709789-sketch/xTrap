package me.xtrap.listener;

import me.xtrap.XTrap;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TrapEffectListener implements Listener {

    public final XTrap plugin;
    private static final Map<UUID, Map<String, Long>> blockedUntil = new HashMap<>();

    public TrapEffectListener(XTrap plugin) {
        this.plugin = plugin;
    }

    public static void setBlocked(Player player, String blockType, int durationSec) {
        Map<String, Long> playerBlocks = blockedUntil.computeIfAbsent(
                player.getUniqueId(), k -> new HashMap<>());
        playerBlocks.put(blockType, System.currentTimeMillis() + (durationSec * 1000L));
    }

    public static boolean isBlocked(Player player, String blockType) {
        Map<String, Long> playerBlocks = blockedUntil.get(player.getUniqueId());
        if (playerBlocks == null) return false;

        Long blockEnd = playerBlocks.get(blockType);
        if (blockEnd == null) return false;

        if (System.currentTimeMillis() < blockEnd) {
            return true;
        }

        playerBlocks.remove(blockType);
        return false;
    }

    @EventHandler
    public void onChorusTeleport(PlayerTeleportEvent event) {
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.CHORUS_FRUIT) return;

        if (isBlocked(event.getPlayer(), "chorus_teleport")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEnderPearlUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();

        if (item.getType() != Material.ENDER_PEARL) return;

        if (isBlocked(player, "ender_pearl")) {
            event.setCancelled(true);
            player.updateInventory();
        }
    }
}