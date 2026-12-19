<div align="center">
<h1>SuperMines</h1>
</div>

<div align="center">
SuperMines 是一款免费开源的 Paper 矿区插件，用自动重置、条件化生成和游戏内管理，减少服主维护矿区的重复工作。
</div>

[English](README.md)

## 其他插件的痛点

- **生成规则单一**：不少矿区方案仍以“方块 + 百分比”的随机池为主，很难表达表层、指定高度、边界、内部或生物群系等位置规则。
- **管理依赖配置文件**：新增方块、调整权重或修改矿区时经常需要编辑 YAML、重载插件，日常运营不够直观。
- **功能被拆成多个插件**：自动拾取、挖掘等级、宝藏奖励和单点复生通常需要额外插件补齐，配置与权限容易分散。
- **只会整区重置**：传统矿区往往只能定时填充整个选区，难以处理独立矿石、资源节点或不同复生周期。
- **扩展能力有限**：缺少生成条件组合和完整事件 API 时，服主很难接入自定义玩法或让其他插件安全干预流程。

## SuperMines的亮点

- **2 种矿区形状**：支持长方体选区和球形矿区，并按设定周期自动重置。
- **8 种生成条件**：提供表层、矿区相对 Y、边界、生物群系、占位符，以及 AND、OR、NOT 组合条件。
- **独立可再生矿点**：每个矿点单独计时，支持加权方块池、持久化倒计时和 `0-100%` 独立宝藏概率。
- **游戏内管理**：通过 GUI 管理矿区、方块权重、生成条件、宝藏、等级和可再生矿点。
- **玩家挖矿体验**：支持矿区/玩家两级自动拾取、按挖掘量成长的等级，以及可选 mcMMO / AuraSkills 经验。
- **4 个自定义方块平台**：支持 ItemsAdder、Oraxen、Nexo 和 CraftEngine。
## 从 CataMines / MineResetLite 迁移

1. 停服并让旧插件保存数据，然后停用旧插件，保留其数据目录。
2. 启动安装了 SuperMines 的服务器，确保矿区使用的世界已经加载。
3. 在控制台或以拥有 `supermines.migrate` 权限的玩家执行（默认 OP 可用）：

   ```text
   /sm migrate CataMines
   /sm migrate MineResetLite
   ```

迁移会读取 `plugins/CataMines/mines/` 或 `plugins/MineResetLite/mines/` 中的 YAML 文件，将矿区保存到 `plugins/SuperMines/data/mines.yml`，并启动定时重置。命令不会立即填充矿区；需要时执行 `/sm reset <矿区ID>`。旧插件无需安装或启用，源文件不会被修改。

支持 CataMines 2.x（按 2.5.11 的 `Mine` 格式读取）和 MineResetLite 的 `mine` 格式：长方体范围、方块比例及方块状态、重置周期、预警时间、自定义重置/预警文案、仅填充空气模式和传送点。MineResetLite 的分钟数会转换成秒；总比例不足 100% 时保留空气占比，固定表层方块会转换为生成条件。数字方块 ID（如 `1:0`）需要安装 WorldEdit 或 FAWE 才能转换。

MineResetLite 的消息模式也会随矿区迁移。请保留 `plugins/MineResetLite/config.yml`，迁移器会读取全局广播范围，并保存为各矿区的独立设置，优先级如下：

| MRL 设置 | SM 消息模式 |
| --- | --- |
| 矿区 `isSilent: true` | `SILENT` |
| `broadcast-nearby-only: true` | `IN_MINE` |
| `broadcast-in-world-only: true` | `IN_WORLD` |
| 以上均未启用 | `ALL` |

MRL 原版的 `broadcast-nearby-only` 实际仅向矿区内玩家发送，并非按距离发送。配置文件缺失或为空时使用 MRL 原版默认值；配置无法读取或格式无效时停止迁移并报告。注意：MRL 原版的 `isSilent` 仅控制重置公告，SM 的 `SILENT` 同时关闭重置预警，迁移时会提示此差异。

