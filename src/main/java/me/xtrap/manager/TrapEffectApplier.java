package me.xtrap.manager;

import me.xtrap.XTrap;
import me.xtrap.listener.TrapEffectListener;
import me.xtrap.skin.SkinData;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class TrapEffectApplier {

    public final XTrap plugin;

    public TrapEffectApplier(XTrap plugin) {
        this.plugin = plugin;
    }

    public void applyEffectsOnPlace(Player owner, SkinData skinData,
                                    ProtectedCuboidRegion region, World world, Location centerLocation) {
        for (Player nearby : world.getPlayers()) {
            if (nearby.getLocation().distanceSquared(centerLocation) > 100) continue;
            if (region != null && !region.contains(BlockVector3.at(
                    nearby.getLocation().getBlockX(),
                    nearby.getLocation().getBlockY(),
                    nearby.getLocation().getBlockZ()))) continue;

            boolean isOwner = nearby.getUniqueId().equals(owner.getUniqueId());

            if (isOwner) {
                applyAllyEffects(nearby, skinData);
            } else {
                applyEnemyEffects(nearby, skinData);
            }
        }
    }

    private void applyAllyEffects(Player player, SkinData skinData) {
        for (String effectString : skinData.getAllyEffects()) {
            String[] parts = effectString.split(" ");
            if (parts.length < 1) continue;

            String effectName = parts[0].toLowerCase();
            boolean isDeny = parts.length > 1 && parts[1].equalsIgnoreCase("deny");

            if (isDeny) {
                int effectDuration = skinData.getEffectDuration(effectName);
                if (effectDuration > 0) {
                    TrapEffectListener.setBlocked(player, effectName, effectDuration);
                }
                continue;
            }

            PotionEffectType type = PotionEffectType.getByName(effectName.toUpperCase());
            if (type == null) continue;

            int amplifier = skinData.getEffectAmplifier(effectName);
            int effectDuration = skinData.getEffectDuration(effectName);
            if (effectDuration <= 0) continue;

            player.addPotionEffect(new PotionEffect(type, effectDuration * 20, amplifier));
        }
    }

    private void applyEnemyEffects(Player player, SkinData skinData) {
        for (String effectString : skinData.getEnemyEffects()) {
            String[] parts = effectString.split(" ");
            if (parts.length < 1) continue;

            String effectName = parts[0].toLowerCase();
            boolean isDeny = parts.length > 1 && parts[1].equalsIgnoreCase("deny");

            if (isDeny) {
                int effectDuration = skinData.getEffectDuration(effectName);
                if (effectDuration > 0) {
                    TrapEffectListener.setBlocked(player, effectName, effectDuration);
                }
                continue;
            }

            PotionEffectType type = PotionEffectType.getByName(effectName.toUpperCase());
            if (type == null) continue;

            int amplifier = skinData.getEffectAmplifier(effectName);
            int effectDuration = skinData.getEffectDuration(effectName);
            if (effectDuration <= 0) continue;

            player.addPotionEffect(new PotionEffect(type, effectDuration * 20, amplifier));
        }
    }
}