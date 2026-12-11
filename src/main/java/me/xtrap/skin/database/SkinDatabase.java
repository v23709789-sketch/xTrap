package me.xtrap.skin.database;

import me.xtrap.XTrap;
import java.sql.*;
import java.util.*;

public class SkinDatabase {

    private final XTrap plugin;
    private Connection connection;

    public SkinDatabase(XTrap plugin) {
        this.plugin = plugin;
        connect();
        createTable();
    }

    private void connect() {
        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(
                    "jdbc:sqlite:" + plugin.getDataFolder() + "/skins.db"
            );
        } catch (Exception e) {
            plugin.getLogger().severe("Ошибка подключения к базе данных скинов: " + e.getMessage());
        }
    }

    private void createTable() {
        String sql = "CREATE TABLE IF NOT EXISTS player_skins (" +
                "uuid TEXT PRIMARY KEY," +
                "active_skin TEXT," +
                "skin_counts TEXT" +
                ")";

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка создания таблицы скинов: " + e.getMessage());
        }
    }

    public String getActiveSkin(UUID uuid) {
        String sql = "SELECT active_skin FROM player_skins WHERE uuid = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, uuid.toString());
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return rs.getString("active_skin");
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Ошибка получения активного скина: " + e.getMessage());
        }

        return null;
    }

    public void setActiveSkin(UUID uuid, String skinId) {
        String sql = "INSERT OR REPLACE INTO player_skins (uuid, active_skin, skin_counts) " +
                "VALUES (?, ?, COALESCE((SELECT skin_counts FROM player_skins WHERE uuid = ?), ''))";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, uuid.toString());
            pstmt.setString(2, skinId);
            pstmt.setString(3, uuid.toString());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("Ошибка установки активного скина: " + e.getMessage());
        }
    }

    public int getSkinCount(UUID uuid, String skinId) {
        Map<String, Integer> counts = getSkinCounts(uuid);
        return counts.getOrDefault(skinId, 0);
    }

    public Map<String, Integer> getSkinCounts(UUID uuid) {
        Map<String, Integer> counts = new HashMap<>();
        String sql = "SELECT skin_counts FROM player_skins WHERE uuid = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, uuid.toString());
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                String data = rs.getString("skin_counts");
                if (data != null && !data.isEmpty()) {
                    String[] entries = data.split(",");
                    for (String entry : entries) {
                        String[] parts = entry.split(":");
                        if (parts.length == 2) {
                            counts.put(parts[0], Integer.parseInt(parts[1]));
                        }
                    }
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Ошибка получения количества скинов: " + e.getMessage());
        }

        return counts;
    }

    public void addSkinCount(UUID uuid, String skinId, int amount) {
        Map<String, Integer> counts = getSkinCounts(uuid);
        counts.merge(skinId, amount, Integer::sum);
        saveSkinCounts(uuid, counts);
    }

    public void removeSkinCount(UUID uuid, String skinId, int amount) {
        Map<String, Integer> counts = getSkinCounts(uuid);
        int current = counts.getOrDefault(skinId, 0);
        int newCount = Math.max(0, current - amount);

        if (newCount > 0) {
            counts.put(skinId, newCount);
        } else {
            counts.remove(skinId);
        }

        String activeSkin = getActiveSkin(uuid);
        if (activeSkin != null && activeSkin.equals(skinId) && newCount <= 0) {
            setActiveSkin(uuid, null);
        }

        saveSkinCounts(uuid, counts);
    }

    private void saveSkinCounts(UUID uuid, Map<String, Integer> counts) {
        StringBuilder data = new StringBuilder();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (data.length() > 0) data.append(",");
            data.append(entry.getKey()).append(":").append(entry.getValue());
        }

        String sql = "INSERT OR REPLACE INTO player_skins (uuid, active_skin, skin_counts) " +
                "VALUES (?, COALESCE((SELECT active_skin FROM player_skins WHERE uuid = ?), ''), ?)";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, uuid.toString());
            pstmt.setString(2, uuid.toString());
            pstmt.setString(3, data.toString());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("Ошибка сохранения количества скинов: " + e.getMessage());
        }
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Ошибка закрытия базы данных скинов: " + e.getMessage());
        }
    }
}