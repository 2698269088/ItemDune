package top.mcocet.itemDume;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ItemDumeCommand implements CommandExecutor, TabCompleter {

    private final ItemDume plugin;

    public ItemDumeCommand(ItemDume plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("itemdume.admin")) {
            sender.sendMessage(ChatColor.RED + "你没有权限执行此命令");
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender, label);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "migrate" -> handleMigrate(sender);
            case "save" -> handleSave(sender);
            case "reload" -> handleReload(sender);
            case "rechd" -> handleRechd(sender);
            case "mark" -> handleMark(sender);
            case "unmark" -> handleUnmark(sender);
            case "help" -> sendHelp(sender, label);
            default -> {
                sender.sendMessage(ChatColor.RED + "未知子命令: " + subCommand);
                sendHelp(sender, label);
            }
        }
        return true;
    }

    private void handleMigrate(CommandSender sender) {
        sender.sendMessage(ChatColor.YELLOW + "正在从旧插件数据库迁移数据...");
        DatabaseMigrator migrator = new DatabaseMigrator(plugin, plugin.getDatabaseManager());
        int migrated = migrator.migrate();
        if (migrated >= 0) {
            sender.sendMessage(ChatColor.GREEN + "迁移完成！共迁移 " + migrated + " 条数据");
            plugin.getChickenDupeListener().loadFromDatabase();
        } else {
            sender.sendMessage(ChatColor.RED + "迁移失败，请查看控制台日志");
        }
    }

    private void handleSave(CommandSender sender) {
        sender.sendMessage(ChatColor.YELLOW + "数据已实时同步到数据库，无需手动保存");
        sender.sendMessage(ChatColor.GREEN + "保存状态确认完成");
    }

    private void handleReload(CommandSender sender) {
        sender.sendMessage(ChatColor.YELLOW + "正在重新加载配置文件...");
        plugin.getConfigManager().reloadConfig();
        sender.sendMessage(ChatColor.GREEN + "配置文件已重新加载");
    }

    private void handleRechd(CommandSender sender) {
        sender.sendMessage(ChatColor.YELLOW + "正在重启鸡的定时产出任务...");
        plugin.getChickenDupeListener().stopSpawnTask();
        if (plugin.getConfigManager().getConfig().getBoolean("chicken.enabled", true)) {
            plugin.getChickenDupeListener().startSpawnTask();
            sender.sendMessage(ChatColor.GREEN + "鸡的定时产出任务已重启");
        } else {
            sender.sendMessage(ChatColor.YELLOW + "鸡的定时产出功能当前处于禁用状态");
        }
    }

    private void handleMark(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "该命令只能由玩家执行");
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType().isAir()) {
            player.sendMessage(ChatColor.RED + "请手持物品后再执行此命令");
            return;
        }
        NoCopyTag.setNoCopy(item, true);
        player.sendMessage(ChatColor.GREEN + "已将手中物品标记为禁止复制");
    }

    private void handleUnmark(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "该命令只能由玩家执行");
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType().isAir()) {
            player.sendMessage(ChatColor.RED + "请手持物品后再执行此命令");
            return;
        }
        NoCopyTag.setNoCopy(item, false);
        player.sendMessage(ChatColor.GREEN + "已取消手中物品的禁止复制标记");
    }

    private void sendHelp(CommandSender sender, String label) {
        sender.sendMessage(ChatColor.GOLD + "========== ItemDume 帮助 ==========");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " migrate" + ChatColor.GRAY + " - 从旧插件数据库迁移数据");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " save" + ChatColor.GRAY + " - 确认数据保存状态");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " reload" + ChatColor.GRAY + " - 重新加载配置文件");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " rechd" + ChatColor.GRAY + " - 重启鸡的定时产出任务");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " mark" + ChatColor.GRAY + " - 将手中物品标记为禁止复制");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " unmark" + ChatColor.GRAY + " - 取消手中物品的禁止复制标记");
        sender.sendMessage(ChatColor.YELLOW + "/" + label + " help" + ChatColor.GRAY + " - 显示此帮助信息");
        sender.sendMessage(ChatColor.GOLD + "===================================");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("itemdume.admin")) {
            return Collections.emptyList();
        }

        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            List<String> subCommands = List.of("migrate", "save", "reload", "rechd", "mark", "unmark", "help");
            StringUtil.copyPartialMatches(args[0], subCommands, completions);
            Collections.sort(completions);
            return completions;
        }
        return Collections.emptyList();
    }
}
