package me.xtrap.config;

import me.xtrap.XTrap;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import java.util.*;

public class ConfigManager {

    private final XTrap plugin;
    private FileConfiguration config;

    public ConfigManager(XTrap plugin) {
        this.plugin = plugin;
        plugin.saveDefaultConfig();
        this.config = plugin.getConfig();
    }

    public void reload() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }

    public FileConfiguration getConfig() {
        return config;
    }

    public ConfigurationSection getTrapConfig(String trapName) {
        return config.getConfigurationSection("traps." + trapName);
    }

    public Set<String> getTrapNames() {
        ConfigurationSection trapsSection = config.getConfigurationSection("traps");
        if (trapsSection == null) return new HashSet<>();
        return trapsSection.getKeys(false);
    }

    public List<String> getExcludedRegions() {
        return config.getStringList("exclude-regions");
    }

    public List<String> getAllowedRegions() {
        return config.getStringList("allowed-regions");
    }

}