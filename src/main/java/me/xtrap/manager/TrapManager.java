package me.xtrap.manager;

import me.xtrap.XTrap;
import me.xtrap.config.ConfigManager;
import me.xtrap.config.Messages;
import me.xtrap.cooldown.CooldownManager;
import me.xtrap.model.TrapData;
import me.xtrap.region.TrapRegionManager;
import me.xtrap.schematic.SchematicPaster;
import me.xtrap.skin.SkinData;
import me.xtrap.skin.ParticleManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class TrapManager {

    private final XTrap plugin;
    private final CooldownManager cooldownManager;
    private final Map<String, TrapData> activeTraps;
    private final TrapRegionManager trapRegionManager;
    private final SchematicPaster schematicPaster;
    private final ParticleManager particleManager;
    private final TrapEffectApplier effectApplier;
    private final TrapSnapshotManager snapshotManager;

    public TrapManager(XTrap plugin) {
        this.plugin = plugin;
        this.cooldownManager = new CooldownManager();
        this.activeTraps = new ConcurrentHashMap<>();
        this.trapRegionManager = new TrapRegionManager(plugin);
        this.schematicPaster = new SchematicPaster(plugin, plugin.getSchematicManager());
        this.particleManager = new ParticleManager(plugin);
        this.effectApplier = new TrapEffectApplier(plugin);
        this.snapshotManager = new TrapSnapshotManager(plugin);
    }

    public CooldownManager getCooldownManager() {
        return cooldownManager;
    }

    public boolean placeTrap(Player player, String trapType) {
        Messages messages = plugin.getMessages();

        if (cooldownManager.hasCooldown(player.getUniqueId(), trapType)) {
            long remainingCooldown = cooldownManager.getRemainingSeconds(player.getUniqueId(), trapType);
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("cooldown", String.valueOf(remainingCooldown));
            messages.sendMessage(player, "trap-cooldown", placeholders);
            return false;
        }

        ConfigManager configManager = plugin.getConfigManager();
        ConfigurationSection trapConfig = configManager.getTrapConfig(trapType);

        if (trapConfig == null) {
            messages.sendMessage(player, "trap-not-found");
            return false;
        }

        Location centerLocation = player.getLocation().clone();
        World world = centerLocation.getWorld();
        if (world == null) return false;

        if (!trapRegionManager.canPlaceTrap(player.getLocation())) {
            messages.sendMessage(player, "trap-cant-place");
            return false;
        }

        String activeSkinId = plugin.getSkinManager().getActiveSkin(player);
        SkinData skinData = null;
        String schematicName = trapConfig.getString("schematic", trapType);
        int duration = trapConfig.getInt("duration", 20);

        if (activeSkinId != null) {
            skinData = plugin.getSkinManager().getSkin(activeSkinId);
            if (skinData != null) {
                int skinCount = plugin.getSkinManager().getSkinCount(player, activeSkinId);
                if (skinCount > 0) {
                    if (skinData.getSchematic() != null && !skinData.getSchematic().isEmpty()) {
                        schematicName = skinData.getSchematic();
                    }
                    duration += skinData.getDurationBonus();
                    plugin.getSkinManager().removeSkinCount(player, activeSkinId, 1);

                    if (plugin.getSkinManager().getSkinCount(player, activeSkinId) <= 0) {
                        plugin.getSkinManager().setActiveSkin(player, null);
                    }
                }
            }
        }

        int[] dimensions = schematicPaster.getSchematicDimensions(schematicName);
        if (dimensions == null) {
            dimensions = new int[]{5, 5, 5};
        }

        String trapId = UUID.randomUUID().toString().substring(0, 8);

        SchematicPaster.SnapshotResult snapshot = schematicPaster.pasteSchematic(centerLocation, schematicName);
        if (snapshot == null) {
            messages.sendMessage(player, "trap-cant-place");
            return false;
        }

        ProtectedCuboidRegion region = trapRegionManager.createRegion(centerLocation, trapType, dimensions);

        TrapData trapData = new TrapData(trapId, trapType, centerLocation);
        trapData.setSnapshot(snapshot);

        if (region != null) {
            trapData.setRegionId(region.getId());
        }

        activeTraps.put(trapId, trapData);

        if (skinData != null) {
            effectApplier.applyEffectsOnPlace(player, skinData, region, world, centerLocation);
            TrapSoundHelper.executeActivateCommands(player, skinData.getOnActivate());
            particleManager.startParticles(trapId, centerLocation, dimensions, skinData);
        }

        int cooldown = trapConfig.getInt("cooldown", 10);
        cooldownManager.setCooldown(player.getUniqueId(), trapType, cooldown);

        String soundName = trapConfig.getString("sound_place", "BLOCK_PISTON_EXTEND");
        try {
            Sound sound = Sound.valueOf(soundName);
            world.playSound(centerLocation, sound, SoundCategory.MASTER, 1.0f, 1.0f);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Неверное название звука: " + soundName);
        }

        scheduleTrapRemoval(trapId, duration);

        messages.sendMessage(player, "trap-placed");
        return true;
    }

    private void scheduleTrapRemoval(String trapId, int duration) {
        new org.bukkit.scheduler.BukkitRunnable() {
            @Override
            public void run() {
                removeTrap(trapId);
            }
        }.runTaskLater(plugin, duration * 20L);
    }

    public void removeTrap(String trapId) {
        TrapData trapData = activeTraps.get(trapId);
        if (trapData == null) return;

        particleManager.stopParticles(trapId);

        if (trapData.getRegionId() != null) {
            try {
                UUID regionUUID = UUID.fromString(trapData.getRegionId());
                trapRegionManager.deleteRegion(
                        trapData.getCenterLocation().getWorld(),
                        regionUUID,
                        trapData.getTrapType()
                );
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Неверный UUID региона: " + trapData.getRegionId());
            }
        }

        activeTraps.remove(trapId);

        snapshotManager.updateOtherTrapSnapshots(trapData, activeTraps);
        snapshotManager.restoreSnapshot(trapData);
    }

    public void removeAllTraps() {
        for (String trapId : new ArrayList<>(activeTraps.keySet())) {
            removeTrap(trapId);
        }
        trapRegionManager.clearAllRegions();
        particleManager.stopAllParticles();
    }
}