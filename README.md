# ItemDume

ItemDume 是一个 Minecraft 服务器插件，支持 Paper / Folia 1.20.1+，提供基于原版机制的物品复制玩法与防复制控制。

## 功能

- **鸡的定时产出**：玩家手持物品右键成年鸡即可绑定，鸡会按配置间隔定期掉落该物品。
- **击杀倍数掉落**：带箱子的驴、骡子、羊驼死亡时，其掉落物数量按配置倍数增加。
- **物品防复制标记**：管理员可通过指令给物品打上 `itemdume:no_copy` 标记。被标记的物品不会被鸡的产出或击杀倍数复制。该标记使用 Bukkit 的 PersistentDataContainer（对应原版 `minecraft:custom_data`），对客户端不可见且无法通过普通游戏行为修改。

## 安装

1. 将构建好的 jar 文件放入服务器的 `plugins` 目录。
2. 启动服务器，插件会自动生成 `config.yml` 和 SQLite 数据库 `data.db`。
3. 根据需要调整配置文件，然后使用 `/itemdume reload` 或重启服务器。

## 指令

所有子命令都需要权限 `itemdume.admin`（默认仅 OP 拥有）。

| 指令 | 说明 |
| --- | --- |
| `/itemdume migrate` | 从旧版 `PigeonChickenDupe` 数据库迁移数据 |
| `/itemdume save` | 确认数据保存状态（数据已实时持久化，无需手动保存） |
| `/itemdume reload` | 重新加载配置文件 |
| `/itemdume rechd` | 重启鸡的定时产出任务 |
| `/itemdume mark` | 给主手物品添加禁止复制标记 |
| `/itemdume unmark` | 取消主手物品的禁止复制标记 |
| `/itemdume help` | 显示帮助信息 |

## 配置

```yaml
# 鸡的物品复制功能配置
chicken:
  # 是否启用鸡的定时产出功能
  enabled: true
  # 产出间隔（单位：秒）
  interval: 600
  # 每次产出的物品数量
  amount: 1
  # 每个区块中最大可以出现几只复制鸡
  max-per-chunk: 8
  # 绑定物品后是否让鸡着火（视觉效果，无伤害）
  fire-effect: true

# 带箱子生物击杀掉落倍数配置
drop-multiplier:
  # 是否启用
  enabled: true
  # 掉落倍数
  value: 3
```

## 权限

- `itemdume.admin`：使用 `/itemdume` 所有子命令的权限，默认仅 OP。

## 注意事项

- 插件兼容 Folia 与 Paper 服务端。
- 鸡绑定数据使用 SQLite 实时持久化，绑定、解绑时自动写入数据库。
- 被标记为禁止复制的物品在绑定到鸡时会被拒绝；已被绑定后标记的物品在产出任务中会被跳过；带标记的掉落物不会被击杀倍数增加数量。
- 复制产出的普通物品不会自动被打上禁止复制标记。
