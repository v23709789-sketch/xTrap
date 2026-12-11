package me.xtrap.skin;

import me.xtrap.XTrap;
import me.xtrap.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import java.util.*;

public class SkinCommand implements CommandExecutor {

    private final XTrap plugin;

    public SkinCommand(XTrap plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player) {
                new SkinMenu(plugin, (Player) sender).open();
            } else {
                sender.sendMessage("Эту команду может использовать только игрок!");
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("give") && args.length >= 2) {
            if (!sender.hasPermission("xtrap.give")) {
                plugin.getMessages().sendMessage(sender, "no-permission");
                return true;
            }

            if (args[1].equalsIgnoreCase("itemskin") && args.length >= 3) {
                handleGiveItemSkin(sender, args);
            }
        }

        return true;
    }

    private void handleGiveItemSkin(CommandSender sender, String[] args) {
        String skinId = args[2];
        SkinData skin = plugin.getSkinManager().getSkin(skinId);

        if (skin == null) {
            sender.sendMessage(ColorUtil.colorize("&#FFD600Скин не найден!"));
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

        sender.sendMessage(ColorUtil.colorize("&#FFD600Выдано " + amount + "x скин '" + skinId + "' игроку " + target.getName()));
    }
}