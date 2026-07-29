package top.mcocet.itemDume;

import org.bukkit.ChatColor;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ChickenDupeListener implements Listener {

    private final ItemDume plugin;
    private final Map<UUID, ItemStack> chickenItems;
    private final SchedulerCompat scheduler;

    public ChickenDupeListener(ItemDume plugin, boolean isFolia) {
        this.plugin = plugin;
        this.chickenItems = new ConcurrentHashMap<>();
        this.scheduler = new SchedulerCompat(plugin, isFolia);
    }

    public void loadFromDatabase() {
        DatabaseManager db = plugin.getDatabaseManager();
        if (db == null || !db.isConnected()) {
            return;
        }
        Map<UUID, ItemStack> loaded = db.loadAllChickenItems();
        chickenItems.putAll(loaded);
        plugin.getLogger().info("从数据库加载了 " + loaded.size() + " 只复制鸡的数据");
    }

    public void startSpawnTask() {
        stopSpawnTask();

        int intervalSeconds = plugin.getConfigManager().getConfig().getInt("chicken.interval", 600);
        long intervalTicks = Math.max(20L, intervalSeconds * 20L);

        scheduler.runTaskTimer(() -> spawnItemsForChickens(), intervalTicks, intervalTicks);
    }

    public void stopSpawnTask() {
        scheduler.cancelAllTasks();
    }

    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        Entity entity = event.getRightClicked();
        if (!(entity instanceof Chicken chicken)) {
            return;
        }

        if (!chicken.isAdult()) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType() == Material.AIR) {
            return;
        }

        if (NoCopyTag.isNoCopy(item)) {
            player.sendMessage(ChatColor.RED + "该物品已被标记为禁止复制，无法绑定到鸡");
            return;
        }

        UUID chickenUuid = chicken.getUniqueId();
        ItemStack clonedItem = item.clone();
        chickenItems.put(chickenUuid, clonedItem);

        DatabaseManager db = plugin.getDatabaseManager();
        if (db != null && db.isConnected()) {
            db.saveChickenItem(chickenUuid, clonedItem);
        }

        Location location = entity.getLocation();
        player.playEffect(location, Effect.CLICK2, null);

        String itemName;
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            itemName = item.getItemMeta().getDisplayName();
        } else {
            itemName = item.getI18NDisplayName();
        }
        chicken.setCustomName(ChatColor.GREEN + "[Dume] " + ChatColor.GOLD + itemName);
        chicken.setCustomNameVisible(true);

        if (plugin.getConfigManager().getConfig().getBoolean("chicken.fire-effect", true)) {
            chicken.setVisualFire(true);
        }
    }

    @EventHandler
    public void onEntityCombust(EntityCombustEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Chicken chicken) {
            if (chickenItems.containsKey(chicken.getUniqueId()) && hasVisualFire(chicken)) {
                event.setCancelled(true);
            }
        }
    }

    private boolean hasVisualFire(Chicken chicken) {
        try {
            return (boolean) chicken.getClass().getMethod("hasVisualFire").invoke(chicken);
        } catch (Exception e) {
            return false;
        }
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Chicken) {
            UUID uuid = entity.getUniqueId();
            chickenItems.remove(uuid);
            DatabaseManager db = plugin.getDatabaseManager();
            if (db != null && db.isConnected()) {
                db.removeChickenItem(uuid);
            }
        }
    }

    private void spawnItemsForChickens() {
        if (!plugin.getConfigManager().getConfig().getBoolean("chicken.enabled", true)) {
            return;
        }

        int spawnAmount = plugin.getConfigManager().getConfig().getInt("chicken.amount", 1);
        int maxPerChunk = plugin.getConfigManager().getConfig().getInt("chicken.max-per-chunk", 8);

        for (var world : plugin.getServer().getWorlds()) {
            for (var chunk : world.getLoadedChunks()) {
                int chickenCount = 0;
                for (Entity entity : chunk.getEntities()) {
                    if (!(entity instanceof Chicken chicken)) {
                        continue;
                    }
                    if (!chicken.isValid()) {
                        continue;
                    }

                    ItemStack itemStack = chickenItems.get(chicken.getUniqueId());
                    if (itemStack == null) {
                        continue;
                    }

                    if (NoCopyTag.isNoCopy(itemStack)) {
                        continue;
                    }

                    if (chickenCount >= maxPerChunk) {
                        continue;
                    }
                    chickenCount++;

                    ItemStack itemToDrop = itemStack.clone();
                    itemToDrop.setAmount(spawnAmount);

                    if (chicken.isValid()) {
                        Location location = chicken.getLocation();
                        scheduler.runTask(location, () -> {
                            if (chicken.isValid()) {
                                chicken.getWorld().dropItemNaturally(chicken.getLocation(), itemToDrop);
                            }
                        });
                    }
                }
            }
        }
    }

    public Map<UUID, ItemStack> getChickenItems() {
        return chickenItems;
    }
}
