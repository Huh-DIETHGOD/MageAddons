# MageAddons 0.6.2 · Fabric 26.4

这是原有 1.21.1 项目的客户端迁移版，针对 Minecraft Java 版 **26.4 正式版** 构建。项目使用 Mojang 的类名、Java 25 字节码、Kotlin 2.5.0、Gradle 9.8.0 和 Fabric Loom 1.19.7。

## 安装

1. 用 [Fabric 安装器](https://fabricmc.net/use/installer/) 为 Minecraft 26.4 创建 **Fabric Loader 0.20.1** 配置。使用 Java 25，建议选择独立游戏目录。
2. 解压 `MageAddons-0.6.2+mc26.4-fabric.zip`，将其中 `mods/` 下的三个 JAR 放到该实例的 `mods/` 目录。升级时替换旧版 MageAddons，已有的依赖只保留一个兼容 26.4 的版本。不要把整个 ZIP 或 `-sources.jar` 放进 mods。MageAddons 使用原生客户端设置界面，无需额外安装 Cloth Config 或 MoulConfig。若其他模组需要 Cloth Config，请保留它。
3. 启动 Fabric，进世界后输入 `/ma` 打开设置。Minecraft 的按键设置保留「打开设置」和「钓鱼提醒」，默认均未绑定。自定义命令快捷键由模组内的 Hotkeys 页面管理。常规设置在保存后写入实例的 `config/mageaddons.json`，钓鱼开关与模拟 F7 开关不会写入文件。

| 组件 | 构建和测试版本 | 用途 |
| --- | --- | --- |
| MageAddons | 0.6.2+mc26.4 | 主模组 |
| [Fabric API](https://modrinth.com/mod/fabric-api) | 0.169.4+26.4 | 必装 |
| [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin) | 1.14.4+kotlin.2.5.0 | 必装 |
| [Mod Menu](https://modrinth.com/mod/modmenu) | 22.0.0-rc.1 | 可选，未收入安装包 |

## 使用

| 命令 | 功能 |
| --- | --- |
| `/ma`、`/ma config` | 打开分级设置 |
| `/ma blessings` | 直达 Dungeon → Blessing，可预览、拖动和缩放祝福面板 |
| `/ma subtitles` | 直达 Dungeon → Chat Subtitles，管理聊天触发的自定义字幕 |
| `/ma terminals` | 终端解题提示与示例 |
| `/ma dragons` | M7 第五阶段的龙计时、血量和标记 |
| `/ma leap` | Spirit Leap 卡片布局和按键 |
| `/ma hotkeys` | 直达 QOL → Hotkeys，管理按键和命令 |
| `/ma map` | 打开地图设置，Reset HUD 恢复默认位置和缩放 |
| `/ma status` | 查看地图显示状态、楼层检测、地图来源、已识别房间数、已知秘密和墓穴数 |
| `/ma scan` | 重扫当前已加载的整层网格，显示屋顶、未匹配数和通道进度 |
| `/ma af`、`/ma autofisher` | 联机切换咬钩提醒，单人游戏切换自动钓鱼。切换世界后关闭 |
| `/ma help` | 列出常用命令 |

`/mageaddons` 与 `/ma` 等效。界面保留原项目的英文选项。`Debug → Force SkyBlock` 可在本地模拟 F7，普通世界没有真实地牢地图。所有通知均在本机显示。

## 地牢计时和个人最佳成绩

**Dungeon → Message → Personal bests** 默认开启，独立于 Team info。每局结算时，客户端等待约 1.5 秒合并击败、得分和额外统计消息。只有本机看得到这行结果。用 `/ma pb` 查看全部已有记录，或用 `/ma pb m7` 指定楼层。

例如，M7 本次用时 6 分 12 秒，上一次最快为 6 分 17 秒，S+ 最快为 6 分 20 秒。聊天栏会显示

```text
[MageAddons] M7 S+ 304 · Run 6:12 · PB 6:12 NEW! (-0:05) · S+ PB 6:12 NEW! (-0:08)
```

- PB 是该楼层所有通关中用时最短的一局。S+ PB 单独统计 S+ 通关。出现服务器评级时以评级为准，只有总分时以 300 分为界。
- `First!` 表示首次记录，`Tie` 表示追平。负差值表示比原纪录快，正差值表示慢。用时以分、秒显示，服务器提供小数时保留至毫秒。
- 以英文服务器结算消息为准。失败、无法确定是否通关、只有估计时间的局会显示耗时和已有 PB，保留原纪录。`~` 表示最近的计时栏读数或本地估算，`—` 表示无可用数据。直接离开且没有收到结算消息时，放弃这局。模拟 F7 不会生成成绩。
- 数据按 Minecraft 玩家 UUID 和楼层保存于实例目录 `config/mageaddons/personal-bests/<UUID>.json`。只记录启用后本机观察到的成绩。若读取或写入失败，聊天栏提示 `PB unavailable`，错误详情见客户端日志。

## 设置界面

- 点击左侧的 Dungeon 展开或折叠 General、Message、Map、Map Render、P5 Dragons、Blessing、Colors、Score、Run Info、Block Visuals、Chat Subtitles、Terminals、Leap GUI。其余四个一级菜单为 Combat、QOL、Other Features 和 Debug。左右列表可以分别滚动。
- 在右上角输入关键词，例如 `power color`，匹配的分类会保留在左侧。右键单个选项可恢复默认值。颜色支持 RGBA 滑条和 `#AARRGGBB`、`#RRGGBB` 输入。
- `Apply` 确认当前输入，`Save` 保存整页设置，`Cancel` 放弃本次改动。Esc 依次退出编辑、清除搜索，在主界面按 Esc 会保存并返回。0.1.0 保存的位置与开关继续生效。

## 地牢地图

在 **Dungeon → General** 打开 **Map enabled** 和 **Automatic scan**。两项默认开启，升级沿用原设置。进入确认的地牢后，首轮就会遍历当前楼层的整个网格，不需要手持 Magical Map。关闭自动扫描后仍可用 `/ma scan` 手动扫描一次。Boss 阶段暂停扫描，离开或换层会清空本局记录。

- 每隔 32 格取房间中心，从 Y=140 向下读至 Y=12，跳过房顶上方的金块标记。同时计算现代方块名和旧版数字 ID 两种指纹。通过中间的屋顶高度和 Y=69 的方块识别连接处、入口门、凋灵门和血门。多格房间合并统计。
- 客户端每 5 个游戏刻处理新加载的区块，每 20 个游戏刻复查空柱、未匹配的屋顶和门。已识别的房间在本局内保留。服务器地图补充实际网格边界、通道及通关状态，未开启的问号仍可显示已识别的房间名。
- 扫描只读取客户端已经收到的区块，不发包、不请求区块、不修改世界。能否进本立刻显示全图取决于服务器发送范围和客户端保留范围。缺少区块时先显示已有结果，后续自动补扫。未匹配的屋顶仅显示轮廓，不猜测名称、秘密数或地穴数。
- `/ma status` 显示扫描进度。例如 F7 的 `36/36 roofs` 表示 36 个中心格都有屋顶，`60/60 passages checked` 表示 60 个相邻位置都检查过，包含没有门的位置。L 形、长条和方形房间会占用多个格，独立房间总数通常更少。
- 地图与下方统计会自动适应窗口和 GUI 缩放。输入 `/ma map`，点击 **Reset HUD** 再 **Save** 可恢复默认坐标与比例。诊断信息只在本机显示，不输出服务器地址或玩家信息。

| 状态 | 含义 |
| --- | --- |
| pending | 尚未读到的中心区块数量。已发来的区块会自动补扫 |
| empty | 已经读到区块，中心柱还没有有效屋顶 |
| unmatched | 找到屋顶但指纹库暂时没有匹配，继续复查 |
| Server map | 已读取服务器地图，同时保留区块扫描结果 |
| Chunk scan | 已从方块柱获得房间信息，可以在收到服务器地图前显示 |
| Waiting for dungeon map | 已检测到副本信息，尚未收到可辨认的入口区域 |
| Map only | 楼层信息不完整或代理地址无法确认。只有副本信息和有效地图同时出现时才显示地图，不据此启用方块脚本、快捷键、Leap 或其他地牢交互 |
| No floor label / No SkyBlock sidebar or dungeon header | 缺少可确认的楼层或 SkyBlock 信息，请检查其他模组是否改写了计分板或 Tab |
| Disabled in General / Hidden in boss / HUD hidden | 分别检查 General 的地图开关、Map 的 Hide in boss 和 Minecraft 的 F1 |

## Dungeon → Terminals、P5 Dragons 和 Leap GUI

首次安装时三项默认关闭。升级会沿用已有的 Dragon helper 和 Dragon box 开关。打开对应页面后可点 **Preview** 预览当前设置，再点 **Done** 返回并 **Save**。预览使用样例数据，可以在单人世界查看。三个功能在实际游戏中都要求识别到真实地牢，Debug 模拟楼层无法单独启用它们。

### Terminal Solver

在 F7 / M7 打开 **Terminal solver** 后，提示会叠在原版终端格子上。所有操作由玩家完成，提示只读取上方容器，不发送点击、不阻止操作、不改变物品。若另一个模组已接管终端界面，建议只保留一个终端界面功能。

| 题型 | 提示 |
| --- | --- |
| Correct all the panes! | 标出还需点击的红色玻璃板 |
| Click in order! | 绿色为下一格，按数字从小到大点击，可预示 1 到 4 格 |
| Change all to same color! | 九格载入后固定最少点击的目标色。L2 表示左键两次，R1 表示右键一次。关闭 Use right clicks 可只用左键 |
| What starts with… | 标出指定首字母的未选物品 |
| Select all the … items! | 识别颜色及旧版染料名称，跳过已选物品 |
| Click the button on time! | Melody 紫色标目标列，绿色标移动格，对齐时在对应按钮显示 GO |

### Dragon Helper

在 **P5 Dragons** 开启 **Dragon helper**。M7 进入 Boss 战且玩家高度不超过 45 时，按五种龙的火焰粒子位置分别估算约 5 秒的刷新倒计时，重复粒子不会重置倒计时。刷出后按实体跟踪血量。可单独切换计时、血量、实体框、击杀区框和本地刷新提醒，或调整面板大小。打开箱子界面时暂时隐藏面板。服务端卡顿、粒子缺失、实体未加载或错过 Boss 对话都可能影响显示。超时只清掉提示，不计为击杀。

### Leap GUI

打开 **Leap GUI**，在地牢里正常使用 Spirit Leap。识别到传送菜单中的玩家头颅后会显示四张卡片，左上、右上、左下、右下分别对应数字键 1 至 4。可按职业、名字或原始槽位排序。默认 Odin 排序将 Archer 放在左上，Berserk 放在右上，Healer 放在左下，Tank 或 Mage 放在右下，冲突时填补空位。可隐藏名字、调整缩放或关闭数字键。

左键点卡片或手动按一次数字键，模组核对当前楼层、玩家名和槽位后，通过原版菜单提交一次选择。识别为死亡或离线的队友不可选。按 V 可在本次打开期间回到原版，Esc 关闭菜单。只显示已读到的头像，Tab 缺少职业时会显示 Teammate。不会自动使用道具、选择队友或发送队伍聊天。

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
- 保留原项目的 `rooms.json` 中的 140 条记录和 255 个指纹。独立的 `rooms-modern.json` 包含 140 条记录和 273 个无歧义的现代指纹。两份索引描述的房间有重叠，不会相加统计。新房间或方块变化可能无法匹配，未识别的房间不会凭空计入已知秘密。地图上的队友位置来自本地可见的玩家实体。
- 面板优先读取服务器显示的分数。带 `~` 的值为估算，假设速度满分，未包含所有加分项。`–` 表示数据不足。270 和 300 提醒只使用读到的分数。疑似 Mimic 房间和 Mimic 击杀分开记录。龙提示使用粒子和本地已加载的龙实体。
- 装备和衣柜快捷键打开对应菜单，后续选择由玩家手动完成。祝福面板支持拖动，地图和分数面板使用坐标设置。队伍摘要取自本地数据，无需填写 API 密钥。
- [Hypixel 模组规则](https://support.hypixel.net/hc/en-us/articles/6472550754962-Hypixel-Allowed-Modifications)限制自动操作。联机时钓鱼需手动收抛竿。服主没有审核或批准此模组，联机前请核对最新规则，谨慎使用地图扫描和额外标记等功能。
- 全图扫描测试在 26.4 客户端中构造区块、中心柱和测试指纹映射，检查无地图进本、延迟补扫、地图晚到、换层、Boss 暂停以及扫描期间零发包。其他本地测试使用模拟副本、26.4 客户端计分板和 Tab 数据，覆盖地牢识别、分段计分板、多个地图物品、增量更新、回大厅后再进本、不同窗口尺寸、方块替换与恢复、祝福解析、属性计算、旧配置、自动清理、快捷键录入、冲突、命令分派、六类终端、双龙粒子、Leap 选人和界面交互。测试专用的域名模拟和发包计数器只存在于 `src/gametest`，不会进入正式模组。尚未登录 Hypixel 实测，真实副本的数据格式和属性结果仍需在线验证。

## 代码结构

Kotlin 源码位于 `src/main/kotlin/mageaddons`。Fabric 入口 `MageAddons.kt` 负责注册事件和切换世界时的清理。

| 目录 | 职责 |
| --- | --- |
| `client` | 注册内置按键和客户端命令、组合地牢 HUD、应用已确认的设置 |
| `config` | 设置数据、选项和菜单定义、草稿、JSON 读写与旧配置兼容 |
| `ui` | 公共控件、分级设置、快捷键和字幕编辑器 |
| `features/hotkeys` | 按键规范化、规则校验、冷却与命令分派 |
| `features/dungeon` | 地牢状态和计分，地图、祝福、字幕、本地渲染分别位于 `map`、`blessings`、`subtitles`、`visuals` |
| `features/dungeon/terminals`、`dragons`、`leap` | 终端题型与标记、龙状态与 HUD、传送队友与卡片 |
| `features/fishing`、`features/combat` | 钓鱼辅助和战斗提示 |
| `core`、`utils` | 楼层、职业、房间等共享数据和客户端读取、绘制工具 |

Java Mixin 位于 `src/main/java/mageaddons/mixins`，连接 Minecraft 的按键、Tab、容器界面、地图与粒子接收和区块渲染入口。单元测试放在 `src/test`，依赖真实客户端和本地世界的交互测试放在 `src/gametest`。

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
- 参考 Odin 的 [Leap Menu](https://github.com/odtheking/Odin/blob/925f086354c732296fabd362b50d9b74bffef9af/src/main/kotlin/com/odtheking/odin/features/impl/dungeon/LeapMenu.kt)、[终端类型](https://github.com/odtheking/Odin/blob/925f086354c732296fabd362b50d9b74bffef9af/src/main/kotlin/com/odtheking/odin/utils/skyblock/dungeon/terminals/TerminalTypes.kt) 和 [M7 龙位置与粒子条件](https://github.com/odtheking/Odin/blob/925f086354c732296fabd362b50d9b74bffef9af/src/main/kotlin/com/odtheking/odin/features/impl/boss/WitherDragonsEnum.kt)。MageAddons 独立实现界面与状态管理，无需安装 Odin。
- 顶部扫描参考 [Odin WorldScan](https://github.com/odtheking/Odin/blob/925f086354c732296fabd362b50d9b74bffef9af/src/main/kotlin/com/odtheking/odin/features/impl/dungeon/map/WorldScan.kt)。现代指纹取自 [Odin 房间数据](https://github.com/odtheking/Odin/blob/925f086354c732296fabd362b50d9b74bffef9af/src/main/resources/assets/odin/rooms.json)，版权归 odtheking，BSD 3-Clause 许可见 [LICENSE_ODIN](LICENSE_ODIN)。转换时移除 shape，将 maxSecrets 改名为 secrets，并剔除同时指向 Ice Fill 和 Withermancer 的指纹 `1140917779`。无需安装 Odin，运行时不联网下载数据。
- 地图修复参考 [Odin 的楼层识别](https://github.com/odtheking/Odin/blob/main/src/main/kotlin/com/odtheking/odin/utils/skyblock/dungeon/DungeonListener.kt)、[Odin 的地图采样](https://github.com/odtheking/Odin/blob/main/src/main/kotlin/com/odtheking/odin/features/impl/dungeon/map/MapScan.kt)、[SkyHanni 的计分板分隔符处理](https://github.com/hannibal002/SkyHanni/blob/beta/src/main/java/at/hannibal2/skyhanni/data/ScoreboardData.kt) 和 [Magical Map 说明](https://hypixelskyblock.minecraft.wiki/w/Magical_Map)。
- 祝福识别和展示参考 [Odin 的地牢监听](https://github.com/odtheking/Odin/blob/925f086354c732296fabd362b50d9b74bffef9af/src/main/kotlin/com/odtheking/odin/utils/skyblock/dungeon/DungeonListener.kt) 与 [Blessing Display](https://github.com/odtheking/Odin/blob/925f086354c732296fabd362b50d9b74bffef9af/src/main/kotlin/com/odtheking/odin/features/impl/dungeon/BlessingDisplay.kt)。属性加成和算例参考 [Hypixel SkyBlock Wiki 的 Dungeon Blessing](https://hypixelskyblock.minecraft.wiki/w/Dungeon_Blessing#Calculation)。
- [SkyBlock 版本支持公告](https://hypixel.net/threads/skyblocks-7th-anniversary-skyblock-resource-pack-news.6108272/) 和 [Fabric 26.4 迁移说明](https://fabricmc.net/2026/12/08/264.html)
- [FunnyMap 房间指纹格式](https://github.com/Harry282/FunnyMap/blob/master/src/main/kotlin/funnymap/features/dungeon/ScanUtils.kt) 和 [地图颜色规则](https://github.com/Harry282/FunnyMap/blob/master/src/main/kotlin/funnymap/features/dungeon/DungeonMap.kt)
- [地牢计分参考](https://hypixelskyblock.minecraft.wiki/w/Dungeon_Score)
- 原项目致谢 JetBrains、yqlossclient 和 FunnyMap。保留原项目随附的 LICENSE 和 LICENSE_YQLOSS。安装包中的第三方模组保留各自的许可信息。
