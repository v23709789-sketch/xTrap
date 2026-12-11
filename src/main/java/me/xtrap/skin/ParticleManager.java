package me.xtrap.skin;

import me.xtrap.XTrap;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class ParticleManager {

    private final XTrap plugin;
    private final Map<String, BukkitRunnable> activeParticles;

    public ParticleManager(XTrap plugin) {
        this.plugin = plugin;
        this.activeParticles = new HashMap<>();
    }

    public void startParticles(String trapId, Location location, int[] dimensions, SkinData skinData) {
        if (skinData == null) return;

        ConfigurationSection particlesConfig = skinData.getParticles();
        if (particlesConfig == null || !particlesConfig.getBoolean("enabled", false)) return;

        Location particleCenter = calculateParticleCenter(location, dimensions, particlesConfig);

        BukkitRunnable task = new BukkitRunnable() {
            double rotation = 0;

            @Override
            public void run() {
                if (particleCenter.getWorld() == null) {
                    cancel();
                    return;
                }

                spawnMainParticles(particleCenter, particlesConfig, rotation);
                spawnLayerParticles(particleCenter, particlesConfig, rotation);

                rotation += particlesConfig.getDouble("rotation_speed", 0.4);
            }
        };

        task.runTaskTimer(plugin, 0L, 1L);
        activeParticles.put(trapId, task);
    }

    private Location calculateParticleCenter(Location location, int[] dimensions, ConfigurationSection config) {
        if (dimensions == null || dimensions.length < 3) {
            dimensions = new int[]{5, 5, 5};
        }

        int width = dimensions[0];
        int height = dimensions[1];
        int length = dimensions[2];

        int minX = location.getBlockX() - (width / 2);
        int minY = location.getBlockY() - 1;
        int minZ = location.getBlockZ() - (length / 2);

        double centerX = minX + (width / 2.0);
        double centerY = minY + (height / 2.0);
        double centerZ = minZ + (length / 2.0);

        Location particleCenter = new Location(location.getWorld(), centerX, centerY, centerZ);

        double offsetX = config.getDouble("offset_x", 0.0);
        double offsetY = config.getDouble("offset_y", 0.0);
        double offsetZ = config.getDouble("offset_z", 0.0);

        particleCenter.add(offsetX, offsetY, offsetZ);

        return particleCenter;
    }

    private Particle getParticle(String particleName) {
        try {
            return Particle.valueOf(particleName.toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Неизвестный тип частиц: " + particleName + ", использую DRAGON_BREATH");
            return Particle.DRAGON_BREATH;
        }
    }

    private Color getColor(String hexColor) {
        try {
            if (hexColor.startsWith("#")) {
                hexColor = hexColor.substring(1);
            }
            int r = Integer.parseInt(hexColor.substring(0, 2), 16);
            int g = Integer.parseInt(hexColor.substring(2, 4), 16);
            int b = Integer.parseInt(hexColor.substring(4, 6), 16);
            return Color.fromRGB(r, g, b);
        } catch (Exception e) {
            return Color.WHITE;
        }
    }

    private boolean needsColor(Particle particle) {
        return particle == Particle.SPELL_MOB ||
                particle == Particle.REDSTONE ||
                particle == Particle.NOTE;
    }

    private void spawnParticleSafe(World world, Particle particle, Location loc, int count, String colorHex) {
        if (needsColor(particle) && colorHex != null) {
            Color color = getColor(colorHex);
            if (particle == Particle.REDSTONE) {
                world.spawnParticle(particle, loc, count, 0, 0, 0, 0,
                        new Particle.DustOptions(color, 1.0f));
            } else {
                world.spawnParticle(particle, loc, count, 0, 0, 0, 0, color);
            }
        } else {
            world.spawnParticle(particle, loc, count, 0, 0, 0, 0);
        }
    }

    private void spawnMainParticles(Location center, ConfigurationSection config, double rotation) {
        String particleType = config.getString("type", "DRAGON_BREATH");
        Particle particle = getParticle(particleType);
        String colorHex = config.getString("color", null);

        String shape = config.getString("shape", "hemisphere");
        double size = config.getDouble("size", 1.5);
        double width = config.getDouble("width", 12.0);
        double height = config.getDouble("height", 10.0);
        double length = config.getDouble("length", 12.0);
        int count = config.getInt("count", 1);

        World world = center.getWorld();
        if (world == null) return;

        switch (shape.toLowerCase()) {
            case "hemisphere":
                spawnHemisphere(world, center, particle, width, height, length, count, colorHex);
                break;
            case "sphere":
                spawnSphere(world, center, particle, size, count, colorHex);
                break;
            case "ring":
                spawnRing(world, center, particle, width, rotation, count, colorHex);
                break;
            case "cylinder":
                spawnCylinder(world, center, particle, width, height, rotation, count, colorHex);
                break;
        }
    }

    private void spawnHemisphere(World world, Location center, Particle particle,
                                 double width, double height, double length,
                                 int count, String colorHex) {
        for (int i = 0; i < count * 10; i++) {
            double phi = Math.random() * Math.PI * 2;
            double theta = Math.random() * Math.PI / 2;

            double x = width * Math.sin(theta) * Math.cos(phi);
            double z = length * Math.sin(theta) * Math.sin(phi);
            double y = height * Math.cos(theta);

            if (y < 0) y = 0;

            Location particleLoc = center.clone().add(x, y, z);
            spawnParticleSafe(world, particle, particleLoc, 0, colorHex);
        }
    }

    private void spawnSphere(World world, Location center, Particle particle,
                             double size, int count, String colorHex) {
        for (int i = 0; i < count * 5; i++) {
            double phi = Math.random() * Math.PI * 2;
            double theta = Math.random() * Math.PI;

            double x = size * Math.sin(theta) * Math.cos(phi);
            double y = size * Math.sin(theta) * Math.sin(phi);
            double z = size * Math.cos(theta);

            Location particleLoc = center.clone().add(x, y, z);
            spawnParticleSafe(world, particle, particleLoc, 0, colorHex);
        }
    }

    private void spawnRing(World world, Location center, Particle particle,
                           double radius, double rotation, int count, String colorHex) {
        for (int i = 0; i < count * 10; i++) {
            double angle = (2 * Math.PI * i / (count * 10)) + rotation;
            double x = radius * Math.cos(angle);
            double z = radius * Math.sin(angle);

            Location particleLoc = center.clone().add(x, 0, z);
            spawnParticleSafe(world, particle, particleLoc, 0, colorHex);
        }
    }

    private void spawnCylinder(World world, Location center, Particle particle,
                               double radius, double height, double rotation,
                               int count, String colorHex) {
        for (int i = 0; i < count * 10; i++) {
            double angle = (2 * Math.PI * Math.random()) + rotation;
            double y = (Math.random() - 0.5) * height;

            double x = radius * Math.cos(angle);
            double z = radius * Math.sin(angle);

            Location particleLoc = center.clone().add(x, y, z);
            spawnParticleSafe(world, particle, particleLoc, 0, colorHex);
        }
    }

    private void spawnLayerParticles(Location center, ConfigurationSection config, double rotation) {
        ConfigurationSection layers = config.getConfigurationSection("layers");
        if (layers == null) return;

        for (String key : layers.getKeys(false)) {
            ConfigurationSection layerConfig = layers.getConfigurationSection(key);
            if (layerConfig == null || !layerConfig.getBoolean("enabled", false)) continue;

            String particleType = layerConfig.getString("type", "PORTAL");
            Particle particle = getParticle(particleType);
            String colorHex = layerConfig.getString("color", null);

            String shape = layerConfig.getString("shape", "ring");
            double offsetY = layerConfig.getDouble("offset_y", 0.0);
            double scale = layerConfig.getDouble("scale", 1.0);
            double layerRotation = rotation * layerConfig.getDouble("rotation_speed", 1.0);

            World world = center.getWorld();
            if (world == null) continue;

            Location layerLoc = center.clone().add(0, offsetY, 0);

            switch (shape.toLowerCase()) {
                case "ring":
                    spawnRing(world, layerLoc, particle, scale * 2, layerRotation, 1, colorHex);
                    break;
                case "sphere":
                    spawnSphere(world, layerLoc, particle, scale, 1, colorHex);
                    break;
                case "hemisphere":
                    spawnHemisphere(world, layerLoc, particle, scale, scale, scale, 1, colorHex);
                    break;
            }
        }
    }

    public void stopParticles(String trapId) {
        BukkitRunnable task = activeParticles.remove(trapId);
        if (task != null) {
            task.cancel();
        }
    }

    public void stopAllParticles() {
        for (BukkitRunnable task : activeParticles.values()) {
            task.cancel();
        }
        activeParticles.clear();
    }
}