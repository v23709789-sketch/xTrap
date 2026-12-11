package me.xtrap.cooldown;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CooldownManager {

    private final Map<UUID, Map<String, CooldownData>> cooldowns;

    public CooldownManager() {
        this.cooldowns = new HashMap<>();
    }

    public void setCooldown(UUID playerId, String itemId, int seconds) {
        cooldowns.computeIfAbsent(playerId, k -> new HashMap<>())
                .put(itemId, new CooldownData(seconds));
    }

    public boolean hasCooldown(UUID playerId, String itemId) {
        Map<String, CooldownData> playerCooldowns = cooldowns.get(playerId);
        if (playerCooldowns == null) return false;

        CooldownData data = playerCooldowns.get(itemId);
        if (data == null) return false;

        if (data.isExpired()) {
            playerCooldowns.remove(itemId);
            return false;
        }

        return true;
    }

    public int getRemainingSeconds(UUID playerId, String itemId) {
        Map<String, CooldownData> playerCooldowns = cooldowns.get(playerId);
        if (playerCooldowns == null) return 0;

        CooldownData data = playerCooldowns.get(itemId);
        if (data == null) return 0;

        return data.getRemainingSeconds();
    }
}