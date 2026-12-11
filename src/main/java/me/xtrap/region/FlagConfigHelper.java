package me.xtrap.region;

import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;
import me.xtrap.XTrap;
import org.bukkit.configuration.ConfigurationSection;
import java.util.HashMap;
import java.util.Map;

public final class FlagConfigHelper {

    private FlagConfigHelper() {}

    public static Map<StateFlag, StateFlag.State> getFlagsForTrap(String trapId) {
        ConfigurationSection trapSec = XTrap.getInstance().getConfig()
                .getConfigurationSection("traps." + trapId + ".wg_flags");

        Map<StateFlag, StateFlag.State> result = new HashMap<>();

        if (trapSec == null) {
            return result;
        }

        FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();

        for (String key : trapSec.getKeys(false)) {
            String value = trapSec.getString(key);
            if (value == null) continue;

            Flag<?> flag = registry.get(key.toUpperCase());
            if (flag instanceof StateFlag stateFlag) {
                StateFlag.State state = value.equalsIgnoreCase("deny")
                        ? StateFlag.State.DENY
                        : StateFlag.State.ALLOW;
                result.put(stateFlag, state);
            }
        }

        return result;
    }
}