自定义文案会保存为各矿区的自定义消息。CataMines 的 `warn.resetMessage` 和 `warn.warnMessage` 分别转换为矿区的自定义重置消息和所有已导入预警的自定义预警消息；值为 `default` 的矿区保留 SuperMines 内置文案。MineResetLite 只有全局文案，因此 `plugins/MineResetLite/phrases.properties` 中被修改过的 `mineAutoResetBroadcast` 和 `mineWarningBroadcast` 会应用到每个导入的矿区；仍与 MRL 默认文本一致的行会被跳过。占位符会自动转换：`%mine%` 和 `%0%` 改为 `%displayName%`，`%seconds%` 和 `%1%` 改为 `%time%`，CataMines 的 `/n` 改为换行。MRL 的手动重置文案 `mineResetBroadcast` 不会导入，因为它包含玩家名。导入后的文案可用 `/sm setCustomResetMessage`、`/sm setCustomWarningMessage` 或矿区管理 GUI 修改。

已有同 ID 的矿区会跳过，包括世界尚未加载的已保存矿区。无效数据、未知方块、未加载的世界及被其他插件取消的创建会跳过并报告，修正后可重新执行命令。

自定义掉落表、工具效率限制、按剩余比例重置、独立的重置传送位置和结构方块排除规则需要另行配置；命令会对检测到的这些设置给出提示。仅按比例重置或已停止的 CataMines 矿区迁移后不会自动定时重置。当前不支持 CataMines 3.x 的多区域格式。

## 矿区重置消息

配置项 `mine.broadcast-reset-messages` 使用 `MessageBroadcastMode`，作为新矿区及没有独立设置的旧矿区的默认模式：

- `ALL`：向全服玩家发送重置和预警消息。
- `IN_WORLD`：仅向矿区所在世界的玩家发送。
- `IN_MINE`：仅向该矿区所在世界、范围内的玩家发送。
- `SILENT`：不发送重置和预警消息；重置、传送与命令执行反馈仍正常运行。

每个矿区可在管理 GUI 中循环切换模式，或使用 `/sm setBroadcastResetMessages <矿区ID> <ALL|IN_WORLD|IN_MINE|SILENT>` 设置（模式参数不区分大小写）。设置保存为 `data/mines.yml` 中的 `messageBroadcastMode`。修改权限为 `supermines.set_reset_message_broadcast`，默认 OP。

默认配置示例：

```yaml
mine:
  broadcast-reset-messages: ALL
```

兼容旧布尔配置：`true` 对应 `ALL`，`false` 对应 `IN_MINE`；旧矿区的 `broadcastResetMessages` 会在保存时改写为枚举字段。无效模式回退到矿区默认值，默认配置本身无效时使用 `ALL`。

## 重置传送点

每个矿区可以单独设置重置时矿区内玩家的传送位置。站在目标位置执行 `/sm settpreset <矿区ID>`（别名 `/sm setteleportwhenreset <矿区ID>`），位置保存为 `data/mines.yml` 中的 `teleportLocationWhenReset`。重置完成后，矿区内玩家优先传送到重置传送点，其次为普通传送点，最后为安全顶部位置。

## 再生矿点挖后立即复生

再生矿点可以开启“挖后立即复生”，方块被挖掉后立即重生，不使用复生秒数。执行 `/sm regenpoints setRespawnAfterBreak <矿点ID> <true|false>`，或在矿点管理 GUI 中点击铁镐物品切换。开关保存为 `data/regen-points.yml` 中的 `respawnAfterBreak`；开启时不使用 `respawnSeconds`。

## 变量

> `[参数]` 表示可选参数  
> `<参数>` 表示必填参数

### PlaceholderAPI

