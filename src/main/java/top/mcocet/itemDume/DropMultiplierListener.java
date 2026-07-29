package top.mcocet.itemDume;

import org.bukkit.entity.ChestedHorse;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Llama;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class DropMultiplierListener implements Listener {

    private final ItemDume plugin;

    public DropMultiplierListener(ItemDume plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        if (!plugin.getConfigManager().getConfig().getBoolean("drop-multiplier.enabled", true)) {
            return;
        }

        Entity entity = event.getEntity();
        boolean isChestedAnimal = false;

        if (entity instanceof ChestedHorse) {
            isChestedAnimal = ((ChestedHorse) entity).isCarryingChest();
        } else if (entity instanceof Llama) {
            isChestedAnimal = ((Llama) entity).isCarryingChest();
        }

        if (isChestedAnimal) {
            int multiplier = plugin.getConfigManager().getConfig().getInt("drop-multiplier.value", 3);
            List<ItemStack> drops = event.getDrops();

            for (ItemStack drop : drops) {
                if (drop != null && drop.getType() != org.bukkit.Material.AIR && !NoCopyTag.isNoCopy(drop)) {
                    drop.setAmount(drop.getAmount() * multiplier);
                }
            }
        }
    }
}
