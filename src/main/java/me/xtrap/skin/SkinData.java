package me.xtrap.skin;

import me.xtrap.util.ColorUtil;
import org.bukkit.configuration.ConfigurationSection;
import java.util.*;

public class SkinData {

    public final String id;
    private final String name;
    private final int durationBonus;
    private final String schematic;
    private final ConfigurationSection particles;
    private final List<String> onActivate;
    public final List<String> onEnter;
    public final List<String> onExit;
    public final List<String> onDespawn;
    private final List<String> allyEffects;
    private final List<String> enemyEffects;
    private final ConfigurationSection itemSkin;
    private final Map<String, EffectData> parsedEffects;

    private record EffectData(String type, boolean deny, int amplifier, int duration) {}

    public SkinData(String id, ConfigurationSection config) {
        this.id = id;
        this.name = config.getString("name", id);
        this.durationBonus = config.getInt("duration_bonus", 0);
        this.schematic = config.getString("schematic", "");
        this.particles = config.getConfigurationSection("particles");
        this.onActivate = config.getStringList("on_activate");
        this.onEnter = config.getStringList("on_enter");
        this.onExit = config.getStringList("on_exit");
        this.onDespawn = config.getStringList("on_despawn");
        this.allyEffects = config.getStringList("ally_effects");
        this.enemyEffects = config.getStringList("enemy_effects");
        this.itemSkin = config.getConfigurationSection("item_skin");
        this.parsedEffects = new HashMap<>();

        parseEffects();
    }

    private void parseEffects() {
        List<String> allEffects = new ArrayList<>();
        allEffects.addAll(enemyEffects);
        allEffects.addAll(allyEffects);

        for (String effectString : allEffects) {
            String[] parts = effectString.split(" ");
            if (parts.length < 1) continue;

            String effectType = parts[0].toLowerCase();
            boolean deny = parts.length >= 2 && parts[1].equalsIgnoreCase("deny");
            int amplifier = 0;
            int duration = 5;

            if (deny && parts.length >= 3) {
                try {
                    duration = Integer.parseInt(parts[2]);
                } catch (NumberFormatException ignored) {}
            } else if (!deny && parts.length >= 2) {
                try {
                    duration = Integer.parseInt(parts[parts.length - 1]);
                    if (parts.length >= 3) {
                        amplifier = Integer.parseInt(parts[1]);
                    }
                } catch (NumberFormatException ignored) {}
            }

            parsedEffects.put(effectType, new EffectData(effectType, deny, amplifier, duration));
        }
    }

    public String getColoredName() {
        String displayName = itemSkin != null ? itemSkin.getString("name", name) : name;
        return ColorUtil.colorize(displayName);
    }

    public String getName() {
        return name;
    }

    public int getDurationBonus() {
        return durationBonus;
    }

    public String getSchematic() {
        return schematic;
    }

    public ConfigurationSection getParticles() {
        return particles;
    }

    public List<String> getOnActivate() {
        return onActivate;
    }

    public List<String> getAllyEffects() {
        return allyEffects;
    }

    public List<String> getEnemyEffects() {
        return enemyEffects;
    }

    public ConfigurationSection getItemSkin() {
        return itemSkin;
    }

    public int getEffectDuration(String effectType) {
        EffectData data = parsedEffects.get(effectType);
        return data != null ? data.duration() : 0;
    }

    public int getEffectAmplifier(String effectType) {
        EffectData data = parsedEffects.get(effectType);
        return data != null ? data.amplifier() : 0;
    }
}