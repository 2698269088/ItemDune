package top.mcocet.itemDume;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class DatabaseMigrator {

    private final JavaPlugin plugin;
    private final DatabaseManager databaseManager;

    public DatabaseMigrator(JavaPlugin plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
    }

    public int migrate() {
        File oldDbFile = new File(plugin.getServer().getWorldContainer(),
                "plugins/pigeonchickendupe/data.db");
        if (!oldDbFile.exists()) {
            plugin.getLogger().warning("未找到旧插件数据库文件: " + oldDbFile.getAbsolutePath());
            return -1;
        }

        Connection oldConnection = null;
        int migratedCount = 0;

        try {
            String oldUrl = "jdbc:sqlite:" + oldDbFile.getAbsolutePath();
            oldConnection = DriverManager.getConnection(oldUrl);
            plugin.getLogger().info("已连接到旧插件数据库");

            String query = "SELECT uuid, item_data FROM chicken_data";
            try (Statement stmt = oldConnection.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {

                while (rs.next()) {
                    String uuidStr = rs.getString("uuid");
                    String itemData = rs.getString("item_data");

                    try {
                        UUID uuid = UUID.fromString(uuidStr);
                        ItemStack item = deserializeOldItem(itemData);
                        if (item != null) {
                            databaseManager.saveChickenItem(uuid, item);
                            migratedCount++;
                        }
                    } catch (IllegalArgumentException e) {
                        plugin.getLogger().warning("无效的UUID: " + uuidStr);
                    }
                }
            }

            plugin.getLogger().info("成功迁移 " + migratedCount + " 条数据");
            return migratedCount;

        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "迁移旧插件数据库失败", e);
            return -1;
        } finally {
            if (oldConnection != null) {
                try {
                    oldConnection.close();
                } catch (SQLException e) {
                    plugin.getLogger().log(Level.WARNING, "关闭旧数据库连接失败", e);
                }
            }
        }
    }

    private ItemStack deserializeOldItem(String itemData) {
        if (itemData == null || itemData.isEmpty()) {
            return null;
        }

        // 尝试Base64格式（旧版数据）
        if (!itemData.trim().startsWith("{")) {
            try {
                byte[] bytes = java.util.Base64.getDecoder().decode(itemData);
                ByteArrayInputStream inputStream = new ByteArrayInputStream(bytes);
                org.bukkit.util.io.BukkitObjectInputStream dataInput =
                        new org.bukkit.util.io.BukkitObjectInputStream(inputStream);
                ItemStack item = (ItemStack) dataInput.readObject();
                dataInput.close();
                return item;
            } catch (Exception e) {
                plugin.getLogger().fine("Base64反序列化失败，尝试其他格式");
            }
        }

        // 尝试JSON格式（Gson序列化）
        try {
            Map<String, Object> serialized = new com.google.gson.Gson().fromJson(
                    itemData, new com.google.gson.reflect.TypeToken<Map<String, Object>>() {}.getType());
            return ItemStack.deserialize(serialized);
        } catch (Exception e) {
            plugin.getLogger().fine("JSON反序列化失败，尝试YAML格式");
        }

        // 尝试YAML格式（Bukkit原生）
        try {
            YamlConfiguration config = new YamlConfiguration();
            config.loadFromString(itemData);
            return config.getItemStack("item");
        } catch (Exception e) {
            plugin.getLogger().warning("无法反序列化旧数据: " + itemData.substring(0, Math.min(50, itemData.length())));
            return null;
        }
    }
}
