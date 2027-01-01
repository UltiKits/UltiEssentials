# Changelog

All notable changes to this project are documented in this file.
Format based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

本文件记录本项目的所有重要更改，格式基于 [Keep a Changelog](https://keepachangelog.com/en/1.1.0/)。

## [5.1.1] - 2027-01-01

Requires UltiTools-API 7.15.0 or later. When a player joins or leaves, everyone online now sees the updated player count in the Tab header and footer. Custom colors and the `%online%` and `%max%` placeholders still work. If another plugin manages the Tab header or footer, set `features.tab-bar.enabled` to `false` to prevent UltiEssentials from overwriting it on joins and quits.

需要 UltiTools-API 7.15.0 或更高版本。玩家加入或退出后，所有在线玩家的 Tab 栏页眉和页脚都会刷新人数。自定义颜色、`%online%` 和 `%max%` 占位符照旧生效。如果由其他插件管理 Tab 栏页眉或页脚，请将 `features.tab-bar.enabled` 设为 `false`，避免 UltiEssentials 在玩家进出时覆盖其内容。

## [5.1.0] - 2027-01-01

Requires UltiTools-API 7.15.0 or later. To upgrade from 5.0.0, stop the server, back up your settings and data, replace the UltiEssentials JAR and start the server. No settings or saved data need to change. For earlier versions, read the 5.0.0 section first.

The read-only `/armorsee` panel now labels all five equipment slots and shows “None” for empty slots. Hover over an item for details. If the dialog cannot open, a read-only chest opens instead.

### Known limitations

The `/armorsee` panel currently shows English names for items without custom names. Hover over an item to see its name in your client’s language.

### New translation keys

`essentials.armorsee.helmet`, `essentials.armorsee.chestplate`, `essentials.armorsee.leggings`, `essentials.armorsee.boots`, `essentials.armorsee.offhand`, `essentials.armorsee.none`, `essentials.armorsee.durability`, `essentials.armorsee.unbreakable`

### 中文

需要 UltiTools-API 7.15.0 或更高版本。从 5.0.0 升级时，请停服、备份设置和数据、替换 UltiEssentials JAR，然后启动服务器。设置和已保存的数据无需改动。从更早版本升级请先阅读 5.0.0 一节。

`/armorsee` 只读面板现在会标明五个装备位置，空位显示“无”。悬停可查看物品详情。对话框打不开时改用只读箱子。

### 已知限制

`/armorsee` 面板中没有自定义名称的物品暂时显示英文名。悬停可查看玩家客户端语言对应的物品名。

### 新增翻译键

`essentials.armorsee.helmet`, `essentials.armorsee.chestplate`, `essentials.armorsee.leggings`, `essentials.armorsee.boots`, `essentials.armorsee.offhand`, `essentials.armorsee.none`, `essentials.armorsee.durability`, `essentials.armorsee.unbreakable`

## [5.0.0] - 2026-12-31

Requires UltiTools-API 7.15.0 or later. Stop the server, back up your settings and data, replace the UltiTools and UltiEssentials JARs, then start the server. Upgrading from 4.0.2 requires no changes to module settings or saved data. If upgrading from before 4.0.2, first read the sections below for versions newer than yours, in order.

1. [2.0.0](https://github.com/UltiKits/UltiEssentials/blob/v5.0.0/CHANGELOG.md#200---2026-10-21)
2. [3.0.0](https://github.com/UltiKits/UltiEssentials/blob/v5.0.0/CHANGELOG.md#300---2026-12-07)
3. [4.0.0](https://github.com/UltiKits/UltiEssentials/blob/v5.0.0/CHANGELOG.md#400---2026-12-24)
4. [4.0.1](https://github.com/UltiKits/UltiEssentials/blob/v5.0.0/CHANGELOG.md#401---2026-12-25)
5. [4.0.2](https://github.com/UltiKits/UltiEssentials/blob/v5.0.0/CHANGELOG.md#402---2026-12-25)

### Choosing a destination

- In `/homes` and `/warps`, click a home or a warp you can access to teleport. Each page shows up to eight destinations. Hover to see the full name, world and coordinates. If your client cannot display dialogs, use `/home <name>` or `/warp <name>` to teleport.
- Clicks call the teleport service directly. If another plugin restricts travel by blocking commands, have it check teleport events too. As in previous versions, revoking permission after the countdown starts does not cancel the teleport ([#166](https://github.com/UltiKits/UltiEssentials/issues/166)).

### Optional resource pack

Once someone opens a panel or dialog on the server for the first time, eligible players may see an optional resource pack prompt the next time they join. Players who decline can still use plain dialogs. To disable panels and the prompt, set `mode` under `dialog-panel` to `"off"` in `plugins/UltiTools/config.yml`, then run `/ul reload`. Add the section if your older configuration lacks it.

### Custom translations

This version adds the dialog keys `essentials.destinations.{warps,count,limit,previous,next,close,hint,failed}`. Changes to `essentials.homes.{layout,entry}` and `essentials.warps.{header,entry,total}` do not affect dialogs.

### 升级说明

需要 UltiTools-API 7.15.0 或更高版本。请先停服并备份配置和数据，再替换 UltiTools 和 UltiEssentials 的 JAR，然后启动服务器。从 4.0.2 升级无需修改模块配置或已保存的数据。从 4.0.2 以前的版本升级时，请先按顺序阅读下列更新日志中比当前版本新的各节。

1. [2.0.0](https://github.com/UltiKits/UltiEssentials/blob/v5.0.0/CHANGELOG.md#200---2026-10-21)
2. [3.0.0](https://github.com/UltiKits/UltiEssentials/blob/v5.0.0/CHANGELOG.md#300---2026-12-07)
3. [4.0.0](https://github.com/UltiKits/UltiEssentials/blob/v5.0.0/CHANGELOG.md#400---2026-12-24)
4. [4.0.1](https://github.com/UltiKits/UltiEssentials/blob/v5.0.0/CHANGELOG.md#401---2026-12-25)
5. [4.0.2](https://github.com/UltiKits/UltiEssentials/blob/v5.0.0/CHANGELOG.md#402---2026-12-25)

### 选择传送目的地

- 在 `/homes` 或 `/warps` 中点击家或有权访问的传送点即可传送。每页最多显示 8 个目的地，悬停可查看完整名称、世界和坐标。如果客户端无法显示对话框，仍可使用 `/home <名称>` 和 `/warp <名称>` 传送。
- 点击目的地会直接调用传送服务。如果其他插件通过拦截命令限制传送，请让它同时检查传送事件。与以前的版本一样，倒计时开始后撤销权限不会取消传送（[#166](https://github.com/UltiKits/UltiEssentials/issues/166)）。

### 可选材质包

服务器上首次有人打开组件页或对话框后，符合条件的玩家再次进服时可能看到材质包提示。拒绝后仍可使用普通对话框。要关闭组件页和提示，请在 `plugins/UltiTools/config.yml` 中将 `dialog-panel` 下的 `mode` 设为 `"off"`。如果旧配置中没有这一节，请自行添加。保存后执行 `/ul reload`。

### 自定义翻译

本版新增对话框翻译键 `essentials.destinations.{warps,count,limit,previous,next,close,hint,failed}`。修改 `essentials.homes.{layout,entry}` 和 `essentials.warps.{header,entry,total}` 不影响对话框。

## [4.0.2] - 2026-12-25

Requires UltiTools-API 7.8.0 or later. To update from 4.0.1, replace the module JAR and restart the server; no configuration or data changes are needed. When updating from an older version, first read each of these changelog sections that is newer than your version, in this order:

1. [2.0.0](https://github.com/UltiKits/UltiEssentials/blob/v4.0.2/CHANGELOG.md#200---2026-10-21)
2. [3.0.0](https://github.com/UltiKits/UltiEssentials/blob/v4.0.2/CHANGELOG.md#300---2026-12-07)
3. [4.0.0](https://github.com/UltiKits/UltiEssentials/blob/v4.0.2/CHANGELOG.md#400---2026-12-24)
4. [4.0.1](https://github.com/UltiKits/UltiEssentials/blob/v4.0.2/CHANGELOG.md#401---2026-12-25)

需要 UltiTools-API 7.8.0 或更高版本。从 4.0.1 升级时，替换模块 JAR 并重启服务器即可，不用改配置或数据。从更早的版本升级时，请先按顺序阅读下列更新日志中比你当前版本新的各节：

1. [2.0.0](https://github.com/UltiKits/UltiEssentials/blob/v4.0.2/CHANGELOG.md#200---2026-10-21)
2. [3.0.0](https://github.com/UltiKits/UltiEssentials/blob/v4.0.2/CHANGELOG.md#300---2026-12-07)
3. [4.0.0](https://github.com/UltiKits/UltiEssentials/blob/v4.0.2/CHANGELOG.md#400---2026-12-24)
4. [4.0.1](https://github.com/UltiKits/UltiEssentials/blob/v4.0.2/CHANGELOG.md#401---2026-12-25)

What server owners will notice after updating:

- With `features.ban.enabled` on, if the database goes down while the server is running, nobody can join until it is back, including players who are not banned. After that, players just reconnect; this needs no server restart.

升级后服主会看到的变化：

- `features.ban.enabled` 开启时，如果服务器运行期间数据库中断，恢复前谁都进不来，没有被封禁的玩家也一样。恢复后玩家重新连接即可，这种情况不用重启服务器。

### Fixed

- A banned player can no longer join while the ban lookup fails. If the player or the IP lookup fails, the login is refused with "The server cannot complete your login right now. Please try again in a few minutes.", and the console logs one line with the player name and the reason. If the database stops responding in the middle of a lookup, the server may instead end the login with its own timeout message after about 30 seconds ([UltiKits/UltiEssentials#153](https://github.com/UltiKits/UltiEssentials/issues/153)).
- 封禁查询失败时，被封禁的玩家不能再进服。玩家或 IP 任一查询失败，都会拒绝登录并提示“服务器暂时无法完成登录，请过几分钟再试。”，控制台记录一行，写明玩家名和原因。如果数据库在查询途中停止响应，服务器可能在约 30 秒后按登录超时断开，玩家看到的是服务器自己的超时提示（[UltiKits/UltiEssentials#153](https://github.com/UltiKits/UltiEssentials/issues/153)）。

## [4.0.1] - 2026-12-25

Requires UltiTools-API 7.8.0 or later. When updating from a version before 4.0.0, first read each of these changelog sections that is newer than your version, in this order:

1. [2.0.0](https://github.com/UltiKits/UltiEssentials/blob/v4.0.1/CHANGELOG.md#200---2026-10-21)
2. [3.0.0](https://github.com/UltiKits/UltiEssentials/blob/v4.0.1/CHANGELOG.md#300---2026-12-07)
3. [4.0.0](https://github.com/UltiKits/UltiEssentials/blob/v4.0.1/CHANGELOG.md#400---2026-12-24)

需要 UltiTools-API 7.8.0 或更高版本。从 4.0.0 以前的版本升级时，请先按顺序阅读下列更新日志中比你当前版本新的各节：

1. [2.0.0](https://github.com/UltiKits/UltiEssentials/blob/v4.0.1/CHANGELOG.md#200---2026-10-21)
2. [3.0.0](https://github.com/UltiKits/UltiEssentials/blob/v4.0.1/CHANGELOG.md#300---2026-12-07)
3. [4.0.0](https://github.com/UltiKits/UltiEssentials/blob/v4.0.1/CHANGELOG.md#400---2026-12-24)

What server owners will notice after updating:

- The death penalty message can show smaller amounts than before, or not appear at all. It now names only the money and experience actually taken. The penalty itself is unchanged.
- Players who hold both `ultiessentials.home.unlimited` and a numbered limit such as `ultiessentials.home.max.100`, operators included, can now set any number of homes. To limit such a player, take `ultiessentials.home.unlimited` away; for an operator, set it to `false` in your permissions plugin.
- If you customized `essentials.homes.layout` or `essentials.home.count` in `plugins/UltiTools/pluginConfig/UltiEssentials/messages/`, change `<max:'0'>` to `<max>` in the first and `<maximum:'0'>` to `<maximum>` in the second, then run `/ul reload UltiEssentials`. If you leave them, players still see the right text, but the console logs a warning once per message and language, counting regional variants such as `en-US` and `en-GB` separately, when an unlimited limit is shown: `Invalid format for ultiessentials:essentials.homes.layout in en-US, argument max`, or the same for `essentials.home.count` and `maximum`.

升级后服主会看到的变化：

- 死亡惩罚提示里的数字可能比以前小，也可能不再出现：现在只写实际扣除的金币和经验。惩罚本身没有变化。
- 同时拥有 `ultiessentials.home.unlimited` 和带数字的上限（例如 `ultiessentials.home.max.100`）的玩家，包括 OP，现在可以设置任意数量的家。想限制这类玩家，请收回 `ultiessentials.home.unlimited`；对 OP 则需在权限插件里把它设为 `false`。
- 如果在 `plugins/UltiTools/pluginConfig/UltiEssentials/messages/` 里自定义过 `essentials.homes.layout` 或 `essentials.home.count`，请把前者的 `<max:'0'>` 改成 `<max>`，后者的 `<maximum:'0'>` 改成 `<maximum>`，然后执行 `/ul reload UltiEssentials`。不改的话玩家看到的文字仍然正确，但显示不限数量的上限时，控制台会按每条消息、每种语言记录一次警告（`en-US` 和 `en-GB` 这类地区变体分别计算）：`Invalid format for ultiessentials:essentials.homes.layout in en-US, argument max`；`essentials.home.count` 对应的参数是 `maximum`。

### Fixed

- The death penalty message now shows only the money and experience actually taken. A part is left out when the economy plugin refuses the withdrawal or the death drops no experience, and no message is sent when nothing was taken ([#154](https://github.com/UltiKits/UltiEssentials/issues/154), [#157](https://github.com/UltiKits/UltiEssentials/issues/157)).
- 死亡惩罚提示现在只显示实际扣除的金币和经验。经济插件拒绝扣款或死亡没有掉落经验时，不再显示对应部分；什么都没扣时不发送提示（[#154](https://github.com/UltiKits/UltiEssentials/issues/154)、[#157](https://github.com/UltiKits/UltiEssentials/issues/157)）。
- `ultiessentials.home.unlimited` now takes effect when the player also holds a numbered home limit, as operators do. Before, the highest numbered limit applied ([#155](https://github.com/UltiKits/UltiEssentials/issues/155)).
- 玩家同时拥有带数字的家数量上限时（例如 OP），`ultiessentials.home.unlimited` 现在会生效，此前会按最高的数字上限计算（[#155](https://github.com/UltiKits/UltiEssentials/issues/155)）。
- `/homes` and `/sethome` now show an unlimited home limit as "unlimited" instead of `2147483647` ([#155](https://github.com/UltiKits/UltiEssentials/issues/155)).
- `/homes` 和 `/sethome` 现在把不限数量的家上限显示为“无限”，不再显示 `2147483647`（[#155](https://github.com/UltiKits/UltiEssentials/issues/155)）。
- Corrected the 4.0.0 upgrade notes: the command that needs a full player name is `/gm`, not `/gamemode` ([#156](https://github.com/UltiKits/UltiEssentials/issues/156)).
- 更正 4.0.0 升级说明：需要填写完整玩家名的命令是 `/gm`，不是 `/gamemode`（[#156](https://github.com/UltiKits/UltiEssentials/issues/156)）。

## [4.0.0] - 2026-12-24

### Upgrade notes

- Update UltiTools-API to 7.8.0 before replacing the module JAR.
- 请先把 UltiTools-API 更新到 7.8.0，再替换模块 JAR。
- On JSON storage, UltiTools-API no longer opens a home, warp, ban or lock table containing a file whose name does not match its record, such as a hand-made `<id>-copy.json`, and this module then does not load. Before upgrading, stop the server, copy the whole `plugins/UltiTools/data/UltiEssentials/` folder as a backup, and move such files out of it.
- 使用 JSON 存储时，若家、传送点、封禁或箱锁数据目录中有文件名与记录不符的文件（例如手动复制的 `<id>-copy.json`），UltiTools-API 会拒绝打开该表，本模块也不会加载。升级前请先停服，完整复制 `plugins/UltiTools/data/UltiEssentials/` 文件夹作为备份，再将这类文件移出目录。
- `/fly`, `/heal`, `/feed`, `/gm`, `/invsee`, `/endersee`, `/armorsee`, `/tpa` and `/tpahere` now need the full name of an online player (upper or lower case does not matter). Change scripts and menus that use a shortened name, which could hit another player ([#117](https://github.com/UltiKits/UltiEssentials/issues/117)).
- `/fly`、`/heal`、`/feed`、`/gm`、`/invsee`、`/endersee`、`/armorsee`、`/tpa` 和 `/tpahere` 现在需要填写在线玩家的完整名字（不区分大小写）。请修改使用简写的脚本和菜单，简写以前可能作用到别的玩家（[#117](https://github.com/UltiKits/UltiEssentials/issues/117)）。
- `/ban` and `/tempban` now refuse a player who has never joined this server, so a name can no longer be banned in advance ([#116](https://github.com/UltiKits/UltiEssentials/issues/116)).
- `/ban` 和 `/tempban` 现在会拒绝从未进入过本服的玩家，因此不能再预先封禁某个名字（[#116](https://github.com/UltiKits/UltiEssentials/issues/116)）。
- When you also use UltiMail, install UltiMail 4.0.0 or later; UltiMail 3.0.0 also claims `/recall`.
- 同时使用 UltiMail 时，请安装 UltiMail 4.0.0 或更高版本；UltiMail 3.0.0 也会占用 `/recall`。

### Changed

- `/tempban` now refuses a duration that ends without a unit, such as `1h30`, or that is too large. Before, the ban could be shorter than intended. Write `1h30m` instead ([#139](https://github.com/UltiKits/UltiEssentials/issues/139), [#145](https://github.com/UltiKits/UltiEssentials/issues/145)).
- `/tempban` 现在会拒绝结尾缺少单位（如 `1h30`）或过大的时长，此前封禁可能比预期短。请写成 `1h30m`（[#139](https://github.com/UltiKits/UltiEssentials/issues/139)、[#145](https://github.com/UltiKits/UltiEssentials/issues/145)）。
- On a new installation, no spawn world is set: the server decides where players join and respawn, so beds and respawn anchors work. An existing `config/spawn.yml` keeps its setting ([#113](https://github.com/UltiKits/UltiEssentials/issues/113)).
- 新安装默认不指定出生点世界，进服和重生位置由服务器决定，床和重生锚可以正常使用。已有的 `config/spawn.yml` 保持原设置（[#113](https://github.com/UltiKits/UltiEssentials/issues/113)）。
- Ban reasons can contain several words without quotes ([#118](https://github.com/UltiKits/UltiEssentials/issues/118)).
- 封禁理由可以直接写多个词，不用加引号（[#118](https://github.com/UltiKits/UltiEssentials/issues/118)）。

### Compatibility

- Requires UltiTools-API 7.8.0 or later. An older framework refuses to load this build.
- 需要 UltiTools-API 7.8.0 或更高版本。旧版框架会拒绝加载此版本。
- If the sender can run a command but lacks permission for a branch, such as `/fly <player>`, the reply now names the missing permission instead of reporting an unknown command. This resolves the 3.0.0 limitation ([UltiKits/UltiTools-Reborn#1216](https://github.com/UltiKits/UltiTools-Reborn/issues/1216)).
- 有命令权限但缺少分支权限（例如 `/fly <player>`）时，回复现在会指出缺少的权限，不再提示未知命令。3.0.0 的这项限制已解除（[UltiKits/UltiTools-Reborn#1216](https://github.com/UltiKits/UltiTools-Reborn/issues/1216)）。
- A negative `features.wild.cooldown` still refuses the module at load, but the framework no longer adds missing settings to `essentials.yml` before refusing.
- `features.wild.cooldown` 为负数时仍拒绝加载模块，但框架不再在拒绝前向 `essentials.yml` 补写缺失的设置。

### Fixed

- `/wild` no longer puts players outside the world border or on top of the Nether roof ([#114](https://github.com/UltiKits/UltiEssentials/issues/114), [#115](https://github.com/UltiKits/UltiEssentials/issues/115)).
- `/wild` 不再把玩家传送到世界边界外或下界顶层上方（[#114](https://github.com/UltiKits/UltiEssentials/issues/114)、[#115](https://github.com/UltiKits/UltiEssentials/issues/115)）。
- A teleport cancelled by another plugin is now reported as failed instead of successful, and a teleport request stays open so it can be accepted again until it expires ([#121](https://github.com/UltiKits/UltiEssentials/issues/121)).
- 被其他插件取消的传送现在提示失败，不再提示成功；传送请求会保留，过期前可以再次接受（[#121](https://github.com/UltiKits/UltiEssentials/issues/121)）。
- `/tpaccept` now checks again whether teleports between worlds are allowed ([#127](https://github.com/UltiKits/UltiEssentials/issues/127)).
- `/tpaccept` 现在会再次检查是否允许跨世界传送（[#127](https://github.com/UltiKits/UltiEssentials/issues/127)）。
- `/unban` finds a player's ban whatever the capitalization of the name ([#120](https://github.com/UltiKits/UltiEssentials/issues/120)).
- `/unban` 查找封禁时不再区分名字大小写（[#120](https://github.com/UltiKits/UltiEssentials/issues/120)）。
- Tab completion now offers visible players, game modes and your own homes, puts quotes around warp names with spaces, and no longer suggests IP addresses for `/unban` ([#98](https://github.com/UltiKits/UltiEssentials/issues/98), [#119](https://github.com/UltiKits/UltiEssentials/issues/119), [#128](https://github.com/UltiKits/UltiEssentials/issues/128)).
- Tab 补全现在会给出可见的玩家、游戏模式和自己的家，给含空格的传送点名加上引号，`/unban` 不再提示 IP 地址（[#98](https://github.com/UltiKits/UltiEssentials/issues/98)、[#119](https://github.com/UltiKits/UltiEssentials/issues/119)、[#128](https://github.com/UltiKits/UltiEssentials/issues/128)）。
- Name prefixes: two players can no longer end up sharing one title, a reload no longer removes other members from a prefix team, and prefixes come back after a team is recreated ([#122](https://github.com/UltiKits/UltiEssentials/issues/122), [#129](https://github.com/UltiKits/UltiEssentials/issues/129), [#130](https://github.com/UltiKits/UltiEssentials/issues/130), [#144](https://github.com/UltiKits/UltiEssentials/issues/144)).
- 名字前缀：两名玩家不会再共用同一个称号；重载不再把其他成员移出前缀队伍；队伍被重建后前缀会恢复（[#122](https://github.com/UltiKits/UltiEssentials/issues/122)、[#129](https://github.com/UltiKits/UltiEssentials/issues/129)、[#130](https://github.com/UltiKits/UltiEssentials/issues/130)、[#144](https://github.com/UltiKits/UltiEssentials/issues/144)）。
- Dying during a `/home` or `/warp` countdown now ends it. The countdown does not resume after respawn, and a new one can start at once.
- 在 `/home` 或 `/warp` 倒计时中死亡会结束倒计时。重生后不会继续传送，并可立即重新开始。

## [3.0.0] - 2026-12-07

### Compatibility

- Migrates to UltiTools-API 7.1.0. If installed, PlaceholderAPI must be 2.12.3 or newer. Copy custom entries from the old `lang/` files to `messages/<locale>.yml` using the [migration reference](docs/migration-6x-to-7x.md); they are not imported automatically. Shipped interface text is resolved when displayed, without rewriting the administrator's layout configuration.
- The built-in `say` schedule uses `fallback-language` without changing the saved list. Older lists containing the `broadcast` example still run as written; replace `broadcast` with `say` manually if your server does not provide it.
- Empty completion results no longer fall back to online player names. `/unban` suggests only matching active bans, including at the console.
- 补全无候选时不再回退到在线玩家名。`/unban` 只建议匹配的有效封禁，控制台也是如此。
- If the sender can run a command but lacks permission for a branch, the framework may show an unknown-command reply and help instead of naming the missing permission. The action is still refused ([UltiKits/UltiTools-Reborn#1216](https://github.com/UltiKits/UltiTools-Reborn/issues/1216)).
- 有命令权限但缺少分支权限时，框架可能显示未知命令及帮助，而不指出缺少哪项权限。操作仍会被拒绝（[UltiKits/UltiTools-Reborn#1216](https://github.com/UltiKits/UltiTools-Reborn/issues/1216)）。
- The server console gets Paper's `Unknown or incomplete command. See below for error` for player-only commands, instead of the old in-game-only reply. These commands still cannot run from the console.
- 控制台运行仅限玩家的命令时，Paper 会返回 `Unknown or incomplete command. See below for error`，不再提示只能在游戏中使用。这些命令仍不能在控制台执行。
- The framework now treats a double-quoted multi-word value as one command argument. For example, `/ban <player> "griefing twice"` stores `griefing twice` as the reason.
- 框架现在将双引号内含空格的内容视为一个命令参数。例如，`/ban <player> "griefing twice"` 保存的原因是 `griefing twice`。
- UltiTools-API 7.1.0 queues `/upm uninstall` until the next restart. UltiEssentials stays active while the uninstall is pending and still cleans up its tasks, sidebar, name prefixes and vanish state at shutdown.
- `/invsee` and `/endersee` deliberately keep their native Paper inventory windows. The public UltiTools UI in 7.1.0 cannot bind an existing player inventory; keeping the native windows lets the target and administrator see each other's edits immediately.
- `/invsee` 和 `/endersee` 有意保留 Paper 原生背包窗口。UltiTools 7.1.0 的公开界面 API 无法绑定玩家现有背包；保留原生窗口可以让目标玩家和管理员立即看到对方的改动。

### Fixed

- The quit-time close of other players' `/endersee` windows now runs at `MONITOR` priority, after every other plugin's quit listeners, so a window another plugin opens on the quitting player's ender chest during the same quit is closed too ([#105](https://github.com/UltiKits/UltiEssentials/issues/105)).
- 玩家下线时关闭其他人 `/endersee` 窗口的步骤改在 `MONITOR` 优先级执行，排在其他插件的下线监听之后；其他插件在同一次下线过程中为该玩家末影箱打开的窗口也会被关闭（[#105](https://github.com/UltiKits/UltiEssentials/issues/105)）。
- Disconnecting while an administrator has `/endersee` open now closes every other viewer's ender chest window during `PlayerQuitEvent` before player data is saved, preventing post-quit item duplication or loss.
- 玩家下线时，若管理员仍打开着 `/endersee` 窗口，会在 `PlayerQuitEvent` 中于玩家数据存盘前自动关闭其他查看者的末影箱视图，防止下线后继续操作导致的物品复制或丢失。
- Disconnecting during a `/home` or `/warp` countdown cancels the pending teleport. After reconnecting, players can start a new teleport without restarting the server.
- 在 `/home` 或 `/warp` 倒计时中下线会取消待处理的传送。玩家重连后可直接重新传送，无需重启服务器。
- Fixed a 6.x item duplication bug: `/armorsee` now shows equipment in a read-only 9-slot window. The helmet-to-boots order, off-hand slot, permission and self-inspection are unchanged. `/invsee` and `/endersee` still edit the target's live inventories.
- 修复 6.x 的物品复制缺陷：`/armorsee` 的 9 格装备窗口现在只读。装备顺序、副手位置、权限及查看自己的行为不变。`/invsee` 和 `/endersee` 仍可编辑目标的实际背包。
- Fixed a 6.x item loss bug: with `features.deathpunish.item.keep-other: true`, items not selected to drop and whitelisted items stay with the player on respawn. Each eligible stack still gets its own roll. `keep-other: false` is unchanged.
- 修复 6.x 的物品丢失缺陷：`features.deathpunish.item.keep-other: true` 时，未选中掉落的物品及白名单物品会随玩家重生。每个符合条件的堆叠仍单独抽取。`keep-other: false` 的行为不变。
- Fixed a 6.x lock loss bug: a chest stays locked when another plugin cancels its break. On a confirmed break, only the broken block's lock is removed, including when that block was one half of a double chest.
- 修复 6.x 的箱锁丢失缺陷：其他插件取消破坏后，箱锁仍保留。确认破坏后只删除被破坏方块的锁，双箱也只删被破坏的那一半。

## [2.0.0] - 2026-10-21

### Changed

- This module raises `api-version` in `plugin.yml` from `620` in the released v1.0.0 to `630`,
  so it loads only on UltiTools 6.3.0 or later. Its `/wild` cooldown uses a framework feature new in 6.3.0; on an older UltiTools
  it would load with no cooldown at all, silently, so it now refuses to load there instead
  (UltiKits/UltiEssentials#27, UltiKits/UltiTools-Reborn#531).
  **Upgrade UltiTools to 6.3.0 before replacing this module's JAR.**
- 本模块 `plugin.yml` 的 `api-version` 从已发布 v1.0.0 的 `620` 升至 `630`，因此只能在 UltiTools 6.3.0 及以上版本加载。其 `/wild` 冷却使用了
  6.3.0 新增的框架功能；在旧版 UltiTools 上它会在没有任何冷却的情况下静默加载，因此现在改为直接拒绝加载
  （UltiKits/UltiEssentials#27、UltiKits/UltiTools-Reborn#531）。
  **请先将 UltiTools 升级至 6.3.0，再替换本模块的 JAR。**

- `plugin.yml` now declares `identify-string: ultiessentials`, the key of this module's entry in the
  UltiCloud catalogue. The framework's update check and `/upm update` skip a module that does not
  declare it, so this module now takes part in both: a later published version carrying the same key
  is reported at startup and can be installed with `/upm update` (UltiKits/UltiTools-Reborn#474).
- `plugin.yml` 现在声明 `identify-string: ultiessentials`，即本模块在 UltiCloud 模块目录中的条目键。框架的更新检查和
  `/upm update` 会跳过未声明该键的模块，因此本模块现在会参与两者：带有同一键的更高发布版本会在启动时提示，
  并可用 `/upm update` 安装（UltiKits/UltiTools-Reborn#474）。

- `/ban`, `/banlist` and `/scoreboard` deliberately take over the vanilla commands of the same name, as
  the maintainer decided; this is now stated in the documentation. The vanilla commands stay reachable as
  `minecraft:ban`, `minecraft:banlist` and `minecraft:scoreboard` (UltiKits/UltiEssentials#61).
- `/ban`、`/banlist`、`/scoreboard` 按维护者决定有意接管同名原版命令，现已写入文档；原版命令仍可用 `minecraft:ban`、
  `minecraft:banlist`、`minecraft:scoreboard` 调用（UltiKits/UltiEssentials#61）。
- Changed: message and title settings in `config/essentials.yml` (the scoreboard title and lines, the
  scheduled-command text and the death-punishment command text), `config/tabbar.yml` (the tab-list
  header and footer) and `config/motd.yml` (the two MOTD lines) are written in the server's language
  when the module starts, and the file is what the module shows. A setting that is still built-in
  text — in any language, or a default an earlier version shipped — follows `language`: it is
  rewritten when the module starts or after `/ul reload`. A setting you edited is kept. To keep a
  built-in text but stop it following `language`, change at least one character. An edit of the
  extracted language file no longer flows into these settings — customise them in the config file
  instead; released versions never read these keys from the language file, so this is no regression.
  A blank scoreboard title is refused at load, exactly as every released version (`@NotEmpty`); a
  blank `features.scoreboard.lines`, `tabbar.header` or `tabbar.footer` is kept blank and shows
  nothing, exactly as every released version.
- 变更：`config/essentials.yml`（计分板标题与内容、定时命令文字、死亡惩罚命令文字）、`config/tabbar.yml`
  （Tab 栏头尾）与 `config/motd.yml`（两行 MOTD）中的消息与标题设置在模块启动时按服务器语言写入，文件内容即模块显示的内容。
  仍为内置文本（任一语言的内置文本，或旧版本的出厂默认值）的设置会跟随 `language`：模块启动或执行 `/ul reload` 后改写为
  当前语言的文本。你改过的设置保持不变。若想保留内置文本又不让它跟随语言，请至少改动一个字符。改动运维已解压的语言文件
  不再影响这些设置——请直接在配置文件中修改；已发布版本从未从语言文件读取过这些键，因此这不是回归。空的计分板标题会在
  启动时被拒绝，与历来发布的每个版本一致（`@NotEmpty`）；空的 `features.scoreboard.lines`、`tabbar.header` 或
  `tabbar.footer` 保持为空且不显示任何内容，与历来发布的每个版本一致。

- Language keys were renamed to dotted ASCII keys (for example `essentials.home.set`): every key that
  was a Chinese sentence, and `teleport_success`, the one older ASCII key still in use.
  This module's official language files (`lang/en.json` and `lang/zh.json` under
  `plugins/UltiTools/pluginConfig/UltiEssentials/`) belong to UltiTools: from UltiTools-API 6.3.0 an edited
  official file is restored to the shipped text at every start for all shipped languages, and on
  `/ul reload` or `/ul reload UltiEssentials` for the official language in use (the official base of a
  custom name). The previous file is kept beside it as `.bak` (or `.1.bak`, `.2.bak`, etc. when needed),
  and one WARNING names the file and backup. On the first start after upgrading from a framework version
  without language-file hash records (before 6.3.0), every official file that differs from the new jar is
  backed up and restored, edited or not. Here both older `en.json` and `zh.json` have renamed keys, so
  when the framework upgrade and this module's JAR swap meet in one start, they produce two backups and
  two WARNINGs. With the recommended order and a restart in between (framework first, still running the
  earlier module), that start records the unedited earlier files as untouched, and after the JAR swap
  they are refreshed with no backup and no WARNING (#93). A server whose language files were never
  edited still needs no action. To customise messages, copy the official file inside this module's own `lang/`
  folder under a new name starting with its language code and a hyphen (`en.json` to `en-myserver.json`).
  The name without `.json` must start with an ASCII letter or digit and contain only ASCII letters,
  digits, `_` and `-`. Edit the copy against the new keys and set `language: en-myserver` in
  `plugins/UltiTools/config.yml` (one setting for the framework and every module). Missing messages come
  from official `en`, and a module without that custom file uses its official `en`. A safe name without
  an official-code prefix, such as `ja`, is still read from this module's `lang/ja.json`, but missing
  messages use English and a WARNING explains the fallback for each module when its language is loaded.
  An unsafe name is not read; this module uses English instead. A copy in another module's folder has
  no effect here.
- 语言键已改为带点的 ASCII 键（例如 `essentials.home.set`）：包括所有中文句子形式的键，以及仍在使用的旧 ASCII 键 `teleport_success`。本模块的官方语言文件
  （`plugins/UltiTools/pluginConfig/UltiEssentials/` 下的 `lang/en.json` 和 `lang/zh.json`）归 UltiTools 所有：自 UltiTools-API 6.3.0 起，
  每次启动会检查所有自带语言并恢复直接修改过的官方文件；执行 `/ul reload` 或 `/ul reload UltiEssentials` 时，
  会对当前使用的官方语言（自定义名称对应的官方语言）做相同处理。旧文件在原目录保留为 `.bak`（名称已占用时使用
  `.1.bak`、`.2.bak` 等），一条 WARNING 会指明原文件与备份。首次从没有语言文件哈希记录的框架版本（6.3.0 之前）
  升级后启动时，只要官方文件与新 jar 不同，即使从未手动改过，也会被备份并恢复。本模块的 `en.json` 和 `zh.json`
  都改过键名，因此框架升级与本模块 JAR 替换在同一次启动中完成时，这两个旧文件会产生两个备份与两条 WARNING；
  若按推荐顺序分两次启动（先升级框架并重启，仍运行旧版本模块），未改动的旧文件会被记录为未修改，替换 JAR 后直接更新，
  不产生备份与 WARNING（#93）。从未改过语言文件的服务器仍无需任何操作。
  要自定义消息，请在本模块自己的 `lang/` 目录中复制官方文件并改名（`zh.json` → `zh-myserver.json`），新名称以官方语言代码
  加连字符开头；不含 `.json` 的名称必须以 ASCII 字母或数字开头，且只含 ASCII 字母、数字、`_` 和 `-`。
  按新键修改副本，然后在 `plugins/UltiTools/config.yml` 中设置 `language: zh-myserver`（框架和所有模块共用这一个设置）。
  副本中没有的消息取自官方 `zh`，没有该自定义文件的模块使用其官方 `zh`。`ja` 这类安全但没有官方语言前缀的名称仍会读取
  本模块的 `lang/ja.json`，但缺少的消息使用英文，各模块加载语言时会以一条 WARNING 解释回退。名称不安全时不会读取该文件，
  本模块改用英文。放在其他模块目录中的副本不会影响本模块。

### Fixed

- `/setspawn` and `/setlobby` now write exactly the six location settings they set (`world`, `x`, `y`, `z`,
  `yaw`, `pitch` under `spawn.location` or `lobby.location`) and nothing else; every other line of
  `config/spawn.yml` or `config/lobby.yml`, a hand edit made while the server runs included, stays byte for
  byte. A location setting edited by hand is replaced by the command's value, as the command asks. Before, the
  commands saved the whole configuration: a hand-edited location setting was left unwritten while chat said the
  location was set, and a write the framework refused was reported as success. Now a refused write is answered
  `Spawn point not saved: <reason>. …` (or `Lobby not saved: …`), the file is unchanged, and the running
  location is restored to the values held before the command, with the reason logged once; any other failed write is answered as before and rolled back the
  same way (UltiKits/UltiEssentials#72).
- `/setspawn` 和 `/setlobby` 现在只写它们设置的六个坐标项（`spawn.location` 或 `lobby.location` 下的 `world`、`x`、`y`、`z`、
  `yaw`、`pitch`），不写其他内容；`config/spawn.yml` 或 `config/lobby.yml` 的其他每一行（包括服务器运行期间的手动修改）都逐字节
  保持不变。手动改过的坐标项会按命令的要求被替换。此前命令保存整个配置：手动改过的坐标项不会被写入，聊天却说已设置；
  框架拒绝的写入也被报告为成功。现在被拒绝的写入会回复「出生点未保存：<原因>。……」（或「主城未保存：……」），文件不变，
  运行中的坐标恢复为命令执行前的值，原因记录在服务器日志中；其他写入失败照旧回复，并同样撤回（UltiKits/UltiEssentials#72）。
- `/ul reload UltiEssentials` no longer replies that the module reloaded when one of its three background
  services (scheduled commands, scoreboard, name prefixes) did not restart: the reply now says the reload was
  partial and names the service and why, and the framework logs its partial-reload warning instead of its
  success line. The other services still restart (UltiKits/UltiEssentials#66).
- `/ul reload UltiEssentials` 在三个后台服务（定时命令、计分板、头顶称号）中有服务未能重启时，不再回复模块已重载：回复会说明
  这是一次部分重载，并指出是哪个服务、原因是什么；框架记录的也是部分重载警告而不是成功日志。其他服务仍会重启
  （UltiKits/UltiEssentials#66）。
- The comments above the 78 keys of this module's five configuration files (`config/essentials.yml`,
  `config/lobby.yml`, `config/motd.yml`, `config/spawn.yml`, `config/tabbar.yml`) now come from the module's
  language files: a server set to `language: en` writes English comments on a fresh install (they were
  Chinese in every language). An existing file's comments on these keys switch to the server's language at
  the next start; values are untouched. Only a comment this module wrote is switched - its catalogue text in
  either language, or the shorter comment release v1.0.0 wrote above `features.wild.cooldown`
  (UltiKits/UltiEssentials#73); a comment you wrote by hand stays byte for byte (UltiTools-API 6.3.0, maintainer
  decision 2026-10-04) (UltiKits/UltiEssentials#67).
- 本模块五个配置文件（`config/essentials.yml`、`config/lobby.yml`、`config/motd.yml`、`config/spawn.yml`、`config/tabbar.yml`）
  中 78 个配置项上方的注释现在取自模块的语言文件：`language: en` 的服务器全新安装时写入英文注释（此前所有语言下都是中文）。
  已有文件中这些配置项的注释会在下次启动时切换为服务器语言；配置值不变。只有本模块写入的注释会被切换——任一语言的语言文件文本，或 v1.0.0 在
  `features.wild.cooldown` 上方写入的较短注释（UltiKits/UltiEssentials#73）；你手写的注释逐字节保留（UltiTools-API 6.3.0，
  维护者 2026-10-04 决定）（UltiKits/UltiEssentials#67）。
- On UltiTools-API 6.3.0 with JSON storage (`datasource.type: json`), the start-up repair of records written
  before UltiKits/UltiEssentials#34 gives them their primary key again. 6.3.0 hands out copies of stored
  records, so the repair wrote nothing there, logged an error at every start, and `/delhome`, `/delwarp`,
  `/unban` and an owner's lock removal kept failing on those records. If writing a record's key fails, every
  record of that type is left exactly as it was and the next start tries again (UltiKits/UltiEssentials#69).
- 在 UltiTools-API 6.3.0 上使用 JSON 存储（`datasource.type: json`）时，启动修复重新能为 #34 修复之前写入的记录补上主键。
  6.3.0 读取记录时返回副本，修复因此什么都没写入、每次启动都记录一条错误，`/delhome`、`/delwarp`、`/unban` 以及主人拆除上锁
  容器对这些记录仍然无效。若某条记录的主键写入失败，该类型的所有记录保持原样，下次启动重试（UltiKits/UltiEssentials#69）。
- The module loads on UltiTools-API 6.3.0. 6.3.0 removes the configuration object the removed-settings
  warning read, so this module was refused at load; the warning now asks the framework whether a removed key
  is in `config/essentials.yml`, and warns at start-up and on every `/ul reload` for a file
  holding one (a key left with an empty value included) and not at all otherwise. A file the framework could
  not read or parse produces the framework's own `Cannot load` line and no removed-setting warning
  (UltiKits/UltiEssentials#68).
- 本模块可在 UltiTools-API 6.3.0 上加载。6.3.0 删除了「已删除配置项」警告所读取的配置对象，本模块因此无法加载；现在改为
  向框架询问 `config/essentials.yml` 中是否仍有某个已删除的键，启动时和每次 `/ul reload` 时会发出警告（值为空的
  键同样会报告），文件中没有时不报。框架无法读取或解析的文件只会出现框架自己的 `Cannot load` 日志，不再报已删除配置项
  （UltiKits/UltiEssentials#68）。
- `/back` now returns only from teleports this module's own commands started (`/home`, `/warp`,
  `/spawn`, `/lobby`, `/wild`, an accepted `/tpa` or `/tpahere`, and `/back` itself). Another plugin's
  teleport or a vanilla `/tp` no longer gives `/back` a place to return to, so a teleport by something
  else after a rejoin no longer re-arms it. A second `/back` still returns to where the first one started
  (UltiKits/UltiEssentials#39).
- `/back` 现在只会返回由本模块自己的命令发起的传送（`/home`、`/warp`、`/spawn`、`/lobby`、`/wild`、被接受的 `/tpa` 或
  `/tpahere`，以及 `/back` 本身）。其它插件的传送或原版 `/tp` 不再为 `/back` 记录返回点，因此重新进服后被其它来源传送
  也不会再让 `/back` 生效。连续两次 `/back` 仍会回到第一次 `/back` 出发的位置（UltiKits/UltiEssentials#39）。
- `/wild`'s success message now reports the height the player lands at (the feet position); it used to
  report the ground block one below (UltiKits/UltiEssentials#33).
- `/wild` 成功提示现在报告玩家落脚的高度（脚所在的位置）；此前报告的是下方一格的地面方块高度（UltiKits/UltiEssentials#33）。
- `/wild` no longer stalls the server while it looks for a place: each candidate chunk is loaded (and
  generated, if new) asynchronously, and the safety check and the teleport run on the main thread once it
  has loaded. A player who logs out meanwhile is not teleported, and a search still waiting for a chunk
  when the module is unloaded does nothing (UltiKits/UltiEssentials#24).
- `/wild` 寻找落点时不再卡住服务器：每个候选区块都异步加载（新区块异步生成），加载完成后再在主线程做安全检查并传送；
  期间下线的玩家不会被传送；模块卸载时仍在等待区块的搜索不会再执行任何操作（UltiKits/UltiEssentials#24）。
- A vanished player is no longer found through `/tpa` or `/tpahere` (a sender who may not see vanished
  players is told the player is not online, and no request is delivered) or through `/ban` and
  `/tempban` completion, and a vanished player can always un-vanish: `features.hide.enabled: false`
  now refuses only a new vanish (UltiKits/UltiEssentials#56).
- 隐身玩家不再能通过 `/tpa`、`/tpahere`（无权看见隐身玩家的发送者会被告知对方不在线，请求也不会送达）或 `/ban`、
  `/tempban` 的补全被发现；隐身玩家也总能解除隐身：`features.hide.enabled: false` 现在只拒绝新的隐身
  （UltiKits/UltiEssentials#56）。
- Unloading this module (`/upm uninstall UltiEssentials`) now also cancels a pending `/tpa` or
  `/tpahere` request's expiry, so neither player gets an expiry message from the uninstalled module, and
  a player who joined in the second before the uninstall is no longer put on a sidebar or into a
  name-prefix team afterwards (UltiKits/UltiEssentials#51).
- 卸载本模块（`/upm uninstall UltiEssentials`）现在还会取消待处理的 `/tpa`、`/tpahere` 请求的过期任务，双方不会再收到
  已卸载模块发出的过期提示；在卸载前一秒内加入的玩家也不会在卸载后被放上侧边栏或加入名字前缀队伍
  （UltiKits/UltiEssentials#51）。
- With PlaceholderAPI installed, the scoreboard now shows its built-in placeholders (`%online_players%`,
  `%max_players%`, `%player_food%` and the others) as values instead of the raw tokens: the module's own
  placeholders are filled first and PlaceholderAPI's afterwards, in the scoreboard and in name prefixes
  (UltiKits/UltiEssentials#59).
- 装有 PlaceholderAPI 时，计分板现在会把内置变量（`%online_players%`、`%max_players%`、`%player_food%` 等）显示为数值，
  不再原样显示：计分板与名字前缀先填入本模块自己的变量，再交给 PlaceholderAPI（UltiKits/UltiEssentials#59）。
- `/scoreboard off` run right after joining now sticks: the sidebar no longer appears a moment later
  from the delayed auto-enable, nor from a reload that turns the scoreboard feature on. The choice lasts
  until the player quits or runs `/scoreboard on` (UltiKits/UltiEssentials#45).
- 刚进服就执行的 `/scoreboard off` 现在会生效：侧边栏不会再被延迟的自动开启在片刻后重新显示，重载开启计分板功能时也不会。该选择持续到玩家退出或执行
  `/scoreboard on` 为止（UltiKits/UltiEssentials#45）。
- The sidebar no longer replaces another plugin's sidebar (such as UltiSideBar's): whichever sidebar a
  player sees first stays, and this one appears once the other is turned off. `/scoreboard on` and
  `/scoreboard` now say when another scoreboard keeps the slot, and `/scoreboard off` no longer removes
  another plugin's sidebar. When UltiSideBar's sidebar is also enabled, one console line says so after
  start-up (UltiKits/UltiEssentials#40).
- 侧边栏不再顶替其它插件的侧边栏（例如 UltiSideBar 的）：玩家先看到哪个侧边栏就保留哪个，另一个关闭后本侧边栏才显示。
  `/scoreboard on` 与 `/scoreboard` 在另一个计分板占用该位置时会如实说明，`/scoreboard off` 也不再移除其它插件的侧边栏。
  UltiSideBar 的侧边栏同时开启时，启动后控制台会有一行提示（UltiKits/UltiEssentials#40）。
- Name prefixes (`features.nameprefix`) and other main-scoreboard teams (vanilla `/team` teams, other
  plugins' teams) now show while this module's sidebar is on: the sidebar's own scoreboard now carries
  the server's main-scoreboard teams and follows their changes on every update. Previously every
  player with the sidebar on saw no team prefix on anybody. A sidebar line that reads exactly like a
  team member's name keeps its own look rather than taking that team's prefix (UltiKits/UltiEssentials#40).
- The sidebar is no longer rebuilt every second: each player keeps one sidebar scoreboard that is
  updated in place, and its lines are rewritten only when they change. If another plugin removes the
  sidebar's objective, clears or takes its slot, or resets its lines, the next update restores them;
  what another plugin puts on that board (its own teams, objectives and scores) is left alone
  (UltiKits/UltiEssentials#40).
- 本模块的侧边栏开启时，名字前缀（`features.nameprefix`）和主计分板上的其它队伍（原版 `/team` 队伍、其它插件的队伍）
  现在都会显示：侧边栏自己的计分板会带上服务器主计分板的队伍，并在每次刷新时跟随其变化；此前开着侧边栏的玩家
  看不到任何人的队伍前缀。与某个队伍成员名字完全相同的侧边栏行保持原样，不会带上该队伍的前缀（UltiKits/UltiEssentials#40）。
- 侧边栏不再每秒重建：每位玩家保留同一块侧边栏计分板并原地刷新，内容行只在变化时重写。若其他插件删除了侧边栏的目标、
  清空或占用了其显示位置、或重置了其内容行，下一次刷新会恢复它们；其他插件放在这块计分板上的内容（其队伍、目标和分数）
  不受影响（UltiKits/UltiEssentials#40）。
- Two scoreboard lines that differ only after their 40th character now both show; previously the
  second one replaced the first (UltiKits/UltiEssentials#41).
- 只在第 40 个字符之后才不同的两行计分板内容现在都会显示；此前第二行会顶替第一行（UltiKits/UltiEssentials#41）。
- `language: en` now applies to this module's command, ban, kick and console text; most of it showed
  Chinese in every language (UltiKits/UltiEssentials#26). 162 messages whose keys were missing from
  both language files now have English and Chinese text: every command's help and description, the
  home, warp, teleport-request, scoreboard, lock and ban command replies, and the teleport warmup and
  cancel lines. Text that was fixed Chinese is now catalogued: the kick screen shown to a banned
  player, ban and temp-ban durations, the ban, temp-ban and unban announcements, the default ban
  reason (`No reason`) and the console's operator name (`Console`), the permission marker in
  `/warps`, both chest-lock refusals and the death-penalty summary. Console lines that were fixed
  English now follow `language` too: the start-up repair, reload and removed-setting warnings,
  scheduled-command, chest-lock, home, warp, ban, name-prefix and sidebar diagnostics. English
  wording of existing lines is unchanged except where it was a Chinese sentence shown to English
  players. The death-penalty summary is now sent only when a penalty was applied; it used to be sent
  whenever the line grew past ten characters. The teleport warmup line reads
  `Teleporting in <n>s, please do not move...`; it used to show the raw key `teleport_warmup`, and a
  cancelled warmup showed `teleport_cancelled_moved`.
- `language: en` 现在对本模块的命令、封禁、踢出与控制台文本生效；此前大多数文本在任何语言下都显示中文
  （UltiKits/UltiEssentials#26）。162 条键在两份语言文件中都缺失的消息现在有中英文文本：所有命令的帮助与描述，
  家、地标点、传送请求、计分板、箱子锁与封禁命令的回复，以及传送预热与取消提示。原先写死为中文的文本现在进入语言文件：
  封禁玩家看到的踢出界面、封禁与临时封禁时长、封禁/临时封禁/解封广播、默认封禁原因与控制台操作者名称、
  `/warps` 中的权限标记、两种箱子锁拒绝提示以及死亡惩罚汇总。原先写死为英文的控制台日志现在也跟随 `language`：
  启动修复、重载与已删除设置的警告，定时命令、箱子锁、家、地标点、封禁、名称前缀与侧边栏的诊断信息。
  现有英文措辞保持不变，原先向英文玩家显示的中文句子除外。死亡惩罚汇总现在只在确有惩罚时发送（此前只要文本超过十个字符就发送）。传送预热提示为
  「<n> 秒后传送，请不要移动...」；此前显示原始键 `teleport_warmup`，取消时显示 `teleport_cancelled_moved`。

- Reloading this module (`/ul reload UltiEssentials`) now re-reads its configuration files and
  refreshes its language files, so an edited value such as `features.speed.max-speed` applies
  without a restart. Previously this module's reload method replaced the framework's and only
  logged a line, so neither step ran. UltiTools 6.3.0 also reports `@ConditionalOnConfig` drift and
  logs its own per-module reload line at this point (UltiKits/UltiEssentials#23).
- `/ul reload UltiEssentials` (or `/ul reload`) now also restarts the scheduled-command, scoreboard
  and name-prefix services against the re-read configuration, so changes to
  `features.scheduled-commands.enabled`, `features.scheduled-commands.commands`,
  `features.scoreboard.enabled`, `features.scoreboard.update-interval`,
  `features.nameprefix.enabled` and `features.nameprefix.update-interval` apply without a restart;
  turning name prefixes on through `/ul reload UltiEssentials` now applies them to online players
  and later joins (UltiKits/UltiEssentials#28). As on a restart, a reload starts each scheduled
  command's interval again. While the scoreboard stays enabled across a reload, each online
  player's sidebar stays shown or hidden as it was, including a `/scoreboard` choice; a reload that
  turns the scoreboard off removes every sidebar, and a reload that turns it on applies
  `features.scoreboard.auto-enable` to players already online. If one of the three services fails
  to reload, the failure is logged and the other two are still reloaded.
- Turning the sidebar off with `/scoreboard off` or `/scoreboard` now returns the player to the
  server's main scoreboard, so name prefixes and other teams on it become visible to that player.
  Previously the player was given an empty scoreboard and saw none of them until they rejoined
  (UltiKits/UltiEssentials#44).
- One player whose sidebar or name prefix cannot be refreshed (for example because a PlaceholderAPI
  expansion throws for that player) no longer stops the scoreboard and name-prefix refreshes for
  every other player. That player is retried on every update, and the failure is logged once and
  again only after a refresh for that player has succeeded in between. A name-prefix team removed
  with the vanilla `team remove` command is re-created on the second update after removal: the first
  clears the stale cached team. With the default 5-second interval, recovery can take about 10 seconds
  (UltiKits/UltiEssentials#44).
- Unloading this module (`/upm uninstall UltiEssentials`) now runs the framework's command
  unregistration and then its listener unregistration, so the module's commands are really removed
  and its listeners stop firing. Previously this module's unload method replaced the framework's, so
  after `/upm uninstall UltiEssentials` both its commands and its listeners stayed active until the
  server restarted (UltiKits/UltiEssentials#23).
- `/upm uninstall UltiEssentials` now stops every repeating background task this module started:
  configured entries of `features.scheduled-commands.commands` stop being dispatched to the console,
  the sidebar update timer and the name-prefix update timer stop, and a teleport warmup still
  counting down is cancelled rather than completed. Players who had a sidebar are returned to the
  server's main scoreboard and this module's name-prefix teams are emptied of their members, so no
  leftover sidebar or prefix survives the uninstall; the now-empty `up_` teams themselves stay
  registered on the main scoreboard and can be removed with the vanilla `team remove` command.
  Previously all of these kept running against the uninstalled module until the server was
  restarted, while the uninstall reported success. A player whose warmup is cancelled stays where
  they are and is not told. Pending teleport-request expiry is cancelled, and delayed sidebar and
  name-prefix join tasks do nothing after unload (UltiKits/UltiEssentials#51).
  If one of these services fails to stop, or cannot be reached at all,
  the others are still stopped and the uninstall reports that failure rather than a clean removal
  (UltiKits/UltiEssentials#43).
- `/ul reload UltiEssentials` now names, as a warning in the console, any of those services it could
  not reach — previously it reloaded the ones it found and reported success either way, so a feature
  left running on its old configuration looked identical to one that had been reloaded. The other
  services are still reloaded. On a stock install nothing can make this warning appear, and likewise
  nothing can make the uninstall above report a service it could not reach: both are guards against a
  future change to this module's own source, not settings you can reach from a configuration file
  (UltiKits/UltiEssentials#43).
- `/delhome <name>`, `/delwarp <name>`, `/unban <player>`, `/unlock`, re-running
  `/sethome <name>` on an existing home, and breaking your own locked container now actually change
  what is stored. Every record this module writes — homes, warps, bans and container locks — was
  previously saved with an empty primary key, so the later delete or update matched no row at all
  and the stored record survived untouched: a deleted home reappeared in `/homes`, an unbanned
  player was still rejected at login with this module's own ban message, a broken container's lock
  came back after a restart, and moving an existing home kept the old coordinates. Records written
  from this version on carry that key, and records written by earlier versions are repaired once at
  start-up (UltiKits/UltiEssentials#34, UltiKits/UltiEssentials#35, UltiKits/UltiEssentials#37).
- `/fly <player>` now requires `ultiessentials.fly.other`, a separate node from the
  `ultiessentials.fly` that lets a player toggle their own flight. Previously the two shared one
  node, so any server granting ordinary players self-flight was also letting them force flight on or
  off for anyone online, including cutting another player's flight mid-air. Grant
  `ultiessentials.fly.other` to whoever should keep that ability — this matches how `/heal <player>`
  and `/gm <mode> <player>` already work (UltiKits/UltiEssentials#25).
- At start-up, this module now repairs records it wrote before the fix above, giving each the primary
  key it was saved without. It reports one line per kind of record it wrote and a summary, so such a
  line always means records were written; a record it leaves alone is reported as a warning instead,
  one line each with the reason. It runs once: a repaired record is not visited again on later start-ups. A record it
  cannot repair safely is left exactly as it is and reported as a warning — this happens when the
  record carries no identity of its own, when two stored records share one identity, or when a record
  already carries a key that disagrees with its identity. Such a record still reads normally, but
  deleting or updating it keeps failing, and the warning names it so it can be re-created by hand
  (UltiKits/UltiEssentials#34).
- New configuration key `features.data-repair.enabled` in `config/essentials.yml`, default `true`:
  whether the module's start-up repair described above runs; it only has an effect on JSON storage. Set it to `false` to
  leave those JSON records unchanged — useful during a migration or before taking a backup. One log
  line names the key; deleting or updating those unrepaired JSON records keeps failing until you turn
  it back on. On SQLite, UltiTools-API 6.3.0 repairs missing primary keys when it opens the tables,
  regardless of this setting; MySQL cannot hold such records. There is no dry-run setting
  (UltiKits/UltiEssentials#34).
- A deletion, unban or unlock that could not change what is stored now says so, instead of saying the
  record does not exist. `/delhome`, `/delwarp` and `/unban` previously reported a surviving record
  the same way they report one that was never there, which told an operator to stop looking while
  `/homes` or `/banlist` still listed it. Each now has its own message for that case, as `/unlock`
  already did. Re-running `/sethome <name>` on an existing home checks the stored coordinates
  afterwards and reports a failure rather than confirming a move that would still teleport you to the
  old location. Unlocking a double chest reports success only when BOTH halves' records are gone; a
  surviving half is reported as a failure and stays locked (UltiKits/UltiEssentials#34,
  UltiKits/UltiEssentials#35, UltiKits/UltiEssentials#37).
- A lock on a double chest is now enforced from either side, and unlocking one is all or nothing.
  Because the two halves are one shared inventory, a lock record on either half now refuses strangers
  clicking either block — previously the check looked only at the block clicked, so a container whose
  halves disagreed could be opened from the unrecorded side. Unlocking removes every record protecting
  the container together: if any of them cannot be removed, none is, the container keeps reporting as
  locked, and the failure is reported rather than a half-unlocked container being left behind
  (UltiKits/UltiEssentials#37).
- `features.ban.broadcast-ban` and `features.ban.broadcast-unban` in `config/essentials.yml` now
  take effect. Previously `/ban`, `/tempban` and `/unban` announced every successful ban or unban to
  the whole server whatever these were set to. Both default to `true`, which is what the commands
  always did, so nothing changes unless one is `false` — and if your file already has one set to
  `false`, it takes effect from this version. With `features.ban.broadcast-ban: false`, a ban's
  notice and reason go to whoever issued it instead of to everyone — the notice was the issuer's
  only confirmation, so it is redirected rather than dropped — and the rest of the server no longer
  sees it. `/banlist` lists the ban either way. With `features.ban.broadcast-unban: false`, the
  issuer still gets the unban confirmation they always got, and nothing is broadcast
  (UltiKits/UltiEssentials#27).
- A pending `/tpa` or `/tpahere` request is now cleared as soon as its sender or its target leaves
  the server. Previously it stayed pending until `features.tpa.timeout` ran out (30 seconds by
  default), and for that whole time its target refused every other player's request as already
  having one. The player who stays online is not messaged when this happens: previously they were
  told the request had timed out once the timeout ran out, and a target who ran `/tpaccept` after the
  sender had left was told the sender was offline; now the request is simply gone, so `/tpaccept`
  and `/tpdeny` report that there is no pending request (UltiKits/UltiEssentials#30).
- A player vanished with `/hide` now stays hidden from players who join after they vanished.
  Previously `/hide` hid them only from the players online at that moment, so anyone who joined
  later could see them. A joiner holding `ultiessentials.hide.see` still sees vanished players, as
  players online at the time of the `/hide` already did (UltiKits/UltiEssentials#32).
- `/upm uninstall UltiEssentials` now shows every player vanished with `/hide` to everyone again and
  forgets the vanish state. Previously the vanish outlived the module — the hides belong to UltiTools
  itself, which stays enabled — so a vanished player stayed hidden from the players who were online
  when they vanished, was visible to anyone who joined afterwards, and could not un-vanish until they
  relogged, because `/hide` had been uninstalled with the module. The vanished player is not told
  (found by review of UltiKits/UltiEssentials#32).
- `features.wild.cooldown` in `config/essentials.yml` now sets `/wild`'s cooldown, in seconds.
  Previously the cooldown was a fixed 60 seconds and the key was never read. The default is still
  `60`, which is what every existing file already holds unless you edited it — an edited value takes
  effect from this version. `0` means no cooldown. `/ul reload UltiEssentials` applies a new value to
  the next `/wild`; a cooldown already running keeps the end time it started with, also when the new
  value is `0`. A negative value stops the module loading at start-up, with an error naming the key
  and the value. On `/ul reload UltiEssentials` a negative value is not applied: the console shows a
  warning naming the key, `/wild` keeps the cooldown it was using, and the rest of the reload —
  other settings in the file, the service restarts — completes as usual. The setting used to be
  declared with a 3600-second maximum; that limit is gone, and any value up to 2147483647 seconds is
  accepted (UltiKits/UltiEssentials#27, through UltiKits/UltiTools-Reborn#531).
- 重载本模块（`/ul reload UltiEssentials`）现在会重新读取其配置文件并刷新语言文件，修改后的
  `features.speed.max-speed` 等配置无需重启即可生效。此前本模块的重载方法替换了框架的重载方法且只输出
  一行日志，这两步都不会执行。UltiTools 6.3.0 还会在此时报告 `@ConditionalOnConfig` 漂移并输出框架自身的
  模块重载日志（UltiKits/UltiEssentials#23）。
- `/ul reload UltiEssentials`（或 `/ul reload`）现在还会按重新读取的配置重启定时命令、计分板和头顶称号服务，
  因此修改 `features.scheduled-commands.enabled`、`features.scheduled-commands.commands`、
  `features.scoreboard.enabled`、`features.scoreboard.update-interval`、
  `features.nameprefix.enabled` 与 `features.nameprefix.update-interval` 后无需重启即可生效；通过
  `/ul reload UltiEssentials` 开启头顶称号后，称号现在会应用到在线玩家和之后加入的玩家（UltiKits/UltiEssentials#28）。
  与重启一样，重载会让每条定时命令的间隔重新开始计时。计分板在重载前后都保持开启时，每位在线玩家侧边栏的
  显示或隐藏状态保持不变，包括其通过 `/scoreboard` 做出的选择；关闭计分板的重载会移除所有侧边栏，开启计分板的
  重载会对已在线的玩家应用 `features.scoreboard.auto-enable`。三个服务中任一服务重载失败时会记录日志，另外两个
  服务仍会重载。
- 通过 `/scoreboard off` 或 `/scoreboard` 关闭侧边栏后，玩家现在会回到服务器的主计分板，头顶称号及主计分板上的
  其他队伍对该玩家变为可见。此前玩家会被分配一个空计分板，重新进入服务器前看不到这些内容
  （UltiKits/UltiEssentials#44）。
- 某位玩家的侧边栏或头顶称号无法刷新时（例如某个 PlaceholderAPI 扩展对该玩家抛出异常），不再会导致其他所有
  玩家的计分板和头顶称号停止刷新。该玩家会在每次更新时重试，失败只记录一次日志，直到该玩家刷新成功后再次失败
  才会重新记录。通过原版 `team remove` 命令删除的头顶称号队伍会在删除后的第二次更新时重新创建：第一次更新仅清理
  失效的队伍缓存。默认刷新间隔为 5 秒时，恢复可能需要约 10 秒（UltiKits/UltiEssentials#44）。
- 卸载本模块（`/upm uninstall UltiEssentials`）现在会由框架先注销命令、再注销监听器，本模块的命令会被
  真正移除，其监听器也不再触发。此前本模块的卸载方法替换了框架的卸载方法，因此执行
  `/upm uninstall UltiEssentials` 后，其命令和监听器都会保持生效，直到服务器重启（UltiKits/UltiEssentials#23）。
- `/upm uninstall UltiEssentials` 现在会停止本模块启动的全部重复后台任务：
  `features.scheduled-commands.commands` 中配置的条目不再向控制台派发命令，侧边栏刷新任务与头顶称号刷新
  任务都会停止，正在倒计时的预热传送会被取消而不是继续执行。拥有侧边栏的玩家会回到服务器的主计分板，本模块
  的头顶称号队伍会被清空成员，卸载后不会残留侧边栏或称号；已清空的 `up_` 队伍本身仍注册在主计分板上，可用
  原版 `team remove` 命令删除。此前这些任务都会继续对已卸载的模块运行，直到服务器重启，而卸载却报告成功。
  预热传送被取消的玩家会留在原地且不会收到提示。待处理传送请求的过期任务会被取消；入服时延迟添加侧边栏和
  头顶称号的任务在卸载后不再执行任何操作（UltiKits/UltiEssentials#51）。若其中
  某个服务停止失败或根本无法找到，其余服务仍会停止，并且卸载会如实报告该失败，而不是报告卸载干净
  （UltiKits/UltiEssentials#43）。
- `/ul reload UltiEssentials` 现在会在控制台以警告形式指出重载时找不到的服务——此前它只重载能找到的服务
  并一律报告成功，因此仍按旧配置运行的功能与已重载的功能在日志上无法区分。其余服务仍会正常重载。在未修改
  源码的正式版本上，这条警告不可能出现，上面卸载时“找不到某个服务”的报错同样不可能出现：两者都是针对本模块
  源码未来改动的防护，而不是可以通过配置文件进入的状态（UltiKits/UltiEssentials#43）。
- `/delhome <名称>`、`/delwarp <名称>`、`/unban <玩家>`、`/unlock`、对已存在的家再次执行
  `/sethome <名称>`，以及破坏自己上锁的容器，现在都会真正改变已保存的数据。本模块写入的每条记录——家、地标点、
  封禁和容器锁——此前保存时主键为空，之后的删除或更新语句匹配不到任何行，已保存的记录原样保留：被删除的家仍会
  出现在 `/homes` 中，被解禁的玩家登录时仍会被本模块自己的封禁提示拒绝，被破坏容器的锁会在重启后回来，移动已存在
  的家仍保留旧坐标。从本版本起写入的记录都带有该主键，更早版本写入的记录会在启动时修复一次
  （UltiKits/UltiEssentials#34、UltiKits/UltiEssentials#35、UltiKits/UltiEssentials#37）。
- `/fly <玩家>` 现在需要 `ultiessentials.fly.other` 权限，与玩家切换自己飞行所用的 `ultiessentials.fly`
  分开。此前两者共用同一个权限节点，因此只要服务器给普通玩家开放了自己飞行的权限，他们同时也能为任何在线玩家
  开启或关闭飞行，包括在其飞行途中将其关闭。请为应保留该能力的人授予 `ultiessentials.fly.other`——这与
  `/heal <玩家>`、`/gm <模式> <玩家>` 现有的做法一致（UltiKits/UltiEssentials#25）。
- 启动时，本模块现在会修复上一条所述在修复之前写入的记录，为每条记录补上保存时缺失的主键。它会为写入过记录的每类记录各输出一行日志并给出汇总，因此出现该行就说明确实写入了数据；
  被跳过的记录改为以警告形式逐条报告并说明原因。
  修复只进行一次：已修复的记录在之后的启动中不会再被处理。无法安全修复的记录会原样保留，并以警告形式报告——
  出现在记录自身没有标识、两条记录共用同一标识，或记录已带有与其标识不一致的主键时。此类记录仍可正常读取，
  但删除或更新仍会失败，警告中会指出该记录，便于手动重建（UltiKits/UltiEssentials#34）。
- `config/essentials.yml` 新增配置项 `features.data-repair.enabled`，默认 `true`：控制本模块是否执行上述启动修复；该修复仅对 JSON 存储有效。
  设为 `false` 会让这些 JSON 记录保持原样——在数据迁移进行中或尚未备份时很有用。日志会指明该配置项，
  这些未修复 JSON 记录的删除与更新在重新开启前仍会失败。使用 SQLite 时，UltiTools-API 6.3.0 会在打开数据表时
  修复缺失的主键，与此设置无关；MySQL 不会存在这类记录。本项没有“试运行”模式（UltiKits/UltiEssentials#34）。
- 删除、解禁或解锁未能改变已保存的数据时，现在会明确说明，而不再报告该记录不存在。`/delhome`、`/delwarp`、
  `/unban` 此前会把"记录仍然存在"与"记录从未存在"报告为同一种结果，导致管理员在 `/homes` 或 `/banlist`
  仍列出该记录时就不再排查。现在三者各有专门的提示，与 `/unlock` 原有的做法一致。对已存在的家再次执行
  `/sethome <名称>` 会在之后核对已保存的坐标，若新位置未写入存储则报告失败，而不再确认一次仍会把玩家传送到
  旧位置的"移动"。解锁大箱子时，只有两半的记录都被移除才报告成功；任一半的记录仍然存在即报告失败并保持上锁
  （UltiKits/UltiEssentials#34、UltiKits/UltiEssentials#35、UltiKits/UltiEssentials#37）。
- 大箱子的锁现在从任意一侧都会生效，解锁则是要么两边都解、要么都不解。由于大箱子的两半共用一个容器，任一半上的
  锁定记录现在都会拒绝他人点击任意一块——此前检查只看被点击的那一块，因此两半记录不一致的容器可以从没有记录的
  一侧打开。解锁时会把保护该容器的所有记录放在同一个事务中一起移除：只要有一条无法移除，就一条都不移除，容器
  继续显示为已锁定，并报告失败，而不会留下解锁了一半的容器（UltiKits/UltiEssentials#37）。
- `config/essentials.yml` 中的 `features.ban.broadcast-ban` 与 `features.ban.broadcast-unban` 现在会生效。此前
  `/ban`、`/tempban` 与 `/unban` 无论这两项如何设置，都会把每次成功的封禁或解禁广播给全服。两项默认均为 `true`，
  与这些命令一直以来的行为相同，因此除非其中一项为 `false`，否则没有任何变化——若你的文件中已将其中一项设为
  `false`，从本版本起即会生效。设置
  `features.ban.broadcast-ban: false` 后，封禁通知及原因改为只发送给执行者，而不再发给所有人——该通知是执行者
  唯一的确认信息，因此是改发而不是丢弃——服务器其他人不再看到它。无论如何设置，
  `/banlist` 都会列出该封禁。设置 `features.ban.broadcast-unban: false` 后，执行者仍会收到一直以来的解禁确认，
  且不再进行任何广播（UltiKits/UltiEssentials#27）。
- 待处理的 `/tpa` 或 `/tpahere` 请求现在会在其发送者或目标离开服务器时立即清除。此前该请求会一直保留到
  `features.tpa.timeout`（默认 30 秒）结束，在此期间其目标会以"已有待处理请求"为由拒绝其他所有玩家的请求。
  清除时不会向仍在线的一方发送消息：此前超时结束时他们会收到"请求已超时"的提示，而在发送者离开后执行
  `/tpaccept` 的目标会被告知发送者已离线；现在请求直接消失，因此 `/tpaccept` 与 `/tpdeny` 会报告没有待处理的
  请求（UltiKits/UltiEssentials#30）。
- 使用 `/hide` 隐身的玩家现在对其隐身之后才加入的玩家同样保持隐身。此前 `/hide` 只对当时在线的玩家生效，之后
  加入的任何人都能看见隐身者。持有 `ultiessentials.hide.see` 的加入者仍能看见隐身玩家，与 `/hide` 执行时已在线
  的玩家一致（UltiKits/UltiEssentials#32）。
- `/upm uninstall UltiEssentials` 现在会让所有使用 `/hide` 隐身的玩家对所有人重新可见，并清空隐身状态。此前隐身
  效果会在模块卸载后继续存在——这些隐藏记录属于仍处于启用状态的 UltiTools 本身——因此隐身玩家仍对其隐身时在线的
  玩家不可见，却对之后加入的玩家可见，并且由于 `/hide` 已随模块一起卸载，只能重新登录才能解除隐身。隐身玩家不会
  收到提示（在审查 UltiKits/UltiEssentials#32 时发现）。
- `config/essentials.yml` 中的 `features.wild.cooldown` 现在决定 `/wild` 的冷却时间（秒）。此前冷却时间固定为
  60 秒，该配置项从未被读取。默认值仍为 `60`，现有配置文件中除非你改过，本来就是这个值——改过的值从本版本起生效。
  `0` 表示不冷却。`/ul reload UltiEssentials` 会让新值作用于下一次 `/wild`；已经开始的冷却保持其原有的结束时间，
  新值为 `0` 时也是如此。负数会在启动时阻止模块加载，错误信息会指明该配置项和数值。在
  `/ul reload UltiEssentials` 时负数不会生效：控制台会输出一条指明该配置项的警告，`/wild` 继续使用原来的冷却时间，
  重载的其余部分——文件中的其他设置、各服务的重启——照常完成。该设置原先声明了 3600 秒的上限，该上限已取消，
  最大可接受 2147483647 秒（UltiKits/UltiEssentials#27，依赖 UltiKits/UltiTools-Reborn#531）。

### Removed

- Removed three aliases other UltiKits components own: `ul` of `/unlock` (the framework's own `/ul`),
  `l` of `/lock` (UltiLogin's `/l` for `/login`) and `sb` of `/scoreboard` (UltiSideBar's `/sb` for
  `/sidebar`). Use `/unlock`, `/lock` and `/scoreboard` (UltiKits/UltiEssentials#62).
- 删除三个与其它 UltiKits 组件冲突的别名：`/unlock` 的 `ul`（框架自己的 `/ul`）、`/lock` 的 `l`（UltiLogin 登录命令的 `/l`）、
  `/scoreboard` 的 `sb`（UltiSideBar 侧边栏命令的 `/sb`）。请使用 `/unlock`、`/lock`、`/scoreboard`（UltiKits/UltiEssentials#62）。
- Removed the `w` alias of `/warp`: `/w` is vanilla's private-message shortcut (`/w <player> <message>`),
  which the alias could take over. Use `/warp` (UltiKits/UltiEssentials#60).
- 删除 `/warp` 的别名 `w`：`/w` 是原版的私聊快捷命令（`/w <玩家> <消息>`），该别名可能把它抢走。请使用 `/warp`
  （UltiKits/UltiEssentials#60）。
- Removed the `pardon` alias of `/unban`: `pardon` is the vanilla command that lifts the server's own
  ban, and the alias made the bare label reach this module or vanilla depending on load order. Use
  `/unban` for this module's bans (UltiKits/UltiEssentials#48).
- 删除 `/unban` 的别名 `pardon`：`pardon` 是解除服务器自身封禁的原版命令，该别名会让这一标签视加载顺序进入本模块或原版。
  本模块的封禁请用 `/unban` 解除（UltiKits/UltiEssentials#48）。
- Removed the two unban helpers that no command reached — unbanning by player UUID and by IP address —
  and the `/unbanip` line in `/unban`'s documentation, which named a command that does not exist.
  `/unban <player>` is unchanged; an IP-unban command is tracked as a feature request,
  UltiKits/UltiEssentials#63 (UltiKits/UltiEssentials#47).
- 删除两个没有任何命令调用的解封方法（按玩家 UUID 解封、按 IP 解封），以及 `/unban` 说明中指向不存在命令的
  `/unbanip` 一行。`/unban <玩家>` 不变；IP 解封命令作为功能需求在 UltiKits/UltiEssentials#63 跟踪（UltiKits/UltiEssentials#47）。
- The module's own "disabled" console line on unload (`UltiEssentials disabled!` under
  `language: en`) and its "configuration reloaded" console line on `/ul reload UltiEssentials`
  (`UltiEssentials config reloaded!`), together with the two language keys, present in both
  `lang/en.json` and `lang/zh.json`, that translated them. UltiTools 6.3.0 logs one reload line per
  module (`Module 'UltiEssentials' reloaded.`) (UltiKits/UltiEssentials#23).
- `features.recall.enabled` in `config/essentials.yml`. It never had any effect: this module has no
  `/recall` command. The command is recorded as a feature request, UltiKits/UltiEssentials#53 —
  removing the setting does not reject the feature (UltiKits/UltiEssentials#27).
- If the removed setting is still in your `config/essentials.yml`, which it will be on any server
  that has run an earlier version, start-up and every `/ul reload UltiEssentials` log one warning
  naming the module, the file and the key, and saying where the setting went. Deleting the key
  from the file silences the warning; leaving it there changes nothing else
  (UltiKits/UltiEssentials#27).
- 移除本模块卸载时输出的"UltiEssentials 已禁用！"控制台行、`/ul reload UltiEssentials` 时输出的
  "UltiEssentials 配置已重载！"控制台行，以及 `lang/en.json` 与 `lang/zh.json` 中对应的
  `UltiEssentials 已禁用！`、`UltiEssentials 配置已重载！` 两个语言键。UltiTools 6.3.0 会为每个模块输出
  一行重载日志（UltiKits/UltiEssentials#23）。
- 移除 `config/essentials.yml` 中的 `features.recall.enabled`。该设置从未生效：本模块没有 `/recall` 命令。
  该命令已作为功能请求记录在 UltiKits/UltiEssentials#53——删除设置并不代表否决该功能（UltiKits/UltiEssentials#27）。
- 若上述已删除的设置仍保留在你的 `config/essentials.yml` 中（运行过旧版本的服务器都会如此），启动时以及每次
  `/ul reload UltiEssentials` 都会输出一条警告，指明模块、文件和键，并说明该设置的去向。从文件中删除该键
  即可消除警告；保留它不会产生其他任何影响（UltiKits/UltiEssentials#27）。
