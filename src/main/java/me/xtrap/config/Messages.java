package me.xtrap.config;

import me.xtrap.XTrap;
import me.xtrap.util.ColorUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.io.IOException;
import java.util.Map;

public class Messages {

    private final XTrap plugin;
    private FileConfiguration messages;
    private File messagesFile;

    public Messages(XTrap plugin) {
        this.plugin = plugin;
        loadMessages();
    }

    public void loadMessages() {
        messagesFile = new File(plugin.getDataFolder(), "messages.yml");

        if (!messagesFile.exists()) {
            plugin.saveResource("messages.yml", false);
        }

        messages = YamlConfiguration.loadConfiguration(messagesFile);
        setDefaults();
    }

    private void setDefaults() {
        messages.addDefault("prefix", "&8[&#FFD600xTrap&8]");
        messages.addDefault("trap-placed", "");
        messages.addDefault("trap-expired", "");
        messages.addDefault("trap-cooldown", "%prefix% &fПодождите &#FFD600%cooldown% сек. &fперед использованием");
        messages.addDefault("trap-cant-place", "%prefix% &cЗдесь нельзя ставить ловушку!");
        messages.addDefault("trap-too-close", "%prefix% &fСлишком близко к другой ловушке! Минимальная дистанция: &#FFD6003 блока");
        messages.addDefault("no-permission", "%prefix% &cУ вас нет прав на эту команду!");
        messages.addDefault("player-not-found", "%prefix% &cИгрок не найден!");
        messages.addDefault("trap-not-found", "%prefix% &cЛовушка с таким названием не найдена!");
        messages.addDefault("config-reloaded", "%prefix% &aКонфигурация успешно перезагружена!");
        messages.addDefault("trap-give", "%prefix% &fВыдано &#FFD600%amount%x &fловушка &#FFD600%trap_type% &fигроку &#FFD600%player%");
        messages.addDefault("skin-give", "%prefix% &fВыдано &#FFD600%amount%x &fскин &#FFD600%skin_id% &fигроку &#FFD600%player%");
        messages.addDefault("skin-activated", "%prefix% &fСкин &#FFD600%skin_name% &fактивирован!");
        messages.addDefault("skin-deactivated", "%prefix% &fСкин &#FFD600%skin_name% &fдеактивирован!");
        messages.addDefault("skin-already-active", "%prefix% &fУ вас уже активирован этот скин!");
        messages.addDefault("skin-received", "%prefix% &f+ &#FFD600%amount% &fсвитков &#FFD600%skin_name%");
        messages.addDefault("skin-no-access", "%prefix% &cУ вас нет этого скина!");
        messages.addDefault("skin-not-found", "%prefix% &cСкин не найден!");
        messages.addDefault("effects-blocked", "%prefix% &cЭффект &#FFD600%effect% &cзаблокирован ловушкой!");
        messages.addDefault("effects-applied", "%prefix% &fНа вас наложены эффекты ловушки!");
        messages.addDefault("effects-cleared", "%prefix% &fЭффекты ловушки сняты!");
        messages.addDefault("region-blocked", "%prefix% &cВы не можете использовать это в данной области!");

        messages.options().copyDefaults(true);
        save();
    }

    public String getMessage(String path) {
        String message = messages.getString(path, "");

        if (message == null || message.isEmpty()) {
            return null;
        }

        String prefix = messages.getString("prefix", "");

        if (prefix != null && !prefix.isEmpty()) {
            message = message.replace("%prefix%", prefix);
        } else {
            message = message.replace("%prefix%", "");
        }

        message = ColorUtil.colorize(message);

        if (message.isEmpty()) {
            return null;
        }

        return message;
    }

    public String getMessage(String path, Map<String, String> placeholders) {
        String message = getMessage(path);

        if (message == null) {
            return null;
        }

        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            message = message.replace("%" + entry.getKey() + "%", entry.getValue());
        }

        return message;
    }

    public void sendMessage(CommandSender sender, String path) {
        String message = getMessage(path);
        if (message != null) {
            sender.sendMessage(message);
        }
    }

    public void sendMessage(CommandSender sender, String path, Map<String, String> placeholders) {
        String message = getMessage(path, placeholders);
        if (message != null) {
            sender.sendMessage(message);
        }
    }

    public void reload() {
        loadMessages();
    }

    private void save() {
        try {
            messages.save(messagesFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Не удалось сохранить messages.yml");
        }
    }
}