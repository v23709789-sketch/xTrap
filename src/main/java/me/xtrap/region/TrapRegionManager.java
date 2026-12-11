package me.xtrap.region;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import me.xtrap.XTrap;
import me.xtrap.config.ConfigManager;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import java.util.*;

public class TrapRegionManager {

    private final XTrap plugin;
    private final Map<UUID, ProtectedCuboidRegion> activeTrapRegions;
    private final RegionContainer container;

    public TrapRegionManager(XTrap plugin) {
        this.plugin = plugin;
        this.activeTrapRegions = new HashMap<>();
        this.container = WorldGuard.getInstance().getPlatform().getRegionContainer();
    }

    public ProtectedCuboidRegion createRegion(Location location, String trapId, int[] dimensions) {
        if (dimensions == null) return null;

        int width = dimensions[0];
        int height = dimensions[1];
        int length = dimensions[2];

        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();

        ProtectedCuboidRegion region = new ProtectedCuboidRegion(
                UUID.randomUUID().toString(),
                BlockVector3.at(x - width / 2, y - 1, z - length / 2),
                BlockVector3.at(x - width / 2 + width - 1, y - 1 + height, z - length / 2 + length - 1)
        );

        Map<StateFlag, StateFlag.State> flags = FlagConfigHelper.getFlagsForTrap(trapId);
        flags.forEach(region::setFlag);

        RegionManager rm = container.get(BukkitAdapter.adapt(location.getWorld()));
        if (rm == null) return null;

        rm.addRegion(region);

        UUID regionId = UUID.fromString(region.getId());
        activeTrapRegions.put(regionId, region);

        return region;
    }

    public void deleteRegion(World world, UUID regionId, String trapId) {
        ProtectedCuboidRegion region = activeTrapRegions.remove(regionId);
        if (region == null) return;

        RegionManager rm = container.get(BukkitAdapter.adapt(world));
        if (rm != null) {
            rm.removeRegion(region.getId());
        }

        ConfigManager configManager = plugin.getConfigManager();
        String soundName = configManager.getConfig().getString(
                "traps." + trapId + ".sound_despawn", "BLOCK_PISTON_CONTRACT"
        );

        Location soundLoc = new Location(world,
                region.getMinimumPoint().getX(),
                region.getMinimumPoint().getY(),
                region.getMinimumPoint().getZ()
        );

        try {
            Sound sound = Sound.valueOf(soundName);
            world.playSound(soundLoc, sound, SoundCategory.MASTER, 1.0f, 1.0f);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Неверное название звука: " + soundName);
        }
    }

    public boolean canPlaceTrap(Location location) {
        World world = location.getWorld();
        if (world == null) return false;

        RegionManager regionManager = container.get(BukkitAdapter.adapt(world));
        if (regionManager == null) return true;

        List<String> excludedRegions = plugin.getConfigManager().getExcludedRegions();
        List<String> allowedRegions = plugin.getConfigManager().getAllowedRegions();

        com.sk89q.worldguard.protection.ApplicableRegionSet regions =
                regionManager.getApplicableRegions(BukkitAdapter.asBlockVector(location));

        boolean inAllowedRegion = false;
        boolean inExcludedRegion = false;

        for (com.sk89q.worldguard.protection.regions.ProtectedRegion region : regions) {
            String regionId = region.getId();
            if (allowedRegions.contains(regionId)) {
                inAllowedRegion = true;
            }
            if (excludedRegions.contains(regionId)) {
                inExcludedRegion = true;
            }
        }

        if (inAllowedRegion) {
            return true;
        }

        return !inExcludedRegion;
    }

    public void clearAllRegions() {
        new HashMap<>(activeTrapRegions).forEach((id, region) -> {
            for (World world : plugin.getServer().getWorlds()) {
                RegionManager rm = container.get(BukkitAdapter.adapt(world));
                if (rm != null && rm.getRegions().containsKey(region.getId())) {
                    rm.removeRegion(region.getId());
                    break;
                }
            }
        });
        activeTrapRegions.clear();
    }
}