| 变量 | 返回内容 |
| --- | --- |
| `%supermines_bestrank[_玩家名]%` | 最高等级的显示名；省略玩家名时读取当前玩家 |
| `%supermines_biggestranklevel[_玩家名]%` | 拥有的最高等级数值；省略玩家名时读取当前玩家 |
| `%supermines_minedblocks[_玩家名]%` | 累计挖掘方块数；省略玩家名时读取当前玩家 |
| `%supermines_hasrank_<等级ID>[_玩家名]%` | 是否拥有指定等级；省略玩家名时读取当前玩家，返回 `true` / `false` |
| `%supermines_treasures_got_<宝藏ID>[_玩家名]%` | 指定宝藏获取次数；省略玩家名时读取当前玩家 |
| `%supermines_regenpoints_mined_<矿点ID>[_玩家名]%` | 指定玩家在该矿点当前周期的挖掘数；省略玩家名时读取当前玩家 |
| `%supermines_regenpoints_total_mined_<矿点ID>[_玩家名]%` | 指定玩家在该矿点的累计挖掘数；省略玩家名时读取当前玩家 |
| `%supermines_regenpoints_resettime_<矿点ID>%` | 矿点重生的格式化剩余时间；矿点已生成时返回本地化的已生成状态 |
| `%supermines_mine_<矿区ID>_<类型>%` | 返回指定矿区的运行数据，类型见下表 |

### MiniPlaceholders

| 变量 | 返回内容 |
| --- | --- |
| `<supermines_bestrank[:玩家名]>` | 最高等级的显示名；省略玩家名时读取当前玩家 |
| `<supermines_biggestranklevel[:玩家名]>` | 拥有的最高等级数值；省略玩家名时读取当前玩家 |
| `<supermines_minedblocks[:玩家名]>` | 累计挖掘方块数；省略玩家名时读取当前玩家 |
| `<supermines_hasrank:<等级ID>[:玩家名]>` | 是否拥有指定等级；省略玩家名时读取当前玩家，返回 `true` / `false` |
| `<supermines_treasures_got:<宝藏ID>[:玩家名]>` | 指定宝藏获取次数；省略玩家名时读取当前玩家 |
| `<supermines_regenpoints_mined:<矿点ID>[:玩家名]>` | 指定玩家在该矿点当前周期的挖掘数；省略玩家名时读取当前玩家 |
| `<supermines_regenpoints_total_mined:<矿点ID>[:玩家名]>` | 指定玩家在该矿点的累计挖掘数；省略玩家名时读取当前玩家 |
| `<supermines_regenpoints_resettime:<矿点ID>>` | 矿点重生的格式化剩余时间；矿点已生成时返回本地化的已生成状态 |
| `<supermines_mine:<矿区ID>:<类型>>` | 返回指定矿区的运行数据，类型见下表 |

### 矿区变量类型

| 类型 | 返回内容 |
| --- | --- |
| `blocksbroken` | 当前重置周期内已挖掘的方块数 |
| `resettime` | 距离下次重置的格式化剩余时间 |
| `blockpercent` | 矿区剩余方块百分比 |
| `minedpercent` | 矿区已挖掘百分比 |
| `totalblocks` | 矿区总方块数 |

### 注意

矿区不存在时返回 `MINE_NOT_FOUND`，
类型无效时返回 `INVALID_ARGUMENT`，
矿点不存在时返回 `REGEN_POINT_NOT_FOUND`。

## 未来

下一步计划：

- 随机矿区事件：幸运时段和双倍掉落。
- 更新检查。

## 截图

### 指令帮助

![指令帮助](./media/command_help.png)

### 长方体矿区

![长方体矿区](./media/cuboid_mine.png)

### 球形矿区

![球形矿区](./media/sphere_mine.png)

### 边界条件：内部

下图中的铁矿仅生成在矿区内部。

![矿区内部的铁矿](./media/border_condition_core_in_mine.png)

## API

请参阅 [API 类](https://github.com/LinsMinecraftStudio/SuperMines/blob/main/src/main/java/io/github/lijinhong11/supermines/api/SuperMinesAPI.java)
