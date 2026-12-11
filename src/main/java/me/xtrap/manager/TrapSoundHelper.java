package me.xtrap.manager;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import java.util.List;

public final class TrapSoundHelper {

    private TrapSoundHelper() {}

    public static void executeActivateCommands(Player player, List<String> commands) {
        for (String cmd : commands) {
            String[] parts = cmd.split(" ");
            if (parts.length == 0) continue;

            if (parts[0].equalsIgnoreCase("sound") && parts.length >= 2) {
                try {
                    Sound sound = Sound.valueOf(parts[1].toUpperCase());
                    float volume = parts.length > 2 ? Float.parseFloat(parts[2]) : 1.0f;
                    float pitch = parts.length > 3 ? Float.parseFloat(parts[3]) : 1.0f;
                    player.playSound(player.getLocation(), sound, volume, pitch);
                } catch (IllegalArgumentException ignored) {}
            }
        }
    }
}