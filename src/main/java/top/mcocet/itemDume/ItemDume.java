package top.mcocet.itemDume;

import org.bukkit.plugin.java.JavaPlugin;

public final class ItemDume extends JavaPlugin {

    private ConfigManager configManager;
    private DatabaseManager databaseManager;
    private ChickenDupeListener chickenDupeListener;

    private boolean foliaDetected;

    @Override
    public void onEnable() {
        foliaDetected = detectFolia();

        saveDefaultConfig();

        configManager = new ConfigManager(this, "config.yml");
        configManager.saveDefaultConfig();
        configManager.reloadConfig();

        databaseManager = new DatabaseManager(this, "data.db");
        databaseManager.connect();

        chickenDupeListener = new ChickenDupeListener(this, foliaDetected);
        getServer().getPluginManager().registerEvents(chickenDupeListener, this);
        chickenDupeListener.loadFromDatabase();

        if (configManager.getConfig().getBoolean("chicken.enabled", true)) {
            chickenDupeListener.startSpawnTask();
            getLogger().info("鸡的定时产出功能已启用");
        }

        if (configManager.getConfig().getBoolean("drop-multiplier.enabled", true)) {
            getServer().getPluginManager().registerEvents(new DropMultiplierListener(this), this);
            getLogger().info("带箱子生物击杀掉落倍数功能已启用");
        }

        ItemDumeCommand commandHandler = new ItemDumeCommand(this);
        getCommand("itemdume").setExecutor(commandHandler);
        getCommand("itemdume").setTabCompleter(commandHandler);

        getLogger().info("ItemDume 插件已启用");
        if (foliaDetected) {
            getLogger().info("Folia 兼容模式已启用");
        }
    }

    private boolean detectFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.scheduler.RegionScheduler");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    public boolean isFolia() {
        return foliaDetected;
    }

    @Override
    public void onDisable() {
        if (chickenDupeListener != null) {
            chickenDupeListener.stopSpawnTask();
        }
        if (databaseManager != null) {
            databaseManager.disconnect();
        }
        getLogger().info("ItemDume 插件已禁用");
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public ChickenDupeListener getChickenDupeListener() {
        return chickenDupeListener;
    }
}
