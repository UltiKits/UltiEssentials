package com.ultikits.plugins.essentials.config;

import com.ultikits.ultitools.abstracts.AbstractConfigEntity;
import com.ultikits.ultitools.annotations.ConfigEntity;
import com.ultikits.ultitools.annotations.ConfigEntry;
import com.ultikits.ultitools.annotations.config.NotEmpty;
import com.ultikits.ultitools.annotations.config.Range;
import lombok.Getter;
import lombok.Setter;

/**
 * Main configuration class for UltiEssentials.
 * Controls feature toggles and common parameters.
 */
@Getter
@Setter
@ConfigEntity("config/essentials.yml")
public class EssentialsConfig extends AbstractConfigEntity {

    // ============ 传送类功能 ============
    @ConfigEntry(path = "features.back.enabled", comment = "{essentials.config.essentials.features.back.enabled}")
    private boolean backEnabled = true;

    @ConfigEntry(path = "features.spawn.enabled", comment = "{essentials.config.essentials.features.spawn.enabled}")
    private boolean spawnEnabled = true;

    @ConfigEntry(path = "features.lobby.enabled", comment = "{essentials.config.essentials.features.lobby.enabled}")
    private boolean lobbyEnabled = true;

    @ConfigEntry(path = "features.wild.enabled", comment = "{essentials.config.essentials.features.wild.enabled}")
    private boolean wildEnabled = true;

    @Range(min = 100, max = 100000)
    @ConfigEntry(path = "features.wild.max-range", comment = "{essentials.config.essentials.features.wild.max-range}")
    private int wildMaxRange = 10000;

    @Range(min = 10, max = 10000)
    @ConfigEntry(path = "features.wild.min-range", comment = "{essentials.config.essentials.features.wild.min-range}")
    private int wildMinRange = 100;

    // Seconds between two /wild uses by one player; 0 means no cooldown. Bound to /wild through the
    // framework's config-bound @CmdCD on WildCommand#wildTeleport, so this field is the only place
    // the default lives, and /ul reload applies a new value (UltiKits/UltiEssentials#27,
    // UltiKits/UltiTools-Reborn#531). Must stay an int: the binding accepts only integral fields.
    // Deliberately no @Range: the binding owns the range (0 to Integer.MAX_VALUE), refusing the
    // module at load and keeping the running value with a WARNING on reload. A module @Range would
    // pre-empt that on reload by aborting the whole reload part-way.
    // previousComments: the comment release v1.0.0 wrote here, before the catalogue text gained ", 0 for no cooldown".
    // Registered so an upgraded file's copy counts as the framework's own and follows the server's language; any other
    // text above this key stays the operator's (maintainer decision 2026-10-04; UltiKits/UltiEssentials#73).
    @ConfigEntry(path = "features.wild.cooldown", comment = "{essentials.config.essentials.features.wild.cooldown}",
            previousComments = {"随机传送冷却时间(秒)"})
    private int wildCooldown = 60;

    // Restored with the implemented staff summon (#53); an operator's existing false is preserved.
    // Register v1.0.0's shipped comment so upgraded files follow the server's language;
    // any other text above this key stays the operator's, as for wild cooldown (#73).
    @ConfigEntry(path = "features.recall.enabled", comment = "{essentials.config.essentials.features.recall.enabled}",
            previousComments = {"启用 /recall 召回命令"})
    private boolean recallEnabled = true;

    // ============ 玩家状态功能 ============
    @ConfigEntry(path = "features.fly.enabled", comment = "{essentials.config.essentials.features.fly.enabled}")
    private boolean flyEnabled = true;

    @ConfigEntry(path = "features.heal.enabled", comment = "{essentials.config.essentials.features.heal.enabled}")
    private boolean healEnabled = true;

    @ConfigEntry(path = "features.speed.enabled", comment = "{essentials.config.essentials.features.speed.enabled}")
    private boolean speedEnabled = true;

    @Range(min = 1, max = 10)
    @ConfigEntry(path = "features.speed.max-speed", comment = "{essentials.config.essentials.features.speed.max-speed}")
    private int speedMaxSpeed = 10;

    @ConfigEntry(path = "features.gamemode.enabled", comment = "{essentials.config.essentials.features.gamemode.enabled}")
    private boolean gamemodeEnabled = true;

