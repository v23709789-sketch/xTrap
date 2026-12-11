package me.xtrap.cooldown;

public class CooldownData {

    private final long endTimeMillis;
    public final int totalSeconds;

    public CooldownData(int totalSeconds) {
        this.totalSeconds = totalSeconds;
        this.endTimeMillis = System.currentTimeMillis() + (totalSeconds * 1000L);
    }

    public int getRemainingSeconds() {
        long remaining = (endTimeMillis - System.currentTimeMillis()) / 1000;
        return Math.max(0, (int) remaining);
    }

    public boolean isExpired() {
        return System.currentTimeMillis() >= endTimeMillis;
    }
}