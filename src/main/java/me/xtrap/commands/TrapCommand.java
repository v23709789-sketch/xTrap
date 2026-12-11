package me.xtrap.commands;

import me.xtrap.XTrap;
import me.xtrap.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import java.util.*;

public class TrapCommand implements CommandExecutor, TabCompleter {

    private final XTrap plugin;

    public TrapCommand(XTrap plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "give":
                handleGive(sender, args);
                break;
            case "reload":
                handleReload(sender);
                break;
            default:
                sendHelp(sender);
                break;
        }

        return true;
    }

    private void handleGive(CommandSender sender, String[] args) {
        if (!sender.hasPermission("xtrap.give")) {
            plugin.getMessages().sendMessage(sender, "no-permission");
            return;
        }

        if (args.length < 2) {
            sender.sendMessage(ColorUtil.colorize("&#FFD600Использование: /xtrap give <ловушка|itemskin> [id] [игрок] [количество]"));
            return;
        }

        if (args[1].equalsIgnoreCase("itemskin")) {
            handleGiveItemSkin(sender, args);
            return;
        }

        handleGiveTrap(sender, args);
    }

    private void handleGiveTrap(CommandSender sender, String[] args) {
        String trapType = args[1];
        ConfigurationSection trapConfig = plugin.getConfigManager().getTrapConfig(trapType);

        if (trapConfig == null) {
            plugin.getMessages().sendMessage(sender, "trap-not-found");
            return;
        }

        Player target;
        if (args.length >= 3) {
            target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                plugin.getMessages().sendMessage(sender, "player-not-found");
                return;
            }
        } else {
            if (!(sender instanceof Player)) {
                sender.sendMessage("Консоль должна указать игрока!");
                return;
            }
            target = (Player) sender;
        }

        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Integer.parseInt(args[3]);
                if (amount < 1) amount = 1;
                if (amount > 64) amount = 64;
            } catch (NumberFormatException e) {
                sender.sendMessage("Неверное количество!");
                return;
            }
        }

        ItemStack item = createTrapItem(trapConfig, amount);

        HashMap<Integer, ItemStack> leftover = target.getInventory().addItem(item);
        if (!leftover.isEmpty()) {
            target.getWorld().dropItem(target.getLocation(), leftover.get(0));
        }

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("amount", String.valueOf(amount));
        placeholders.put("trap_type", trapType);
        placeholders.put("player", target.getName());
        plugin.getMessages().sendMessage(sender, "trap-give", placeholders);
    }

    private void handleGiveItemSkin(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(ColorUtil.colorize("&#FFD600Использование: /xtrap give itemskin <id> [игрок] [количество]"));
            return;
        }

        String skinId = args[2];
        me.xtrap.skin.SkinData skin = plugin.getSkinManager().getSkin(skinId);

        if (skin == null) {
            plugin.getMessages().sendMessage(sender, "skin-not-found");
            return;
        }

        Player target;
        if (args.length >= 4) {
            target = Bukkit.getPlayer(args[3]);
            if (target == null) {
                plugin.getMessages().sendMessage(sender, "player-not-found");
                return;
            }
        } else {
            if (!(sender instanceof Player)) {
                sender.sendMessage("Консоль должна указать игрока!");
                return;
            }
            target = (Player) sender;
        }

        int amount = 1;
        if (args.length >= 5) {
            try {
                amount = Integer.parseInt(args[4]);
                if (amount < 1) amount = 1;
                if (amount > 64) amount = 64;
            } catch (NumberFormatException e) {
                sender.sendMessage("Неверное количество!");
                return;
            }
        }

        ItemStack item = plugin.getSkinManager().createSkinItem(skinId, amount);
        if (item == null) {
            sender.sendMessage(ColorUtil.colorize("&#FFD600Ошибка создания предмета скина!"));
            return;
        }

        HashMap<Integer, ItemStack> leftover = target.getInventory().addItem(item);
        if (!leftover.isEmpty()) {
            target.getWorld().dropItem(target.getLocation(), leftover.get(0));
        }

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("amount", String.valueOf(amount));
        placeholders.put("skin_id", skinId);
        placeholders.put("player", target.getName());
        plugin.getMessages().sendMessage(sender, "skin-give", placeholders);
    }

    private ItemStack createTrapItem(ConfigurationSection config, int amount) {
        String materialName = config.getString("material", "NETHERITE_SCRAP");
        Material material = Material.getMaterial(materialName);
        if (material == null) material = Material.NETHERITE_SCRAP;

        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        String displayName = config.getString("name", "&6Ловушка");
        meta.setDisplayName(ColorUtil.colorize(displayName));

        List<String> lore = config.getStringList("lore");
        List<String> coloredLore = new ArrayList<>();
        for (String line : lore) {
            coloredLore.add(ColorUtil.colorize(line));
        }
        meta.setLore(coloredLore);

        if (config.contains("custom_model_data")) {
            meta.setCustomModelData(config.getInt("custom_model_data"));
        }

        if (config.getBoolean("enchanted", false)) {
            meta.addEnchant(org.bukkit.enchantments.Enchantment.DURABILITY, 1, true);
        }

        if (config.getBoolean("hide_enchants", true)) {
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }

        if (config.getBoolean("hide_attributes", true)) {
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        }

        item.setItemMeta(meta);
        return item;
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("xtrap.reload")) {
            plugin.getMessages().sendMessage(sender, "no-permission");
            return;
        }

        plugin.getConfigManager().reload();
        plugin.getMessages().reload();
        plugin.getSkinManager().reload();
        plugin.getMessages().sendMessage(sender, "config-reloaded");
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ColorUtil.colorize("&#FFD600xTrap v2.9 &8| &7Помощь"));
        sender.sendMessage(ColorUtil.colorize("&#FFD600/xtrap give <ловушка> [игрок] [кол-во] &8- &7Выдать ловушку"));
        sender.sendMessage(ColorUtil.colorize("&#FFD600/xtrap give itemskin <id> [игрок] [кол-во] &8- &7Выдать скин"));
        sender.sendMessage(ColorUtil.colorize("&#FFD600/xtrap reload &8- &7Перезагрузить конфиг"));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.add("give");
            completions.add("reload");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            completions.addAll(plugin.getConfigManager().getTrapNames());
            completions.add("itemskin");
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give") && args[1].equalsIgnoreCase("itemskin")) {
            completions.addAll(plugin.getSkinManager().getSkinIds());
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            completions.addAll(Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .toList());
        } else if (args.length == 4 && args[0].equalsIgnoreCase("give")) {
            completions.addAll(Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .toList());
        }

        return completions;
    }
}