    @ConfigEntry(path = "features.hide.enabled", comment = "{essentials.config.essentials.features.hide.enabled}")
    private boolean hideEnabled = true;

    // ============ 管理类功能 ============
    @ConfigEntry(path = "features.invsee.enabled", comment = "{essentials.config.essentials.features.invsee.enabled}")
    private boolean invseeEnabled = true;

    @ConfigEntry(path = "features.whitelist.enabled", comment = "{essentials.config.essentials.features.whitelist.enabled}")
    private boolean whitelistEnabled = true;

    // ============ 监听器功能 ============
    @ConfigEntry(path = "features.motd.enabled", comment = "{essentials.config.essentials.features.motd.enabled}")
    private boolean motdEnabled = true;

    @ConfigEntry(path = "features.tab-bar.enabled", comment = "{essentials.config.essentials.features.tab-bar.enabled}")
    private boolean tabBarEnabled = true;

    // ============ Home 系统功能 ============
    @ConfigEntry(path = "features.home.enabled", comment = "{essentials.config.essentials.features.home.enabled}")
    private boolean homeEnabled = true;

    @Range(min = 1, max = 100)
    @ConfigEntry(path = "features.home.default-max-homes", comment = "{essentials.config.essentials.features.home.default-max-homes}")
    private int homeDefaultMaxHomes = 3;

    @Range(min = 0, max = 60)
    @ConfigEntry(path = "features.home.teleport-warmup", comment = "{essentials.config.essentials.features.home.teleport-warmup}")
    private int homeTeleportWarmup = 3;

    @ConfigEntry(path = "features.home.cancel-on-move", comment = "{essentials.config.essentials.features.home.cancel-on-move}")
    private boolean homeCancelOnMove = true;

    // ============ TPA 传送功能 ============
    @ConfigEntry(path = "features.tpa.enabled", comment = "{essentials.config.essentials.features.tpa.enabled}")
    private boolean tpaEnabled = true;

    @Range(min = 5, max = 300)
    @ConfigEntry(path = "features.tpa.timeout", comment = "{essentials.config.essentials.features.tpa.timeout}")
    private int tpaTimeout = 30;

    @Range(min = 0, max = 600)
    @ConfigEntry(path = "features.tpa.cooldown", comment = "{essentials.config.essentials.features.tpa.cooldown}")
    private int tpaCooldown = 10;

    @ConfigEntry(path = "features.tpa.allow-cross-world", comment = "{essentials.config.essentials.features.tpa.allow-cross-world}")
    private boolean tpaAllowCrossWorld = true;

    // ============ Warp 地标功能 ============
    @ConfigEntry(path = "features.warp.enabled", comment = "{essentials.config.essentials.features.warp.enabled}")
    private boolean warpEnabled = true;

    @Range(min = 0, max = 60)
    @ConfigEntry(path = "features.warp.teleport-warmup", comment = "{essentials.config.essentials.features.warp.teleport-warmup}")
    private int warpTeleportWarmup = 3;

    // ============ Ban 封禁系统 ============
    @ConfigEntry(path = "features.ban.enabled", comment = "{essentials.config.essentials.features.ban.enabled}",
            previousComments = {"Enable the ban system", "启用封禁系统"})
    private boolean banEnabled = true;

    @ConfigEntry(path = "features.ban.broadcast-ban", comment = "{essentials.config.essentials.features.ban.broadcast-ban}")
    private boolean banBroadcast = true;

    @ConfigEntry(path = "features.ban.broadcast-unban", comment = "{essentials.config.essentials.features.ban.broadcast-unban}")
    private boolean unbanBroadcast = true;

    // ============ Scoreboard 计分板 ============
    @ConfigEntry(path = "features.scoreboard.enabled", comment = "{essentials.config.essentials.features.scoreboard.enabled}")
    private boolean scoreboardEnabled = true;

    @ConfigEntry(path = "features.scoreboard.auto-enable", comment = "{essentials.config.essentials.features.scoreboard.auto-enable}")
    private boolean scoreboardAutoEnable = true;

    @Range(min = 1, max = 60)
    @ConfigEntry(path = "features.scoreboard.update-interval", comment = "{essentials.config.essentials.features.scoreboard.update-interval}")
    private int scoreboardUpdateInterval = 1;

    @NotEmpty
    @ConfigEntry(path = "features.scoreboard.title", comment = "{essentials.config.essentials.features.scoreboard.title}")
    private String scoreboardTitle = SHIPPED_SCOREBOARD_TITLE;

