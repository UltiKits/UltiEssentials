package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import java.util.List;

/**
 * Command to change player game mode.
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"gm"}, permission = "ultiessentials.gamemode.self", description = "essentials.command.gamemode.description")
public class GameModeCommand extends BaseEssentialsCommand {

    private final EssentialsConfig config;

    private List<String> suggestModes(CommandSender sender) {
        return List.of("survival", "creative", "adventure", "spectator", "s", "c", "a", "sp", "0", "1", "2", "3");
    }

    public GameModeCommand(EssentialsConfig config) {
        this.config = config;
    }

    @CmdMapping(format = "<mode>")
    public void setGameMode(@CmdSender Player player, @CmdParam(value = "mode", suggest = "suggestModes") String mode) {
        if (!config.isGamemodeEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }

        GameMode gameMode = parseGameMode(mode);
        if (gameMode == null) {
            messages.send(player, messages.key("essentials.gamemode.invalid_with_options"));
            return;
        }

        player.setGameMode(gameMode);
        messages.send(player, messages.key("essentials.gamemode.changed"), Arg.string("mode", gameMode.name()));
    }

    @CmdMapping(format = "<mode> <player>", permission = "ultiessentials.gamemode.other")
    public void setGameModeOtherByName(
            @CmdSender Player sender,
            @CmdParam(value = "mode", suggest = "suggestModes") String mode,
            @CmdParam(value = "player", suggest = "suggestVisiblePlayers") String name) {
        setGameModeOther(sender, mode, Bukkit.getPlayerExact(name));
    }

    public void setGameModeOther(
            Player sender,
            String mode,
            Player target) {

        if (!config.isGamemodeEnabled()) {
            messages.send(sender, messages.key("essentials.error.feature_disabled"));
            return;
        }

        if (target == null) {
            messages.send(sender, messages.key("essentials.error.player_not_found_or_offline"));
            return;
        }

        GameMode gameMode = parseGameMode(mode);
        if (gameMode == null) {
            messages.send(sender, messages.key("essentials.gamemode.invalid"));
            return;
        }

        target.setGameMode(gameMode);
        messages.send(sender, messages.key("essentials.gamemode.changed_other"), Arg.string("player", target.getName()), Arg.string("mode", gameMode.name()));
        messages.send(target, messages.key("essentials.gamemode.changed_target"), Arg.string("mode", gameMode.name()));
    }

    /**
     * Parses a game mode string into a GameMode enum.
     *
     * @param mode the mode string
     * @return the GameMode or null if invalid
     */
    private GameMode parseGameMode(String mode) {
        switch (mode.toLowerCase()) {
            case "0":
            case "s":
            case "survival":
                return GameMode.SURVIVAL;
            case "1":
            case "c":
            case "creative":
                return GameMode.CREATIVE;
            case "2":
            case "a":
            case "adventure":
                return GameMode.ADVENTURE;
            case "3":
            case "sp":
            case "spectator":
                return GameMode.SPECTATOR;
            default:
                return null;
        }
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.gamemode"));
    }
}
