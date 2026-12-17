# MageAddons 0.5.0 · Fabric 26.4

这是原有 1.21.1 项目的客户端迁移版，针对 Minecraft Java 版 **26.4 正式版** 构建。项目使用 Mojang 的类名、Java 25 字节码、Kotlin 2.5.0、Gradle 9.8.0 和 Fabric Loom 1.19.7。

## 安装

1. 用 [Fabric 安装器](https://fabricmc.net/use/installer/) 为 Minecraft 26.4 创建 **Fabric Loader 0.20.1** 配置。使用 Java 25，建议选择独立游戏目录。
2. 解压 `MageAddons-0.5.0+mc26.4-fabric.zip`，将其中 `mods/` 下的三个 JAR 放到该实例的 `mods/` 目录。升级时替换旧版 MageAddons，已有的依赖只保留一个兼容 26.4 的版本。不要把整个 ZIP 或 `-sources.jar` 放进 mods。MageAddons 使用原生客户端设置界面，无需额外安装 Cloth Config 或 MoulConfig。若其他模组需要 Cloth Config，请保留它。
3. 启动 Fabric，进世界后输入 `/ma` 打开设置。Minecraft 的按键设置保留「打开设置」和「钓鱼提醒」，默认均未绑定。自定义命令快捷键由模组内的 Hotkeys 页面管理。常规设置在保存后写入实例的 `config/mageaddons.json`，钓鱼开关与模拟 F7 开关不会写入文件。

| 组件 | 构建和测试版本 | 用途 |
| --- | --- | --- |
| MageAddons | 0.5.0+mc26.4 | 主模组 |
| [Fabric API](https://modrinth.com/mod/fabric-api) | 0.169.4+26.4 | 必装 |
| [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin) | 1.14.4+kotlin.2.5.0 | 必装 |
| [Mod Menu](https://modrinth.com/mod/modmenu) | 22.0.0-rc.1 | 可选，未收入安装包 |

## 使用

| 命令 | 功能 |
| --- | --- |
| `/ma`、`/ma config` | 打开分级设置 |
| `/ma blessings` | 直达 Dungeon → Blessing，可预览、拖动和缩放祝福面板 |
| `/ma subtitles` | 直达 Dungeon → Chat Subtitles，管理聊天触发的自定义字幕 |
| `/ma hotkeys` | 直达 QOL → Hotkeys，管理按键和命令 |
| `/ma status` | 查看当前楼层、已识别房间数、已知秘密和墓穴数 |
| `/ma scan` | 重新读取当前已加载的地牢区块 |
| `/ma af`、`/ma autofisher` | 联机切换咬钩提醒，单人游戏切换自动钓鱼。切换世界后关闭 |
| `/ma help` | 列出常用命令 |

`/mageaddons` 与 `/ma` 等效。界面保留原项目的英文选项。`Debug → Force SkyBlock` 可在本地模拟 F7，普通世界没有真实地牢地图。所有通知均在本机显示。

## 设置界面

- 点击左侧的 Dungeon 展开或折叠 General、Message、Map、Map Render、P5、Blessing、Colors、Score、Run Info、Block Visuals、Chat Subtitles。其余四个一级菜单为 Combat、QOL、Other Features 和 Debug。左右列表可以分别滚动。
- 在右上角输入关键词，例如 `power color`，匹配的分类会保留在左侧。右键单个选项可恢复默认值。颜色支持 RGBA 滑条和 `#AARRGGBB`、`#RRGGBB` 输入。
- `Apply` 确认当前输入，`Save` 保存整页设置，`Cancel` 放弃本次改动。Esc 依次退出编辑、清除搜索，在主界面按 Esc 会保存并返回。0.1.0 保存的位置与开关继续生效。

## QOL → Hotkeys

输入 `/ma hotkeys`，或在设置左栏找到 QOL 下的 **Hotkeys**。首次安装和从旧版升级时，总开关和两条预设均关闭。原版按键菜单里的两个 MageAddons 按键独立生效。

1. 打开 **Enable hotkeys**。要使用预设，点对应行的 **Off** 将其切为 **On**。预设为 R 打开 `/equipment`，X 打开 `/wardrobe`，均限 Hypixel SkyBlock。
2. 点 **+ Add key** 新建，或点 **Edit** 修改。点 **Record key** 或已有的按键，按下单键或组合键。支持 Ctrl、Shift、Alt 和 Cmd/Win，左右修饰键等效，Esc 取消录入。
3. 名称可留空。**Command** 填单条命令，可以带参数，开头的 `/` 可省略。命令内容明文保存在本机配置中，请勿填写密码和令牌。
4. **Active in** 选择 SkyBlock、Dungeons 或 Any world。前两项检查真实的服务器和界面信息，调试模拟 F7 不生效。Any world 适用于单人和多人世界。**Cooldown (s)** 按规则独立计时，范围 0 到 600 秒，默认 0.5 秒。
5. 点 **Apply** 返回列表，再点 **Save** 保存。删除需在编辑页点两次 **Delete** 确认，返回后仍可通过主界面的 **Cancel** 撤销本次修改。

可在本地单人世界用 Ctrl+J、`/ma hotkeys`、Any world 测试。按下组合键会重新打开管理页。启用中的规则不能共用同一组合键。编辑器会提示已在 Minecraft 控制菜单里占用的按键，原绑定仍会执行，建议选空闲键。

每次手动按下只分派一条命令。长按、聊天输入、背包和其他菜单不会触发。Fabric 客户端命令由本机处理，服务器命令通过 Minecraft 的正常命令通道发送。此功能独立于本地方块渲染和字幕，二者不会触发命令。使用前请确认所在服务器允许相应的快捷键操作。

## Dungeon → Chat Subtitles

输入 `/ma subtitles`，点 **+ Add rule**。在 `Message` 页将 `Trigger` 填为 `Wither Key`，保留 `All messages` 和 `Contains`，再将以下内容粘贴到 `Subtitle text`。

```text
&6&l已获得凋灵钥匙\n&#64FFE0{floor} &f去开门！
```

当聊天框出现 `A Wither Key was picked up!` 时，第一行显示金色粗体，第二行显示青绿色的楼层名和白色提示。点击 **Apply** 将规则放入设置草稿，点 **Save** 写入本机 `config/mageaddons.json`。首次添加规则会打开字幕总开关。返回列表后，可以点 `On / Off` 单独启停、点 `↑` 提高优先级，或打开 `Edit` 修改和删除。`Cancel` 放弃当前界面的改动。

- **触发条件** 支持包含、完全相等、开头和结尾匹配。默认忽略大小写，可点 `Match case` 区分。匹配使用去除游戏颜色码的整条消息，包括玩家前缀。可选择所有消息、游戏消息或玩家聊天。服务器可能把玩家发言作为游戏消息转发，来源不确定时使用 `All messages`。
- **颜色和样式** 点击调色板即可在光标位置插入代码。`&0` 到 `&f` 为原版颜色，`&#RRGGBB` 为自定义颜色，也能粘贴以 `§` 开头的色码。`&l` 加粗、`&o` 斜体、`&n` 下划线、`&m` 删除线、`&k` 随机字符、`&r` 重置样式。`&&` 显示一个 & 符号。
- **字幕内容** 使用 `\n` 换行，`{floor}` 显示楼层，`{message}` 原样插入去色后的消息。预览以触发词代替实际消息。触发词最多 256 个字符，字幕模板最多 512 个字符。
- **显示和计时** 在 `Display` 页调整停留时间、淡入、淡出、冷却、文字阴影、背景和缩放，时间单位为秒。点 `Preview / Move` 拖动字幕，滚轮缩放，点 `Replay` 回放动画。超出屏幕时会自动缩小。
- **优先级和范围** 每条消息使用列表中第一条匹配且不在冷却的规则。新字幕替换上一条字幕，切换楼层或离开副本会清空字幕和冷却。副本外可以编辑预览。实际触发仅在识别到 The Catacombs 时生效，不监听动作栏，不发送聊天消息，不保存聊天记录，也不会修改原版标题。

## Dungeon → Block Visuals

这个功能只改变本机区块渲染副本里的方块模型。它读取客户端已有的计分板、Tab 和本地方块注册表，不发送数据包、不请求远程资源、不执行命令，也不写入世界或区块。碰撞、选取、实际交互、地图扫描和光照数据仍以原方块为准。外观替换不会改变其他玩家看到的内容。

1. 首次启动会在游戏实例目录创建 `config/mageaddons/dungeon-blocks.json`。文件已存在时保留原内容。初始示例会在开启功能后把裂纹石砖显示为金块。
2. 进入 The Catacombs，输入 `/ma`，选择 `Dungeon → Block Visuals`。对准要替换的方块再打开菜单，可以查看原方块 ID 和绝对坐标。也可以给设置界面绑定快捷键。
3. 编辑并保存 JSON，点击 `Reload JSON` 立即读取。首次使用还需要打开 `Block visuals` 并点击 `Save`。配置开关默认关闭。重新加载文件会立即生效，`Cancel` 只撤销尚未保存的菜单设置。
4. 副本外无法开启。已保存的开关会保留到下一局，可随时关闭。离开副本、楼层信息丢失、排队或出现冲突楼层时，渲染替换会在下一轮识别时停止。切换世界及断开连接会清空活动规则。`Force SkyBlock` 不参与本功能的判定。

例如，以下规则只在 F7 和 M7 将指定位置的石砖画成绿宝石块。将坐标换成你自己的值。

```json
{
  "version": 1,
  "rules": [
    {
      "floors": ["F7", "M7"],
      "pos": [-12, 70, -34],
      "from": "minecraft:stone_bricks",
      "to": "minecraft:emerald_block"
    }
  ]
}
```

| 字段 | 含义 |
| --- | --- |
| `from` | 原始方块。支持 `minecraft:oak_log[axis=y]` 等状态，省略的属性不限制。仅在提供 `pos` 时可省略 `from`。 |
| `to` | 必填的替换模型。未填写的属性取该方块的默认值。 |
| `pos` | 仅匹配某个整数坐标 `[x, y, z]`。 |
| `min`、`max` | 和 `from` 一起使用。两个坐标构成长方体，包含边界，不能与 `pos` 同用。省略坐标时匹配整层的同类方块。 |
| `floors` | 可选，支持 `E`、`F1` 至 `F7`、`M1` 至 `M7`。省略时匹配全部副本楼层。 |
| `enabled` | 可选，默认为 `true`。单条规则设为 `false` 后仍会检查语法。 |

规则按文件顺序匹配，第一条命中后停止，不会连锁替换。仅支持普通静态方块模型，跳过空气、流体、含水方块及箱子等有方块实体的方块。文件使用 UTF-8，最多 256 KiB、256 条规则。若出现格式错误、未知字段或不存在的方块，整份规则暂停使用并恢复原画面。修正后再次点击 `Reload JSON` 即可。采用其他区块渲染器的模组可能绕过原版渲染副本。

## Dungeon Blessing

1. 输入 `/ma blessings`，打开默认关闭的 `Blessing display`。初始显示 Power 和 Time。Stone、Life、Wisdom 可以分别开启，每种祝福都能单独设置颜色。`Roman numerals` 可把 14 显示为 XIV。
2. 在 `Stat bonuses` 中选择仅显示等级、力量与暴击伤害或全部属性。隐藏一种祝福的等级行仍会计入属性计算。`Edit HUD` 使用当前祝福预览，没有数据时提供示例。拖动面板调整位置，滚轮缩放，点 `Done` 再点 `Save`。
3. 楼层由客户端识别，F3/M3 及以上计入 20% 增益。按实际情况填写 `Forbidden Blessing` 等级、`Faker bonus (%)` 和 `Paul · Benediction`。三项默认没有加成。`Debug → Paul score bonus` 只影响地牢估分。
4. `Effects` 右边的数值为祝福效果倍率。属性行列出固定值和百分比，先把固定值加到基础属性上，再乘各来源的百分比系数。`Base strength` 填写获得祝福前的力量后，面板会估算最终力量，填 0 隐藏。比如 F6 的 Power IX、Forbidden Blessing IV、其他加成关闭时，1000 点力量约变为 1279.66 点。

模组每 5 个客户端刻优先读取 Tab 页脚里的当前总等级，兼容多行、颜色码、罗马数字和阿拉伯数字。页脚无有效数据时，从 Tab 列表和计分板筛选带 `Blessing of` 的完整条目。重复刷新不会累加。连续 12 次缺失后清空，正常运行约 3 秒，切换楼层或世界时立即重置。属性结果取决于可见的等级和手动填写的加成，服务端取整和其他增益可能造成差异。

## 行为和限制

- 通过 Hypixel 域名、计分板、Tab 列表和英文楼层标识识别 The Catacombs。自定义代理域名、改写面板的其他模组、服务端文案或地图配色变更可能影响识别。
- 使用原项目的 `rooms.json`，共 140 条记录、255 个指纹。只扫描已加载区块。新房间或方块变化可能无法匹配，未识别的房间不会凭空计入已知秘密。地图上的队友位置来自本地可见的玩家实体。
- 面板优先读取服务器显示的分数。带 `~` 的值为估算，假设速度满分，未包含所有加分项。`–` 表示数据不足。270 和 300 提醒只使用读到的分数。疑似 Mimic 房间和 Mimic 击杀分开记录。龙提示跟踪本地已加载的龙实体，不预测分组。
- 装备和衣柜快捷键打开对应菜单，后续选择由玩家手动完成。祝福面板支持拖动，地图和分数面板使用坐标设置。队伍摘要取自本地数据，无需填写 API 密钥。
- [Hypixel 模组规则](https://support.hypixel.net/hc/en-us/articles/6472550754962-Hypixel-Allowed-Modifications)限制自动操作。联机时钓鱼需手动收抛竿。服主没有审核或批准此模组，联机前请核对最新规则，谨慎使用地图扫描和额外标记等功能。
- 本地测试使用模拟副本、26.4 客户端计分板和 Tab 数据，覆盖地牢识别、方块替换与恢复、祝福解析、属性计算、旧配置、自动清理、快捷键录入、冲突、命令分派和界面交互。测试专用的域名模拟和发包计数器只存在于 `src/gametest`，不会进入正式模组。尚未登录 Hypixel 实测，真实副本的数据格式和属性结果仍需在线验证。

## 代码结构

Kotlin 源码位于 `src/main/kotlin/mageaddons`。Fabric 入口 `MageAddons.kt` 负责注册事件和切换世界时的清理。

| 目录 | 职责 |
| --- | --- |
| `client` | 注册内置按键和客户端命令、组合地牢 HUD、应用已确认的设置 |
| `config` | 设置数据、选项和菜单定义、草稿、JSON 读写与旧配置兼容 |
| `ui` | 公共控件、分级设置、快捷键和字幕编辑器 |
| `features/hotkeys` | 按键规范化、规则校验、冷却与命令分派 |
| `features/dungeon` | 地牢状态和计分，地图、祝福、字幕、本地渲染分别位于 `map`、`blessings`、`subtitles`、`visuals` |
| `features/fishing`、`features/combat` | 钓鱼辅助和战斗提示 |
| `core`、`utils` | 楼层、职业、房间等共享数据和客户端读取、绘制工具 |

Java Mixin 位于 `src/main/java/mageaddons/mixins`，只连接 Minecraft 的按键、Tab 和区块渲染入口。单元测试放在 `src/test`，依赖真实客户端和本地世界的交互测试放在 `src/gametest`。

## 开发

使用 JDK 25，在项目根目录执行以下命令。Windows 使用 `gradlew.bat`。

```sh
./gradlew clean build clientPack
./gradlew -PclientTests runClientGameTest
./gradlew -PclientTests -PwithModMenu runClientGameTest
./gradlew runClient
```

第一行运行单元测试，生成 `build/libs/` 下的主模组和 `build/distributions/` 下的安装包。客户端 GameTest 需要图形环境，使用 `build/run/clientGameTest/` 下的临时世界和模拟地图。普通构建不启动游戏。开发依赖版本在 `gradle.properties`，Loader 和游戏版本约束会写入最终 `fabric.mod.json`。

## 参考与致谢

- 设置交互参考 [SkyHanni 配置入口](https://github.com/SkyHanniStudios/SkyHanni/blob/3300a07374fddcff0bb63de07fab77db0adb8dc7/src/main/java/at/hannibal2/skyhanni/config/ConfigGuiManager.kt) 和 [MoulConfig 编辑器](https://github.com/NotEnoughUpdates/MoulConfig/blob/4eaeb73cdaebb083d1d56d310fe1851ded1b7828/common/src/main/java/io/github/notenoughupdates/moulconfig/gui/MoulConfigEditor.java)。
- 祝福识别和展示参考 [Odin 的地牢监听](https://github.com/odtheking/Odin/blob/925f086354c732296fabd362b50d9b74bffef9af/src/main/kotlin/com/odtheking/odin/utils/skyblock/dungeon/DungeonListener.kt) 与 [Blessing Display](https://github.com/odtheking/Odin/blob/925f086354c732296fabd362b50d9b74bffef9af/src/main/kotlin/com/odtheking/odin/features/impl/dungeon/BlessingDisplay.kt)。属性加成和算例参考 [Hypixel SkyBlock Wiki 的 Dungeon Blessing](https://hypixelskyblock.minecraft.wiki/w/Dungeon_Blessing#Calculation)。
- [SkyBlock 版本支持公告](https://hypixel.net/threads/skyblocks-7th-anniversary-skyblock-resource-pack-news.6108272/) 和 [Fabric 26.4 迁移说明](https://fabricmc.net/2026/12/08/264.html)
- [FunnyMap 房间指纹格式](https://github.com/Harry282/FunnyMap/blob/master/src/main/kotlin/funnymap/features/dungeon/ScanUtils.kt) 和 [地图颜色规则](https://github.com/Harry282/FunnyMap/blob/master/src/main/kotlin/funnymap/features/dungeon/DungeonMap.kt)
- [地牢计分参考](https://hypixelskyblock.minecraft.wiki/w/Dungeon_Score)
- 原项目致谢 JetBrains、yqlossclient 和 FunnyMap。保留原项目随附的 LICENSE 和 LICENSE_YQLOSS。安装包中的第三方模组保留各自的许可信息。