    @ConfigEntry(path = "features.scoreboard.lines", comment = "{essentials.config.essentials.features.scoreboard.lines}")
    private java.util.List<String> scoreboardLines = SHIPPED_SCOREBOARD_LINES;

    // ============ Scheduled Commands ============
    @ConfigEntry(path = "features.scheduled-commands.enabled", comment = "{essentials.config.essentials.features.scheduled-commands.enabled}")
    private boolean scheduledCommandsEnabled = false;

    @ConfigEntry(path = "features.scheduled-commands.commands",
        comment = "{essentials.config.essentials.features.scheduled-commands.commands}")
    private java.util.List<String> scheduledCommands = SHIPPED_SCHEDULED_COMMANDS;

    // ============ ChestLock 箱子锁 ============
    @ConfigEntry(path = "features.chestlock.enabled", comment = "{essentials.config.essentials.features.chestlock.enabled}")
    private boolean chestLockEnabled = true;

    @ConfigEntry(path = "features.chestlock.admin-bypass", comment = "{essentials.config.essentials.features.chestlock.admin-bypass}")
    private boolean chestLockAdminBypass = true;

    // ============ DeathPunish 死亡惩罚 ============
    @ConfigEntry(path = "features.deathpunish.enabled", comment = "{essentials.config.essentials.features.deathpunish.enabled}")
    private boolean deathPunishEnabled = false;

    @ConfigEntry(path = "features.deathpunish.money.enabled", comment = "{essentials.config.essentials.features.deathpunish.money.enabled}")
    private boolean deathPunishMoneyEnabled = false;

    @Range(min = 0, max = 100)
    @ConfigEntry(path = "features.deathpunish.money.percent", comment = "{essentials.config.essentials.features.deathpunish.money.percent}")
    private double deathPunishMoneyPercent = 10.0;

    @Range(min = 0, max = 1000000)
    @ConfigEntry(path = "features.deathpunish.money.max", comment = "{essentials.config.essentials.features.deathpunish.money.max}")
    private double deathPunishMoneyMax = 1000.0;

    @ConfigEntry(path = "features.deathpunish.item.enabled", comment = "{essentials.config.essentials.features.deathpunish.item.enabled}")
    private boolean deathPunishItemDropEnabled = false;

    @Range(min = 0, max = 100)
    @ConfigEntry(path = "features.deathpunish.item.drop-chance", comment = "{essentials.config.essentials.features.deathpunish.item.drop-chance}")
    private double deathPunishItemDropChance = 50.0;

    @ConfigEntry(path = "features.deathpunish.item.keep-other", comment = "{essentials.config.essentials.features.deathpunish.item.keep-other}")
    private boolean deathPunishKeepOtherItems = true;

    @ConfigEntry(path = "features.deathpunish.item.whitelist", comment = "{essentials.config.essentials.features.deathpunish.item.whitelist}")
    private java.util.List<String> deathPunishItemWhitelist = java.util.Arrays.asList(
        "DIAMOND_SWORD",
        "DIAMOND_PICKAXE"
    );

    @ConfigEntry(path = "features.deathpunish.exp.enabled", comment = "{essentials.config.essentials.features.deathpunish.exp.enabled}")
    private boolean deathPunishExpEnabled = false;

    @Range(min = 0, max = 100)
    @ConfigEntry(path = "features.deathpunish.exp.percent", comment = "{essentials.config.essentials.features.deathpunish.exp.percent}")
    private double deathPunishExpPercent = 20.0;

    @ConfigEntry(path = "features.deathpunish.command.enabled", comment = "{essentials.config.essentials.features.deathpunish.command.enabled}")
    private boolean deathPunishCommandEnabled = false;

    @ConfigEntry(path = "features.deathpunish.command.commands", comment = "{essentials.config.essentials.features.deathpunish.command.commands}")
    private java.util.List<String> deathPunishCommands = SHIPPED_DEATHPUNISH_COMMANDS;

    @ConfigEntry(path = "features.deathpunish.world-whitelist", comment = "{essentials.config.essentials.features.deathpunish.world-whitelist}")
    private java.util.List<String> deathPunishWorldWhitelist = java.util.Arrays.asList(
        "world_creative"
    );

