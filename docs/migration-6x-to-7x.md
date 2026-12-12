# Migrate customized messages from UltiEssentials 2.x

Copy customized values to `plugins/UltiTools/pluginConfig/UltiEssentials/messages/<locale>.yml`.
Use the published message key, convert legacy colors to MiniMessage, and copy the named tags from the bundled catalogue.
Reload module messages with `/ul reload UltiEssentials`. The old `lang/` directory is not imported.

The built-in `say` schedule follows `fallback-language` at runtime without rewriting the file.
An existing list containing the old `broadcast` example is custom and runs unchanged. If your server
does not provide `/broadcast`, edit `features.scheduled-commands.commands` in `config/essentials.yml`
to use `say`, then run `/ul reload UltiEssentials`.

On UltiTools-API 7.1.0, an empty command completion result stays empty instead of falling back
to online player names as Paper could on 6.x; `/unban` in particular suggests only matching active,
unexpired module bans, including at the server console.

With UltiTools-API 7.1.0's native command parsing, a multi-word value in double quotes is now
passed as one argument, without the quotes. For example, `/ban <player> "griefing twice"` runs
with the reason `griefing twice`. See [UltiKits/UltiTools-Reborn#1214](https://github.com/UltiKits/UltiTools-Reborn/issues/1214).

If a player can run a command but lacks permission for the requested branch (for example, `/fly Target`
without `ultiessentials.fly.other`), UltiTools-API 7.1.0 may report an unknown command and show help
instead of naming the missing permission; the operation is still refused. See
[UltiKits/UltiTools-Reborn#1216](https://github.com/UltiKits/UltiTools-Reborn/issues/1216).

Player-only commands such as `/recall` and `/armorsee` are still unavailable from the server
console. Paper now replies `Unknown or incomplete command. See below for error` instead of the
6.x reply explaining the command can only be used in-game.

`/upm uninstall UltiEssentials` now queues the uninstall for the next server restart. The module
keeps running until shutdown. Use `/upm pending` to inspect the queue or `/upm revoke UltiEssentials`
to keep the module installed before the restart.

| Message key | Previous Chinese text | Previous English text |
| --- | --- | --- |
| `essentials.log.enabled` | `UltiEssentials 已启用！` | `UltiEssentials enabled!` |
| `essentials.error.feature_disabled` | `该功能已禁用` | `This feature is disabled` |
| `essentials.error.player_not_found_or_offline` | `玩家不存在或不在线` | `Player not found or offline` |
| `essentials.whitelist.player_not_found` | `玩家不存在` | `Player not found` |
| `essentials.teleport.success_warmup` | `§a传送成功！` | `§aTeleport successful!` |
| `essentials.command.recall.description` | `将在线玩家召回到你的位置` | `Bring an online player to your location` |
| `essentials.help.recall` | `用法：/recall <玩家> - 将在线玩家召回到你身边` | `Usage: /recall <player> - bring an online player to you` |
| `essentials.recall.self` | `不能召回你自己` | `You cannot recall yourself` |
| `essentials.recall.failed` | `召回失败；玩家未被传送` | `Recall failed; the player was not teleported` |
| `essentials.recall.success` | `已将 %s 召回到你的位置` | `Recalled %s to your location` |
| `essentials.recall.target` | `%s 将你召回到了其位置` | `%s recalled you to their location` |
| `essentials.config.essentials.features.recall.enabled` | `启用 /recall 将在线玩家召回到你身边（需要 ultiessentials.recall.other 权限）` | `Enable /recall to bring an online player to you (requires ultiessentials.recall.other)` |
| `essentials.back.no_location` | `没有可返回的位置` | `No location to return to` |
| `essentials.back.success` | `已传送到上一个位置` | `Teleported to previous location` |
| `essentials.spawn.world_not_found` | `出生点世界不存在` | `Spawn world does not exist` |
| `essentials.spawn.success` | `已传送到出生点` | `Teleported to spawn` |
| `essentials.spawn.set` | `出生点已设置` | `Spawn point set` |
| `essentials.spawn.save_failed` | `保存出生点失败` | `Failed to save spawn point` |
| `essentials.spawn.not_saved` | `出生点未保存：%s。出生点保持不变；请修正服务器日志中指出的文件，然后重新执行 /setspawn。` | `Spawn point not saved: %s. The spawn point is unchanged; fix the file the server log names, then run /setspawn again.` |
| `essentials.lobby.world_not_found` | `主城世界不存在` | `Lobby world does not exist` |
| `essentials.lobby.success` | `已传送到主城` | `Teleported to lobby` |
| `essentials.lobby.set` | `主城已设置` | `Lobby set` |
| `essentials.lobby.save_failed` | `保存主城失败` | `Failed to save lobby` |
| `essentials.lobby.not_saved` | `主城未保存：%s。主城保持不变；请修正服务器日志中指出的文件，然后重新执行 /setlobby。` | `Lobby not saved: %s. The lobby is unchanged; fix the file the server log names, then run /setlobby again.` |
| `essentials.log.location_not_saved` | `%s 未保存：%s` | `%s was not saved: %s` |
| `essentials.wild.searching` | `正在寻找安全位置...` | `Finding a safe location...` |
| `essentials.wild.misconfigured` | `随机传送范围配置无效，请联系管理员` | `Wild range is misconfigured, please contact an administrator` |
| `essentials.wild.success` | `已随机传送到 X:%d Y:%d Z:%d` | `Randomly teleported to X:%d Y:%d Z:%d` |
| `essentials.wild.no_safe_location` | `未能找到安全位置，请稍后再试` | `Could not find a safe location, please try again later` |
| `essentials.fly.enabled` | `飞行模式已开启` | `Flight mode enabled` |
| `essentials.fly.disabled` | `飞行模式已关闭` | `Flight mode disabled` |
| `essentials.fly.enabled_other` | `已为 %s 开启飞行模式` | `Enabled flight mode for %s` |
| `essentials.fly.disabled_other` | `已为 %s 关闭飞行模式` | `Disabled flight mode for %s` |
| `essentials.fly.enabled_target` | `你的飞行模式已被开启` | `Your flight mode has been enabled` |
| `essentials.fly.disabled_target` | `你的飞行模式已被关闭` | `Your flight mode has been disabled` |
| `essentials.heal.self` | `生命值已恢复` | `Health restored` |
| `essentials.heal.other` | `已恢复 %s 的生命值` | `Restored %s's health` |
| `essentials.heal.target` | `你的生命值已被恢复` | `Your health has been restored` |
| `essentials.feed.self` | `饱食度已恢复` | `Hunger restored` |
| `essentials.feed.other` | `已恢复 %s 的饱食度` | `Restored %s's hunger` |
| `essentials.feed.target` | `你的饱食度已被恢复` | `Your hunger has been restored` |
| `essentials.speed.out_of_range` | `速度必须在 0-%d 之间` | `Speed must be between 0-%d` |
| `essentials.speed.reset` | `速度已重置为默认值` | `Speed reset to default` |
| `essentials.speed.set` | `速度已设置为 %d` | `Speed set to %d` |
| `essentials.gamemode.invalid_with_options` | `无效的游戏模式，可用: 0/s/survival, 1/c/creative, 2/a/adventure, 3/sp/spectator` | `Invalid game mode. Available: 0/s/survival, 1/c/creative, 2/a/adventure, 3/sp/spectator` |
| `essentials.gamemode.invalid` | `无效的游戏模式` | `Invalid game mode` |
| `essentials.gamemode.changed` | `游戏模式已切换为 %s` | `Game mode changed to %s` |
| `essentials.gamemode.changed_other` | `已将 %s 的游戏模式切换为 %s` | `Changed %s's game mode to %s` |
| `essentials.gamemode.changed_target` | `你的游戏模式已被切换为 %s` | `Your game mode has been changed to %s` |
| `essentials.gamemode.changed_survival` | `游戏模式已切换为 生存模式` | `Game mode changed to SURVIVAL` |
| `essentials.gamemode.changed_creative` | `游戏模式已切换为 创造模式` | `Game mode changed to CREATIVE` |
| `essentials.gamemode.changed_spectator` | `游戏模式已切换为 旁观模式` | `Game mode changed to SPECTATOR` |
| `essentials.gamemode.changed_adventure` | `游戏模式已切换为 冒险模式` | `Game mode changed to ADVENTURE` |
| `essentials.hide.enabled` | `隐身模式已开启` | `Vanish mode enabled` |
| `essentials.hide.disabled` | `隐身模式已关闭` | `Vanish mode disabled` |
| `essentials.invsee.self` | `不能查看自己的背包` | `Cannot view your own inventory` |
| `essentials.invsee.viewing` | `正在查看 %s 的背包` | `Viewing %s's inventory` |
| `essentials.endersee.viewing` | `正在查看 %s 的末影箱` | `Viewing %s's ender chest` |
| `essentials.armorsee.title` | `%s 的装备` | `%s's equipment` |
| `essentials.armorsee.viewing` | `正在查看 %s 的装备` | `Viewing %s's equipment` |
| `essentials.whitelist.added` | `已将 %s 添加到白名单` | `Added %s to whitelist` |
| `essentials.whitelist.removed` | `已将 %s 从白名单移除` | `Removed %s from whitelist` |
| `essentials.whitelist.empty` | `白名单为空` | `Whitelist is empty` |
| `essentials.whitelist.list` | `白名单 (%d): %s` | `Whitelist (%d): %s` |
| `essentials.whitelist.enabled` | `白名单已启用` | `Whitelist enabled` |
| `essentials.whitelist.disabled` | `白名单已禁用` | `Whitelist disabled` |
| `essentials.whitelist.status` | `白名单状态: %s, 人数: %d` | `Whitelist status: %s, count: %d` |
| `essentials.whitelist.state_on` | `已启用` | `Enabled` |
| `essentials.whitelist.state_off` | `已禁用` | `Disabled` |
| `essentials.whitelist.name_empty` | `玩家名不能为空` | `Player name cannot be empty` |
| `essentials.whitelist.name_too_long` | `玩家名过长，最多 16 个字符` | `Player name is too long, maximum 16 characters` |
| `essentials.help.whitelist.header` | `白名单命令帮助:` | `Whitelist command help:` |
| `essentials.help.whitelist.add` | `/wl add <玩家> - 添加玩家到白名单` | `/wl add <player> - Add player to whitelist` |
| `essentials.help.whitelist.remove` | `/wl remove <玩家> - 从白名单移除玩家` | `/wl remove <player> - Remove player from whitelist` |
| `essentials.help.whitelist.list` | `/wl list - 查看白名单列表` | `/wl list - View whitelist` |
| `essentials.help.whitelist.toggle` | `/wl on/off - 启用/禁用白名单` | `/wl on/off - Enable/disable whitelist` |
| `essentials.help.whitelist.status` | `/wl status - 查看白名单状态` | `/wl status - View whitelist status` |
| `essentials.banlist.empty` | `§a没有活跃的封禁` | `§aNo active bans` |
| `essentials.banlist.header` | `§6=== 封禁列表 ===` | `§6=== Ban List ===` |
| `essentials.banlist.permanent` | ` §c[永久]` | ` §c[Permanent]` |
| `essentials.banlist.remaining` | ` §7[剩余: §f%s§7]` | ` §7[Remaining: §f%s§7]` |
| `essentials.banlist.reason` | `  §7原因: §f` | `  §7Reason: §f` |
| `essentials.banlist.operator` | `  §7操作者: §f%s §7于 %s` | `  §7Operator: §f%s §7at %s` |
| `essentials.banlist.more` | `§7使用 /banlist <页码> 查看更多` | `§7Use /banlist <page> to see more` |
| `essentials.help.banlist.usage` | `用法: /banlist [页码]` | `Usage: /banlist [page]` |
| `essentials.help.banlist` | `查看当前活跃的封禁列表` | `View currently active ban list` |
| `essentials.unban.server_list_only` | `§c该玩家未被本插件封禁，但已被服务器封禁名单封禁: ` | `§cThis player is not banned by this plugin, but is banned in the server's ban list: ` |
| `essentials.unlock.failed` | `§c解锁失败，该容器的锁定记录无法移除，请联系管理员` | `§cUnlock failed: this container's lock record could not be removed. Please contact an administrator` |
| `essentials.home.delete_failed` | `§c删除失败，该家的记录无法从存储中移除，请联系管理员` | `§cDeletion failed: this home's record could not be removed from storage. Please contact an administrator` |
| `essentials.warp.delete_failed` | `§c删除失败，该地标点的记录无法从存储中移除，请联系管理员` | `§cDeletion failed: this warp's record could not be removed from storage. Please contact an administrator` |
| `essentials.unban.failed` | `§c解禁失败，该玩家的封禁记录无法更新，该玩家仍处于封禁状态，请联系管理员` | `§cUnban failed: this player's ban record could not be updated and the player is still banned. Please contact an administrator` |
| `essentials.home.update_failed` | `§c设置失败，家的新位置无法写入存储，仍将传送到旧位置，请联系管理员` | `§cSet failed: the home's new location could not be written to storage and you will still be teleported to the old one. Please contact an administrator` |
| `essentials.log.repair_unavailable` | `存储主键修复不可用；在 UltiKits/UltiEssentials#34 修复之前写入的记录保持原样` | `The stored-primary-key repair is unavailable; records written before UltiKits/UltiEssentials#34 was fixed were left as they are` |
| `essentials.log.repair_failed` | `存储主键修复失败；在 UltiKits/UltiEssentials#34 修复之前写入的记录保持原样，下次启动时会再次执行修复` | `The stored-primary-key repair failed; records written before UltiKits/UltiEssentials#34 was fixed were left as they are, and the repair will run again on the next start-up` |
| `essentials.log.reload_unreachable` | `重载无法访问 %s；它仍在使用启动时的配置运行` | `The reload could not reach %s; it is still running against the configuration it was started with` |
| `essentials.log.reload_failed` | `重载 %s 失败；其他服务仍已重载` | `Reload of %s failed; the other services were still reloaded` |
| `essentials.reload.partial_unreachable` | `无法访问 %s，未重启；它仍在使用启动时的配置运行` | `%s could not be reached and was not restarted; it still runs with the configuration it was started with` |
| `essentials.reload.partial_failed` | `%s 未能重启：%s` | `%s did not restart: %s` |
| `essentials.command.armorsee.description` | `查看玩家装备` | `View a player's equipment` |
| `essentials.help.armorsee` | `使用 /armorsee <玩家> 查看玩家装备` | `Use /armorsee <player> to view a player's equipment` |
| `essentials.command.back.description` | `返回上一个传送点` | `Return to your previous teleport location` |
| `essentials.help.back` | `使用 /back 返回上一个传送点` | `Use /back to return to your previous teleport location` |
| `essentials.command.ban.description` | `封禁玩家` | `Ban a player` |
| `essentials.ban.no_reason` | `无理由` | `No reason` |
| `essentials.ban.player_not_found` | `§c玩家不存在: ` | `§cPlayer not found: ` |
| `essentials.ban.console` | `控制台` | `Console` |
| `essentials.ban.broadcast` | `§c[封禁] §f%s §7被 %s 永久封禁` | `§c[Ban] §f%s §7was permanently banned by %s` |
| `essentials.ban.reason` | `§7原因: §f` | `§7Reason: §f` |
| `essentials.ban.already_banned` | `§c该玩家已被封禁` | `§cThis player is already banned` |
| `essentials.ban.disabled` | `§c封禁功能已禁用` | `§cThe ban feature is disabled` |
| `essentials.help.ban.usage` | `用法: /ban <玩家> [原因]` | `Usage: /ban <player> [reason]` |
| `essentials.help.ban` | `永久封禁一个玩家` | `Permanently ban a player` |
| `essentials.command.banlist.description` | `查看封禁列表` | `View the ban list` |
| `essentials.banlist.total` | `§7共 %d 个活跃封禁` | `§7Total: %d active bans` |
| `essentials.help.default` | `使用 /help 获取帮助` | `Use /help for help` |
| `essentials.command.delhome.description` | `删除家` | `Delete a home` |
| `essentials.home.deleted` | `家已删除！` | `Home deleted!` |
| `essentials.home.not_found` | `找不到该家` | `Home not found` |
| `essentials.command.delwarp.description` | `删除地标点` | `Delete a warp` |
| `essentials.warp.deleted` | `已删除地标点: ` | `Deleted warp: ` |
| `essentials.warp.not_found` | `地标点不存在: ` | `Warp not found: ` |
| `essentials.help.delwarp.usage` | `用法: /delwarp <名称>` | `Usage: /delwarp <name>` |
| `essentials.help.delwarp` | `删除指定的地标点` | `Delete the named warp` |
| `essentials.command.endersee.description` | `查看玩家末影箱` | `View a player's ender chest` |
| `essentials.help.endersee` | `使用 /endersee <玩家> 查看玩家末影箱` | `Use /endersee <player> to view a player's ender chest` |
| `essentials.command.feed.description` | `恢复饱食度` | `Restore hunger` |
| `essentials.help.feed` | `使用 /feed 恢复饱食度` | `Use /feed to restore hunger` |
| `essentials.command.fly.description` | `切换飞行模式` | `Toggle flight mode` |
| `essentials.help.fly` | `使用 /fly 切换飞行模式` | `Use /fly to toggle flight mode` |
| `essentials.command.gamemode.description` | `切换游戏模式` | `Change game mode` |
| `essentials.help.gamemode` | `使用 /gm <模式> 切换游戏模式` | `Use /gm <mode> to change game mode` |
| `essentials.command.gmc.description` | `切换到创造模式` | `Switch to creative mode` |
| `essentials.help.gmc` | `使用 /gmc 切换到创造模式` | `Use /gmc to switch to creative mode` |
| `essentials.command.gmsp.description` | `切换到旁观模式` | `Switch to spectator mode` |
| `essentials.help.gmsp` | `使用 /gmsp 切换到旁观模式` | `Use /gmsp to switch to spectator mode` |
| `essentials.command.gms.description` | `切换到生存模式` | `Switch to survival mode` |
| `essentials.help.gms` | `使用 /gms 切换到生存模式` | `Use /gms to switch to survival mode` |
| `essentials.command.gma.description` | `切换到冒险模式` | `Switch to adventure mode` |
| `essentials.help.gma` | `使用 /gma 切换到冒险模式` | `Use /gma to switch to adventure mode` |
| `essentials.command.heal.description` | `恢复生命值` | `Restore health` |
| `essentials.help.heal` | `使用 /heal 恢复生命值` | `Use /heal to restore health` |
| `essentials.command.hide.description` | `切换隐身模式` | `Toggle vanish mode` |
| `essentials.help.hide` | `使用 /hide 切换隐身模式` | `Use /hide to toggle vanish mode` |
| `essentials.command.home.description` | `传送到家` | `Teleport to a home` |
| `essentials.home.none` | `你还没有设置任何家` | `You have not set any homes` |
| `essentials.teleport.success` | `传送成功！` | `Teleport successful!` |
| `essentials.teleport.warmup_do_not_move` | `传送预热中，请不要移动...` | `Teleporting soon, please do not move...` |
| `essentials.teleport.world_not_found` | `目标世界不存在` | `The destination world does not exist` |
| `essentials.teleport.in_progress` | `你正在传送中` | `You are already teleporting` |
| `essentials.command.homes.description` | `列出所有家` | `List all homes` |
| `essentials.homes.header` | `你的家` | `Your homes` |
| `essentials.homes.hint_sethome` | `使用 /sethome <名称> 设置一个家` | `Use /sethome <name> to set a home` |
| `essentials.command.invsee.description` | `查看玩家背包` | `View a player's inventory` |
| `essentials.help.invsee` | `使用 /invsee <玩家> 查看玩家背包` | `Use /invsee <player> to view a player's inventory` |
| `essentials.command.lobby.description` | `传送到主城` | `Teleport to the lobby` |
| `essentials.help.lobby` | `使用 /lobby 传送到主城` | `Use /lobby to teleport to the lobby` |
| `essentials.command.lock.description` | `锁定容器` | `Lock a container` |
| `essentials.lock.look_at_container` | `§c请看向一个容器` | `§cPlease look at a container` |
| `essentials.lock.locked` | `§a已锁定该容器` | `§aContainer locked` |
| `essentials.lock.not_lockable` | `§c该方块无法锁定` | `§cThis block cannot be locked` |
| `essentials.lock.locked_by_other` | `§c该容器已被其他玩家锁定` | `§cThis container is locked by another player` |
| `essentials.lock.already_yours` | `§e你已经锁定了该容器` | `§eYou have already locked this container` |
| `essentials.lock.disabled` | `§c箱子锁功能已禁用` | `§cThe chest lock feature is disabled` |
| `essentials.help.lock.usage` | `用法: /lock` | `Usage: /lock` |
| `essentials.help.lock` | `看向一个容器并使用此命令来锁定它` | `Look at a container and use this command to lock it` |
| `essentials.command.scoreboard.description` | `切换计分板显示` | `Toggle the scoreboard` |
| `essentials.scoreboard.enabled` | `§a计分板已启用` | `§aScoreboard enabled` |
| `essentials.scoreboard.disabled` | `§c计分板已禁用` | `§cScoreboard disabled` |
| `essentials.scoreboard.already_enabled` | `§e计分板已经启用` | `§eThe scoreboard is already enabled` |
| `essentials.scoreboard.already_disabled` | `§e计分板已经禁用` | `§eThe scoreboard is already disabled` |
| `essentials.scoreboard.enabled_occupied` | `§e计分板已开启，但当前正显示另一个计分板；它关闭后会显示本计分板` | `§eScoreboard enabled, but another scoreboard is showing right now; this one appears when that one is turned off` |
| `essentials.help.scoreboard.usage` | `用法: /scoreboard [on/off]` | `Usage: /scoreboard [on/off]` |
| `essentials.help.scoreboard` | `切换或设置计分板显示状态` | `Toggle or set the scoreboard display` |
| `essentials.command.sethome.description` | `设置家` | `Set a home` |
| `essentials.home.set` | `家已设置！` | `Home set!` |
| `essentials.home.count` | `当前家数量` | `Current homes` |
| `essentials.home.updated` | `家位置已更新！` | `Home location updated!` |
| `essentials.home.limit_reached` | `你已达到最大家数量限制` | `You have reached the maximum number of homes` |
| `essentials.home.hint_delhome` | `使用 /delhome <名称> 删除一个家` | `Use /delhome <name> to delete a home` |
| `essentials.home.invalid_name` | `无效的家名称` | `Invalid home name` |
| `essentials.command.setlobby.description` | `设置主城` | `Set the lobby` |
| `essentials.help.setlobby` | `使用 /setlobby 设置主城` | `Use /setlobby to set the lobby` |
| `essentials.command.setspawn.description` | `设置出生点` | `Set the spawn point` |
| `essentials.help.setspawn` | `使用 /setspawn 设置出生点` | `Use /setspawn to set the spawn point` |
| `essentials.command.setwarp.description` | `创建地标点` | `Create a warp` |
| `essentials.warp.created_with_permission` | `已创建地标点: %s (权限: %s)` | `Created warp: %s (permission: %s)` |
| `essentials.warp.created` | `已创建地标点: ` | `Created warp: ` |
| `essentials.warp.exists` | `地标点已存在: ` | `Warp already exists: ` |
| `essentials.warp.invalid_name` | `无效的地标名称（长度需在1-32字符之间）` | `Invalid warp name (must be 1-32 characters long)` |
| `essentials.warp.disabled` | `地标功能已禁用` | `The warp feature is disabled` |
| `essentials.help.setwarp.usage` | `用法: /setwarp <名称> [权限]` | `Usage: /setwarp <name> [permission]` |
| `essentials.help.setwarp` | `在当前位置创建一个地标点` | `Create a warp at your current location` |
| `essentials.help.setwarp.permission` | `可选：指定访问此地标所需的权限` | `Optional: the permission required to use this warp` |
| `essentials.command.spawn.description` | `传送到出生点` | `Teleport to the spawn point` |
| `essentials.help.spawn` | `使用 /spawn 传送到出生点` | `Use /spawn to teleport to the spawn point` |
| `essentials.command.speed.description` | `调整移动速度` | `Adjust movement speed` |
| `essentials.help.speed` | `使用 /speed <速度> 调整移动速度` | `Use /speed <speed> to adjust movement speed` |
| `essentials.command.tempban.description` | `临时封禁玩家` | `Temporarily ban a player` |
| `essentials.tempban.invalid_duration` | `§c无效的时长格式` | `§cInvalid duration format` |
| `essentials.tempban.duration_example` | `§7示例: 1d, 2h, 30m, 1w, 1d12h30m` | `§7Examples: 1d, 2h, 30m, 1w, 1d12h30m` |
| `essentials.tempban.broadcast` | `§c[临时封禁] §f%s §7被 %s 封禁 %s` | `§c[Temp ban] §f%s §7was banned by %s for %s` |
| `essentials.help.tempban.usage` | `用法: /tempban <玩家> <时长> [原因]` | `Usage: /tempban <player> <duration> [reason]` |
| `essentials.help.tempban` | `临时封禁一个玩家` | `Temporarily ban a player` |
| `essentials.help.tempban.format` | `§7时长格式: 1d(天), 2h(小时), 30m(分钟), 1w(周)` | `§7Duration format: 1d (days), 2h (hours), 30m (minutes), 1w (weeks)` |
| `essentials.help.tempban.combined` | `§7可组合: 1d12h30m = 1天12小时30分钟` | `§7Combinable: 1d12h30m = 1 day 12 hours 30 minutes` |
| `essentials.command.tpaccept.description` | `接受传送请求` | `Accept a teleport request` |
| `essentials.tpa.no_pending` | `没有待处理的传送请求` | `No pending teleport request` |
| `essentials.tpa.accepted` | `已接受传送请求` | `Teleport request accepted` |
| `essentials.tpa.accepted_by` | `%s 接受了你的传送请求` | `%s accepted your teleport request` |
| `essentials.tpa.sender_offline` | `请求发送者已离线` | `The player who sent the request is offline` |
| `essentials.command.tpdeny.description` | `拒绝传送请求` | `Deny a teleport request` |
| `essentials.tpa.denied` | `已拒绝传送请求` | `Teleport request denied` |
| `essentials.command.tpa.description` | `发送传送请求` | `Send a teleport request` |
| `essentials.tpa.player_offline` | `玩家不在线` | `The player is not online` |
| `essentials.tpa.sent` | `传送请求已发送给 %s` | `Teleport request sent to %s` |
| `essentials.tpa.waiting` | `等待对方接受...` | `Waiting for them to accept...` |
| `essentials.tpa.request_to_you` | `%s 请求传送到你身边` | `%s wants to teleport to you` |
| `essentials.tpa.hint` | `使用 /tpaccept 接受，/tpdeny 拒绝` | `Use /tpaccept to accept or /tpdeny to deny` |
| `essentials.tpa.self` | `不能向自己发送传送请求` | `You cannot send a teleport request to yourself` |
| `essentials.tpa.target_has_pending` | `对方有待处理的传送请求` | `That player already has a pending teleport request` |
| `essentials.tpa.cooldown` | `请稍后再发送请求（%d 秒）` | `Please wait before sending another request (%ds)` |
| `essentials.tpa.cross_world` | `不允许跨世界传送` | `Teleporting across worlds is not allowed` |
| `essentials.command.tpahere.description` | `请求玩家传送到你身边` | `Ask a player to teleport to you` |
| `essentials.tpa.request_here` | `%s 请求你传送到他身边` | `%s wants you to teleport to them` |
| `essentials.command.unban.description` | `解除封禁` | `Unban a player` |
| `essentials.unban.plugin_only` | `§e已解除本插件对 %s 的封禁，但服务器封禁名单仍封禁该玩家` | `§eRemoved this plugin's ban on %s, but the server's ban list still bans this player` |
| `essentials.unban.success` | `§a已解除 %s 的封禁` | `§aUnbanned %s` |
| `essentials.unban.broadcast` | `§a[解禁] §f%s §7的封禁已被解除` | `§a[Unban] §f%s §7has been unbanned` |
| `essentials.unban.not_banned` | `§c该玩家未被封禁: ` | `§cThis player is not banned: ` |
| `essentials.help.unban.usage` | `用法: /unban <玩家>` | `Usage: /unban <player>` |
| `essentials.help.unban` | `解除玩家的封禁` | `Unban a player` |
| `essentials.command.unlock.description` | `解锁容器` | `Unlock a container` |
| `essentials.unlock.unlocked` | `§a已解锁该容器` | `§aContainer unlocked` |
| `essentials.unlock.not_locked` | `§c该容器未被锁定` | `§cThis container is not locked` |
| `essentials.unlock.not_owner` | `§c你不是该容器的主人` | `§cYou are not the owner of this container` |
| `essentials.unlock.info_not_locked` | `§7该容器未被锁定` | `§7This container is not locked` |
| `essentials.unlock.info_header` | `§6=== 容器锁定信息 ===` | `§6=== Container Lock Info ===` |
| `essentials.unlock.info_owner` | `§7主人: §f` | `§7Owner: §f` |
| `essentials.unlock.info_location` | `§7位置: §f` | `§7Location: §f` |
| `essentials.help.unlock.usage` | `用法: /unlock` | `Usage: /unlock` |
| `essentials.help.unlock` | `看向一个容器并使用此命令来解锁它` | `Look at a container and use this command to unlock it` |
| `essentials.help.unlock.info` | `/unlock info - 查看锁定信息` | `/unlock info - View lock info` |
| `essentials.command.warp.description` | `传送到地标点` | `Teleport to a warp` |
| `essentials.warp.teleported` | `已传送到地标点: ` | `Teleported to warp: ` |
| `essentials.warp.warmup` | `正在传送，请不要移动...` | `Teleporting, please do not move...` |
| `essentials.warp.world_not_found` | `地标点所在世界不存在` | `The warp's world does not exist` |
| `essentials.warp.no_permission` | `你没有权限使用该地标点` | `You do not have permission to use this warp` |
| `essentials.warp.in_progress` | `你正在传送中，请稍候` | `You are already teleporting, please wait` |
| `essentials.help.warp.usage` | `用法: /warp <名称>` | `Usage: /warp <name>` |
| `essentials.help.warp` | `传送到指定的地标点` | `Teleport to the named warp` |
| `essentials.command.warps.description` | `列出所有地标点` | `List all warps` |
| `essentials.warps.empty` | `没有可用的地标点` | `No warps available` |
| `essentials.warps.header` | `§6=== 地标点列表 ===` | `§6=== Warp List ===` |
| `essentials.warps.permission_required` | `§c[需要权限]` | `§c[Permission required]` |
| `essentials.warps.total` | `§7共 %d 个可用地标点` | `§7Total: %d available warps` |
| `essentials.help.warps.usage` | `用法: /warps` | `Usage: /warps` |
| `essentials.help.warps` | `列出所有你可以访问的地标点` | `List every warp you can use` |
| `essentials.command.whitelist.description` | `白名单管理` | `Manage the whitelist` |
| `essentials.command.wild.description` | `随机传送` | `Random teleport` |
| `essentials.help.wild` | `使用 /wild 随机传送到野外` | `Use /wild to teleport to a random place in the wild` |
| `essentials.warn.removed_unreadable` | `%s：无法读取 %s，因此未检查其中是否残留本模块已删除的设置（UltiKits/UltiEssentials#27）` | `%s: could not read %s, so it was not checked for settings this module has removed (UltiKits/UltiEssentials#27)` |
| `essentials.lock.refusal_open` | `§c该容器被 §f%s §c锁定` | `§cThis container is locked by §f%s` |
| `essentials.lock.refusal_break` | `§c该容器被 §f%s §c锁定，无法破坏` | `§cThis container is locked by §f%s§c and cannot be broken` |
| `essentials.deathpunish.prefix` | `死亡惩罚:` | `Death penalty:` |
| `essentials.deathpunish.money` | `-%.2f金币` | `-%.2f coins` |
| `essentials.deathpunish.items` | `%d件物品掉落` | `%d items dropped` |
| `essentials.deathpunish.exp` | `-%d经验` | `-%d EXP` |
| `essentials.log.ban_update_failed` | `更新封禁记录失败` | `Failed to update ban record` |
| `essentials.log.unban_still_active` | `{} 仍有 {} 条生效的封禁记录（本次尝试解除 {} 条）；报告解封失败` | `{} still has {} active ban record(s) after an attempt to unban {} record(s); reporting the unban as failed` |
| `essentials.ban.kick.title` | `§c你已被封禁` | `§cYou have been banned` |
| `essentials.ban.kick.reason` | `§7原因: §f%s` | `§7Reason: §f%s` |
| `essentials.ban.kick.operator` | `§7操作者: §f%s` | `§7Banned by: §f%s` |
| `essentials.ban.kick.permanent` | `§7时长: §c永久封禁` | `§7Duration: §cPermanent` |
| `essentials.ban.kick.remaining` | `§7剩余时间: §f%s` | `§7Time left: §f%s` |
| `essentials.ban.kick.appeal` | `§7如有异议，请联系服务器管理员` | `§7If you think this is a mistake, contact the server staff` |
| `essentials.duration.expired` | `已过期` | `Expired` |
| `essentials.duration.days` | `%d天` | `%dd` |
| `essentials.duration.hours` | `%d小时` | `%dh` |
| `essentials.duration.minutes` | `%d分钟` | `%dm` |
| `essentials.duration.seconds` | `%d秒` | `%ds` |
| `essentials.log.locks_loaded` | `已将 {} 个箱子锁加载到缓存` | `Loaded {} chest locks into cache` |
| `essentials.log.unlock_not_applied` | `无法移除保护该容器的 {} 条锁记录，因此一条也未移除，全部保留在缓存中——容器仍报告为已锁定，而不是半解锁。位置:{}` | `Could not remove the {} lock record(s) protecting this container, so none of them was removed and all of them stay in the cache -- the container keeps reporting as locked rather than half-unlocked. Locations:{}` |
| `essentials.log.repair_skipped` | `本模块启动时对缺少主键的记录的修复未执行（{}）。JSON 存储中这些记录保持原样，删除或更新它们仍会失败；SQLite 中框架会在启动打开数据表时为它们补上主键，与此设置无关` | `This module's start-up repair of records saved without a primary key did not run ({}). In the JSON store those records stay as they are, and deleting or updating them keeps failing; in SQLite the framework gives them a key when it opens their tables at start-up, whatever this setting says` |
| `essentials.log.repair_skipped_no_config` | `本模块的配置不可用` | `this module's configuration was not available` |
| `essentials.log.repair_skipped_disabled` | `features.data-repair.enabled 为 false` | `features.data-repair.enabled is false` |
| `essentials.log.repair_no_operator` | `{} 没有数据操作器；其记录未作改动` | `No data operator for {}; its records were left untouched` |
| `essentials.log.repair_no_identity` | `一条已存储的 {} 记录没有自身标识，无法为其写入主键；未作改动` | `A stored {} record has no identity of its own, so no key can be written for it; left untouched` |
| `essentials.log.repair_different_key` | `已存储的 {} 记录 {} 已带有不同的主键（{}）；未作改动，不去猜测哪个正确` | `Stored {} record {} already carries a different primary key ({}); left untouched rather than guessing which is right` |
| `essentials.log.repair_shared_identity` | `{} 条已存储的 {} 记录共用标识 {}；未作改动，因为修复其中一条会删除其他记录` | `{} stored {} records share the identity {}; left untouched, because repairing one of them would delete the others` |
| `essentials.log.repair_key_taken` | `另一条已存储的 {} 记录已将 {} 作为主键；以它标识的记录未作改动，以免冲突` | `Another stored {} record already holds {} as its primary key; the record identified by it is left untouched rather than colliding with it` |
| `essentials.log.repair_flush_failed` | `已修复的 {} 记录无法写入磁盘，因此报告为未改动；下次启动时会再次修复` | `Repaired {} records could not be written to disk, so they are reported as untouched; the repair will run again on the next start-up` |
| `essentials.log.repair_partial` | `尝试为 {} 条 {} 记录写入主键，但之后只有 {} 条带有主键；其余报告为未改动` | `Attempted to write a primary key for {} {} record(s) but only {} carry one afterwards; the rest are reported as untouched` |
| `essentials.log.repair_rolled_back` | `修复 {} 条 {} 记录失败，整次尝试已回滚，未作任何改动。本应重写的记录为:{}` | `Repairing {} {} record(s) failed and the whole attempt was rolled back, so nothing was changed. The records it would have rewritten were:{}` |
| `essentials.log.repair_type_done` | `已修复 {} 条 {} 记录的存储主键；{} 条未作改动` | `Repaired the stored primary key of {} {} record(s); left {} untouched` |
| `essentials.log.repair_summary` | `UltiKits/UltiEssentials#34 修复之前写入的记录：已修复 {} 条，{} 条未作改动。此操作只执行一次——已修复的记录不会再次处理。` | `Records written before UltiKits/UltiEssentials#34 was fixed: {} repaired, {} left untouched. This runs once -- a repaired record is not visited again.` |
| `essentials.log.home_update_failed` | `更新家失败` | `Failed to update home` |
| `essentials.log.home_move_not_stored` | `家 '{}'（玩家 {}）移动后读回仍为 {}，目标位置为 {}；报告移动失败` | `Home '{}' of player {} still reads as {} after moving it to {}; reporting the move as failed` |
| `essentials.log.home_absent` | `不存在` | `absent` |
| `essentials.log.home_delete_not_applied` | `家 '{}'（玩家 {}）在删除记录 {} 后仍在存储中；报告删除失败` | `Home '{}' of player {} is still stored after a delete of record {}; reporting the deletion as failed` |
| `essentials.log.name_prefix_failed` | `无法更新 {} 的名称前缀；每次更新都会重试，在该玩家的一次更新成功之前不会再次记录此失败` | `Could not update the name prefix for {}; it will be retried on every update, and this failure is not logged again until an update for that player succeeds` |
| `essentials.log.name_prefix_recovered` | `{} 的名称前缀已恢复更新` | `The name prefix for {} updates again` |
| `essentials.log.name_prefix_clear_failed` | `无法清除玩家 {} 的名称前缀队伍；其他队伍仍已清除` | `Could not clear the name-prefix team of player {}; the other teams were still cleared` |
| `essentials.log.scheduled_missing_interval` | `无效的定时命令条目（缺少间隔）：{}` | `Invalid scheduled command entry (missing interval): {}` |
| `essentials.log.scheduled_invalid_interval` | `定时命令条目中的间隔无效：{}` | `Invalid interval in scheduled command entry: {}` |
| `essentials.log.scheduled_interval_not_positive` | `定时命令条目中的间隔必须为正数：{}` | `Interval must be positive in scheduled command entry: {}` |
| `essentials.log.scheduled_empty_command` | `定时命令条目中的命令为空：{}` | `Empty command in scheduled command entry: {}` |
| `essentials.log.scheduled_started` | `已安排定时命令（每 {} 秒）：{}` | `Scheduled command (every {}s): {}` |
| `essentials.log.scoreboard_manager_missing` | `无法获取计分板管理器，计分板功能已禁用` | `Failed to get scoreboard manager, scoreboard feature disabled` |
| `essentials.log.sidebar_failed` | `无法更新 {} 的侧边栏；每次计分板更新都会重试，在该玩家的一次更新成功之前不会再次记录此失败` | `Could not update the sidebar for {}; it will be retried on every scoreboard update, and this failure is not logged again until an update for that player succeeds` |
| `essentials.log.sidebar_recovered` | `{} 的侧边栏已恢复更新` | `The sidebar for {} updates again` |
| `essentials.log.scoreboard_reset_failed` | `无法将 {} 恢复到主计分板；其他玩家仍已重置` | `Could not return {} to the main scoreboard; the other players were still reset` |
| `essentials.log.scoreboard_other_sidebar` | `UltiSideBar 的侧边栏（其 sidebar.yml 中已开启）也已开启：每位玩家保留先显示的那个侧边栏，另一个在它关闭后显示` | `UltiSideBar's sidebar (enabled in its sidebar.yml) is also enabled: each player keeps whichever sidebar is shown first, and the other one appears when that one is turned off` |
| `essentials.log.sidebar_reload_failed` | `重载后无法重建 {} 的侧边栏；将在下次计分板更新时重试，其他玩家仍已恢复` | `Could not rebuild the sidebar for {} after a reload; it will be retried on the next scoreboard update, and the other players were still restored` |
| `essentials.teleport.cancelled_moved` | `§c你移动了，传送已取消` | `§cTeleport cancelled: you moved` |
| `essentials.teleport.warmup` | `§e%d 秒后传送，请不要移动...` | `§eTeleporting in %ds, please do not move...` |
| `essentials.tpa.denied_notice` | `你的传送请求被拒绝了` | `Your teleport request was denied` |
| `essentials.tpa.expired` | `传送请求已超时` | `The teleport request has expired` |
| `essentials.log.warp_delete_not_applied` | `地标点 '{}' 在删除记录 {} 后仍在存储中；报告删除失败` | `Warp '{}' is still stored after a delete of record {}; reporting the deletion as failed` |
| `essentials.scoreboard.default_title` | `&6&l服务器信息` | `&6&lServer Info` |
| `essentials.scoreboard.default_lines` | `&7欢迎, &e%player_name%<br>&7<br>&6在线玩家: &f%online_players%/%max_players%<br>&6当前世界: &f%player_world%<br>&7<br>&6生命值: &c%player_health%<br>&6饥饿值: &a%player_food%<br>&6等级: &e%player_level%<br>&7<br>&ewww.example.com` | `&7Welcome, &e%player_name%<br>&7<br>&6Online: &f%online_players%/%max_players%<br>&6World: &f%player_world%<br>&7<br>&6Health: &c%player_health%<br>&6Food: &a%player_food%<br>&6Level: &e%player_level%<br>&7<br>&ewww.example.com` |
| `essentials.tabbar.default_header` | `&6=== 服务器名称 ===` | `&6=== Server Name ===` |
| `essentials.tabbar.default_footer` | `&7在线: &e%online%&7/&e%max%` | `&7Online: &e%online%&7/&e%max%` |
| `essentials.scheduled-commands.default_commands` | `300:say 服务器已上线!<br>600:say 提醒: 请遵守服务器规则!` | `300:say Server is online!<br>600:say Reminder: follow server rules!` |
| `essentials.deathpunish.default_commands` | `say {PLAYER} 死亡了!` | `say {PLAYER} died!` |
| `essentials.motd.default_line1` | `&6欢迎来到我们的服务器!` | `&6Welcome to our server!` |
| `essentials.motd.default_line2` | `&7由 UltiTools 强力驱动` | `&7Powered by UltiTools` |
| Removed (runtime rendering no longer saves built-in text) | `已按服务器语言写入 %s 中的内置文本，但保存失败：%s` | `Could not save %s after writing its built-in text in the server's language: %s` |
| `essentials.command.banip.description` | `永久封禁 IP 地址` | `Permanently ban an IP address` |
| `essentials.command.unbanip.description` | `解除本模块的 IP 封禁` | `Lift this module's IP bans` |
| `essentials.help.banip.usage` | `用法: /banip <IP> [原因]` | `Usage: /banip <ip> [reason]` |
| `essentials.help.unbanip.usage` | `用法: /unbanip <IP>` | `Usage: /unbanip <ip>` |
| `essentials.ipban.invalid` | `§c请输入 IPv4 或 IPv6 数值地址，不带端口、作用域或 CIDR 后缀` | `§cEnter a numeric IPv4 or IPv6 address, without a port, scope or CIDR suffix` |
| `essentials.ipban.success` | `§a已在本插件中封禁 IP %s` | `§aBanned IP %s in this plugin's store` |
| `essentials.ipban.already_banned` | `§c此 IP 已被封禁: %s` | `§cThis IP is already banned: %s` |
| `essentials.ipban.failed` | `§c无法保存 IP 封禁: %s，未确认成功` | `§cFailed to save IP ban: %s. No success was confirmed` |
| `essentials.ipban.broadcast` | `§c[IP封禁] §f%s §7被 %s 封禁，原因: %s` | `§c[IP ban] §f%s §7was banned by %s. Reason: %s` |
| `essentials.ipunban.failed` | `§c无法解除 IP 封禁: %s，仍有生效的记录` | `§cFailed to lift IP ban: %s. An active record remains` |
| `essentials.ipunban.plugin_only` | `§e已解除本插件对 %s 的 IP 封禁，但服务器的 IP 封禁名单仍封禁该地址` | `§eRemoved this plugin's IP bans for %s, but the server's IP ban list still bans this address` |
| `essentials.ipunban.server_only` | `§e本插件没有 %s 的生效 IP 封禁，但服务器的 IP 封禁名单仍封禁该地址` | `§eNo active IP ban in this plugin for %s, but the server's IP ban list bans this address` |
| `essentials.ipunban.success` | `§a已解除本插件对 %s 的 IP 封禁，独立的玩家封禁可能仍然生效` | `§aRemoved this plugin's IP bans for %s; separate player bans may still apply` |
| `essentials.ipunban.not_banned` | `§c本插件没有 %s 的生效 IP 封禁` | `§cNo active IP ban in this plugin for %s` |
| `essentials.ipunban.broadcast` | `§a[IP解封] §f%s §7在本插件中已无生效的 IP 封禁，独立的玩家封禁可能仍然生效` | `§a[IP unban] §f%s §7has no remaining active IP ban in this plugin; separate player bans may still apply` |
| `essentials.config.essentials.features.back.enabled` | `启用 /back 返回命令` | `Enable the /back command` |
| `essentials.config.essentials.features.spawn.enabled` | `启用 /spawn 出生点命令` | `Enable the /spawn command` |
| `essentials.config.essentials.features.lobby.enabled` | `启用 /lobby 主城命令` | `Enable the /lobby command` |
| `essentials.config.essentials.features.wild.enabled` | `启用 /wild 随机传送` | `Enable /wild random teleport` |
| `essentials.config.essentials.features.wild.max-range` | `随机传送最大范围` | `Maximum random teleport range` |
| `essentials.config.essentials.features.wild.min-range` | `随机传送最小范围` | `Minimum random teleport range` |
| `essentials.config.essentials.features.wild.cooldown` | `随机传送冷却时间(秒)，0 为不冷却` | `Random teleport cooldown (seconds); 0 for no cooldown` |
| `essentials.config.essentials.features.fly.enabled` | `启用 /fly 飞行命令` | `Enable the /fly command` |
| `essentials.config.essentials.features.heal.enabled` | `启用 /heal 治疗命令` | `Enable the /heal command` |
| `essentials.config.essentials.features.speed.enabled` | `启用 /speed 速度命令` | `Enable the /speed command` |
| `essentials.config.essentials.features.speed.max-speed` | `最大速度倍数` | `Maximum speed multiplier` |
| `essentials.config.essentials.features.gamemode.enabled` | `启用 /gm 游戏模式命令` | `Enable the /gm game mode command` |
| `essentials.config.essentials.features.hide.enabled` | `启用 /hide 隐身命令` | `Enable the /hide vanish command` |
| `essentials.config.essentials.features.invsee.enabled` | `启用 /invsee 查看背包命令` | `Enable the /invsee inventory view command` |
| `essentials.config.essentials.features.whitelist.enabled` | `启用 /wl 白名单命令` | `Enable the /wl whitelist command` |
| `essentials.config.essentials.features.motd.enabled` | `启用 MOTD 自定义` | `Enable the custom MOTD` |
| `essentials.config.essentials.features.tab-bar.enabled` | `启用 Tab 栏自定义` | `Enable the custom tab list` |
| `essentials.config.essentials.features.home.enabled` | `启用 /home 家系统` | `Enable the /home system` |
| `essentials.config.essentials.features.home.default-max-homes` | `默认最大家数量` | `Default maximum number of homes` |
| `essentials.config.essentials.features.home.teleport-warmup` | `传送预热时间(秒)，0为立即传送` | `Teleport warmup (seconds); 0 to teleport immediately` |
| `essentials.config.essentials.features.home.cancel-on-move` | `移动时取消传送` | `Cancel the teleport when the player moves` |
| `essentials.config.essentials.features.tpa.enabled` | `启用 /tpa 传送请求` | `Enable /tpa teleport requests` |
| `essentials.config.essentials.features.tpa.timeout` | `传送请求超时时间(秒)` | `Teleport request timeout (seconds)` |
| `essentials.config.essentials.features.tpa.cooldown` | `发送请求冷却时间(秒)` | `Cooldown between sent requests (seconds)` |
| `essentials.config.essentials.features.tpa.allow-cross-world` | `允许跨世界传送` | `Allow teleporting across worlds` |
| `essentials.config.essentials.features.warp.enabled` | `启用 /warp 地标系统` | `Enable the /warp system` |
| `essentials.config.essentials.features.warp.teleport-warmup` | `地标传送预热时间(秒)` | `Warp teleport warmup (seconds)` |
| `essentials.config.essentials.features.ban.enabled` | `允许创建新封禁，并在登录时执行封禁检查。关闭后仍可使用 /banlist、/unban 和 /unbanip。` | `Allow new bans and enforce bans at login. When disabled, /banlist, /unban and /unbanip remain available.` |
| `essentials.config.essentials.features.ban.broadcast-ban` | `广播封禁消息` | `Broadcast ban messages` |
| `essentials.config.essentials.features.ban.broadcast-unban` | `广播解禁消息` | `Broadcast unban messages` |
| `essentials.config.essentials.features.scoreboard.enabled` | `启用计分板功能` | `Enable the scoreboard` |
| `essentials.config.essentials.features.scoreboard.auto-enable` | `玩家进入时自动启用计分板` | `Turn the scoreboard on automatically when a player joins` |
| `essentials.config.essentials.features.scoreboard.update-interval` | `计分板更新间隔(秒)` | `Scoreboard update interval (seconds)` |
| `essentials.config.essentials.features.scoreboard.title` | `计分板标题 (支持PlaceholderAPI)` | `Scoreboard title (supports PlaceholderAPI)` |
| `essentials.config.essentials.features.scoreboard.lines` | `计分板内容行 (支持PlaceholderAPI)` | `Scoreboard lines (supports PlaceholderAPI)` |
| `essentials.config.essentials.features.scheduled-commands.enabled` | `Enable scheduled command execution / 启用定时命令执行` | `Enable scheduled command execution` |
| `essentials.config.essentials.features.scheduled-commands.commands` | `Scheduled commands, format: interval_seconds:command / 定时命令列表，格式: 间隔秒数:命令` | `Scheduled commands, format: interval_seconds:command` |
| `essentials.config.essentials.features.chestlock.enabled` | `启用箱子锁功能` | `Enable chest locks` |
| `essentials.config.essentials.features.chestlock.admin-bypass` | `管理员可以绕过锁定` | `Administrators can bypass locks` |
| `essentials.config.essentials.features.deathpunish.enabled` | `启用死亡惩罚` | `Enable death punishment` |
| `essentials.config.essentials.features.deathpunish.money.enabled` | `启用金币惩罚` | `Enable the money penalty` |
| `essentials.config.essentials.features.deathpunish.money.percent` | `掉落金币百分比` | `Percentage of money dropped` |
| `essentials.config.essentials.features.deathpunish.money.max` | `最大掉落金币 (0为无限制)` | `Maximum money dropped (0 for no limit)` |
| `essentials.config.essentials.features.deathpunish.item.enabled` | `启用物品掉落惩罚` | `Enable the item drop penalty` |
| `essentials.config.essentials.features.deathpunish.item.drop-chance` | `物品掉落概率(%)` | `Item drop chance (%)` |
| `essentials.config.essentials.features.deathpunish.item.keep-other` | `保留未掉落的物品` | `Keep the items that are not dropped` |
| `essentials.config.essentials.features.deathpunish.item.whitelist` | `物品白名单(不会掉落)` | `Item whitelist (never dropped)` |
| `essentials.config.essentials.features.deathpunish.exp.enabled` | `启用经验惩罚` | `Enable the experience penalty` |
| `essentials.config.essentials.features.deathpunish.exp.percent` | `额外经验损失百分比` | `Percentage of additional experience lost` |
| `essentials.config.essentials.features.deathpunish.command.enabled` | `启用命令惩罚` | `Enable the command penalty` |
| `essentials.config.essentials.features.deathpunish.command.commands` | `死亡执行的命令 ({PLAYER}为玩家名)` | `Commands run on death ({PLAYER} is the player name)` |
| `essentials.config.essentials.features.deathpunish.world-whitelist` | `不进行惩罚的世界` | `Worlds where no penalty applies` |
| `essentials.config.essentials.features.nameprefix.enabled` | `启用头顶称号` | `Enable name prefixes above heads` |
| `essentials.config.essentials.features.nameprefix.prefix-format` | `前缀格式 (支持PlaceholderAPI)` | `Prefix format (supports PlaceholderAPI)` |
| `essentials.config.essentials.features.nameprefix.suffix-format` | `后缀格式 (支持PlaceholderAPI)` | `Suffix format (supports PlaceholderAPI)` |
| `essentials.config.essentials.features.nameprefix.update-interval` | `更新间隔(秒)` | `Update interval (seconds)` |
| `essentials.config.essentials.features.commandalias.enabled` | `启用命令别名` | `Enable command aliases` |
| `essentials.config.essentials.features.commandalias.aliases` | `命令别名映射 (别名: 原命令)` | `Command alias map (alias: original command)` |
| `essentials.config.essentials.features.data-repair.enabled` | `启动时修复 JSON 存储中缺少主键的旧记录（家、地标点、封禁、容器锁）；关闭后这些记录无法删除或更新。SQLite 中框架会在启动时修复它们，与此设置无关` | `At start-up, repair old records saved without a primary key (homes, warps, bans, container locks) in the JSON store; when off, those records cannot be deleted or updated. In SQLite the framework repairs them at start-up whatever this setting says` |
| `essentials.config.lobby.lobby.location.world` | `主城世界名称` | `Lobby world name` |
| `essentials.config.lobby.lobby.location.x` | `X 坐标` | `X coordinate` |
| `essentials.config.lobby.lobby.location.y` | `Y 坐标` | `Y coordinate` |
| `essentials.config.lobby.lobby.location.z` | `Z 坐标` | `Z coordinate` |
| `essentials.config.lobby.lobby.location.yaw` | `水平朝向` | `Horizontal facing (yaw)` |
| `essentials.config.lobby.lobby.location.pitch` | `垂直朝向` | `Vertical facing (pitch)` |
| `essentials.config.motd.motd.line1` | `MOTD 第一行` | `MOTD first line` |
| `essentials.config.motd.motd.line2` | `MOTD 第二行` | `MOTD second line` |
| `essentials.config.motd.motd.max-players` | `显示的最大玩家数 (-1 使用服务器默认)` | `Maximum player count shown (-1 uses the server's default)` |
| `essentials.config.spawn.spawn.location.world` | `出生点世界名称` | `Spawn world name` |
| `essentials.config.spawn.spawn.location.x` | `X 坐标` | `X coordinate` |
| `essentials.config.spawn.spawn.location.y` | `Y 坐标` | `Y coordinate` |
| `essentials.config.spawn.spawn.location.z` | `Z 坐标` | `Z coordinate` |
| `essentials.config.spawn.spawn.location.yaw` | `水平朝向` | `Horizontal facing (yaw)` |
| `essentials.config.spawn.spawn.location.pitch` | `垂直朝向` | `Vertical facing (pitch)` |
| `essentials.config.spawn.spawn.teleport-on-first-join` | `首次加入时传送到出生点` | `Teleport to the spawn on first join` |
| `essentials.config.spawn.spawn.teleport-on-respawn` | `重生时传送到出生点` | `Teleport to the spawn on respawn` |
| `essentials.config.tabbar.tabbar.header` | `Tab 栏头部` | `Tab list header` |
| `essentials.config.tabbar.tabbar.footer` | `Tab 栏底部，支持 %online% %max% 变量` | `Tab list footer; supports the %online% and %max% variables` |
