package top.mcocet.itemDume;

import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class DatabaseManager {

    private final JavaPlugin plugin;
    private Connection connection;
    private final String databaseName;

    public DatabaseManager(JavaPlugin plugin, String databaseName) {
        this.plugin = plugin;
        this.databaseName = databaseName;
    }

    public void connect() {
        try {
            File dataFolder = plugin.getDataFolder();
            if (!dataFolder.exists()) {
                dataFolder.mkdirs();
            }

            File dbFile = new File(dataFolder, databaseName);
            String url = "jdbc:sqlite:" + dbFile.getAbsolutePath();

            connection = DriverManager.getConnection(url);
            plugin.getLogger().info("SQLite数据库连接成功: " + databaseName);

            createTables();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "SQLite数据库连接失败", e);
        }
    }

    public void disconnect() {
        if (connection != null) {
            try {
                connection.close();
                plugin.getLogger().info("SQLite数据库连接已关闭");
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "关闭SQLite数据库连接时出错", e);
            }
        }
    }

    private void createTables() {
        String sql = "CREATE TABLE IF NOT EXISTS chicken_items (" +
                "uuid TEXT PRIMARY KEY NOT NULL," +
                "item_data TEXT NOT NULL)";
        executeUpdate(sql);
    }

    public void saveChickenItem(UUID chickenUuid, ItemStack item) {
        String serialized = ItemSerializer.serialize(item);
        if (serialized == null) {
            return;
        }
        String sql = "INSERT OR REPLACE INTO chicken_items (uuid, item_data) VALUES (?, ?)";
        executeUpdate(sql, chickenUuid.toString(), serialized);
    }

    public void removeChickenItem(UUID chickenUuid) {
        String sql = "DELETE FROM chicken_items WHERE uuid = ?";
        executeUpdate(sql, chickenUuid.toString());
    }

    public ItemStack getChickenItem(UUID chickenUuid) {
        String sql = "SELECT item_data FROM chicken_items WHERE uuid = ?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, chickenUuid.toString());
            ResultSet resultSet = preparedStatement.executeQuery();
            if (resultSet.next()) {
                String itemData = resultSet.getString("item_data");
                return ItemSerializer.deserialize(itemData);
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "查询鸡的物品数据失败", e);
        }
        return null;
    }

    public Map<UUID, ItemStack> loadAllChickenItems() {
        Map<UUID, ItemStack> result = new HashMap<>();
        String sql = "SELECT uuid, item_data FROM chicken_items";
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            while (resultSet.next()) {
                String uuidStr = resultSet.getString("uuid");
                String itemData = resultSet.getString("item_data");
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    ItemStack item = ItemSerializer.deserialize(itemData);
                    if (item != null) {
                        result.put(uuid, item);
                    }
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("无效的UUID: " + uuidStr);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "加载鸡的物品数据失败", e);
        }
        return result;
    }

    public void executeUpdate(String sql) {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "执行SQL更新失败: " + sql, e);
        }
    }

    public void executeUpdate(String sql, Object... params) {
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                preparedStatement.setObject(i + 1, params[i]);
            }
            preparedStatement.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "执行SQL更新失败: " + sql, e);
        }
    }

    public ResultSet executeQuery(String sql) {
        try {
            Statement statement = connection.createStatement();
            return statement.executeQuery(sql);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "执行SQL查询失败: " + sql, e);
            return null;
        }
    }

    public ResultSet executeQuery(String sql, Object... params) {
        try {
            PreparedStatement preparedStatement = connection.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) {
                preparedStatement.setObject(i + 1, params[i]);
            }
            return preparedStatement.executeQuery();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "执行SQL查询失败: " + sql, e);
            return null;
        }
    }

    public Connection getConnection() {
        return connection;
    }

    public boolean isConnected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }
}