    // ============ NamePrefix 头顶称号 ============
    @ConfigEntry(path = "features.nameprefix.enabled", comment = "{essentials.config.essentials.features.nameprefix.enabled}")
    private boolean namePrefixEnabled = false;

    @ConfigEntry(path = "features.nameprefix.prefix-format", comment = "{essentials.config.essentials.features.nameprefix.prefix-format}")
    private String namePrefixFormat = "&7[&e%vault_prefix%&7] ";

    @ConfigEntry(path = "features.nameprefix.suffix-format", comment = "{essentials.config.essentials.features.nameprefix.suffix-format}")
    private String nameSuffixFormat = "";

    @Range(min = 1, max = 60)
    @ConfigEntry(path = "features.nameprefix.update-interval", comment = "{essentials.config.essentials.features.nameprefix.update-interval}")
    private int namePrefixUpdateInterval = 5;

    // ============ CommandAlias 命令别名 ============
    @ConfigEntry(path = "features.commandalias.enabled", comment = "{essentials.config.essentials.features.commandalias.enabled}")
    private boolean commandAliasEnabled = true;

    /**
     * The alias map a new install writes: {@code day} and {@code night} only. It has no {@code gmc}, {@code gms},
     * {@code gma} or {@code gmsp} entry: those names are this module's own shortcut commands
     * ({@code GmCreativeCommand}, {@code GmSurvivalCommand}, {@code GmAdventureCommand}, {@code GmSpectatorCommand},
     * permission {@code ultiessentials.gamemode.self}), and an alias of the same name rewrote them to vanilla
     * {@code /gamemode}, with its own permission, before the shortcut could run (maintainer decisions 2026-10-14:
     * remove all four, and give {@code /gma} a module command so every shortcut still has one). No shipped alias
     * may have a module command's name; {@code ShippedAliasesShadowNoCommandTest} checks every command class.
     *
     * <p>This is a default only. It cannot overwrite an operator's configuration: the framework uses it when
     * {@code features.commandalias.aliases} is absent from {@code config/essentials.yml}, and a file that already
     * lists the four entries (every install made by an earlier build) keeps them in memory and on disk, byte for
     * byte (framework rule: operator-written configuration is never rewritten). Such an install keeps sending those
     * four commands to vanilla {@code /gamemode} until the operator deletes the entries; README says so. Tested by
     * {@code EssentialsConfigTextTest.ShippedCommandAliases}.</p>
     */
    @ConfigEntry(path = "features.commandalias.aliases", comment = "{essentials.config.essentials.features.commandalias.aliases}")
    private java.util.Map<String, String> commandAliases = new java.util.HashMap<String, String>() {{
        put("day", "time set day");
        put("night", "time set night");
    }};

    // ============ 启动数据修复 Start-up data repair ============
    // Kept in the `features.` namespace because it is the only namespace this file uses; a lone
    // top-level key would be a convention decision of its own. What it controls is a repair, not a
    // feature -- see EntityIdBackfillService and FEATURES.md's `ultiessentials.storedkey.repair`.
    @ConfigEntry(path = "features.data-repair.enabled",
            comment = "{essentials.config.essentials.features.data-repair.enabled}")
    private boolean dataRepairEnabled = true;

    // ============ Config text materializer (maintainer decision 2026-09-25, UltiKits/UltiEssentials#26) ============

    private static final String SHIPPED_SCOREBOARD_TITLE = "&6&l服务器信息";

    private static final java.util.List<String> SHIPPED_SCOREBOARD_LINES = java.util.Collections.unmodifiableList(java.util.Arrays.asList(
        "&7欢迎, &e%player_name%",
        "&7",
        "&6在线玩家: &f%online_players%/%max_players%",
        "&6当前世界: &f%player_world%",
        "&7",
        "&6生命值: &c%player_health%",
        "&6饥饿值: &a%player_food%",
        "&6等级: &e%player_level%",
        "&7",
        "&ewww.example.com"
    ));

    private static final java.util.List<String> SHIPPED_SCHEDULED_COMMANDS = java.util.Collections.unmodifiableList(java.util.Arrays.asList(
        "300:say Server is online!",
        "600:say Reminder: follow server rules!"
    ));

    private static final java.util.List<String> SHIPPED_DEATHPUNISH_COMMANDS = java.util.Collections.singletonList(
        "say {PLAYER} 死亡了!"
    );

    public EssentialsConfig() {
        super("config/essentials.yml");
    }
}
