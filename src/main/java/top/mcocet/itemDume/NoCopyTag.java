package top.mcocet.itemDume;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * 物品禁止复制标记工具类。
 * <p>
 * 使用 Bukkit 的 PersistentDataContainer（PDC）在物品 NBT 中写入一个客户端不可见、
 * 无法通过普通游戏行为修改的标记。被标记的物品不会被鸡的定时产出和击杀倍数掉落复制。
 */
public final class NoCopyTag {

    public static final NamespacedKey KEY = new NamespacedKey("itemdume", "no_copy");

    private NoCopyTag() {
    }

    /**
     * 判断物品是否带有禁止复制标记。
     *
     * @param item 待检查的物品
     * @return 如果物品被标记为禁止复制则返回 true
     */
    public static boolean isNoCopy(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        return meta.getPersistentDataContainer().has(KEY, PersistentDataType.BYTE);
    }

    /**
     * 设置或移除物品的禁止复制标记。
     *
     * @param item   待操作的物品
     * @param noCopy true 为添加标记，false 为移除标记
     */
    public static void setNoCopy(ItemStack item, boolean noCopy) {
        if (item == null || item.getType().isAir()) {
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        PersistentDataContainer container = meta.getPersistentDataContainer();
        if (noCopy) {
            container.set(KEY, PersistentDataType.BYTE, (byte) 1);
        } else {
            container.remove(KEY);
        }
        item.setItemMeta(meta);
    }
}
