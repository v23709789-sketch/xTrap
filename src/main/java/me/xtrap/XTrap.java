package me.xtrap;

import me.xtrap.commands.TrapCommand;
import me.xtrap.config.ConfigManager;
import me.xtrap.config.Messages;
import me.xtrap.listener.TrapEffectListener;
import me.xtrap.listener.TrapListener;
import me.xtrap.manager.TrapManager;
import me.xtrap.region.TrapRegionManager;
import me.xtrap.schematic.SchematicManager;
import me.xtrap.skin.SkinCommand;
import me.xtrap.skin.SkinListener;
import me.xtrap.skin.SkinManager;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class XTrap extends JavaPlugin {

    private static XTrap instance;
    private ConfigManager configManager;
    private Messages messages;
    private SchematicManager schematicManager;
    public TrapRegionManager trapRegionManager;
    private TrapManager trapManager;
    private SkinManager skinManager;

    @Override
    public void onEnable() {
        instance = this;

        configManager = new ConfigManager(this);
        messages = new Messages(this);
        schematicManager = new SchematicManager(getDataFolder());
        trapRegionManager = new TrapRegionManager(this);
        trapManager = new TrapManager(this);
        skinManager = new SkinManager(this);

        registerCommand("xtrap", new TrapCommand(this));
        registerCommand("tskins", new SkinCommand(this));
        registerCommand("ts", new SkinCommand(this));
        registerCommand("trap-skins", new SkinCommand(this));

        getServer().getPluginManager().registerEvents(new TrapListener(this), this);
        getServer().getPluginManager().registerEvents(new SkinListener(this), this);
        getServer().getPluginManager().registerEvents(new TrapEffectListener(this), this);

        getLogger().info("xTrap v2.9 успешно загружен!");
    }

    private void registerCommand(String name, CommandExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command != null) {
            command.setExecutor(executor);
        } else {
            getLogger().warning("Команда " + name + " не найдена в plugin.yml!");
        }
    }

    @Override
    public void onDisable() {
        if (trapManager != null) {
            trapManager.removeAllTraps();
        }
        if (skinManager != null) {
            skinManager.close();
        }
        getLogger().info("xTrap v2.9 выключен!");
    }

    public static XTrap getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public Messages getMessages() {
        return messages;
    }

    public SchematicManager getSchematicManager() {
        return schematicManager;
    }

    public TrapManager getTrapManager() {
        return trapManager;
    }

    public SkinManager getSkinManager() {
        return skinManager;
    }
}