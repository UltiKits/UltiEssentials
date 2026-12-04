package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Command to adjust player movement speed.
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"speed"}, permission = "ultiessentials.speed", description = "essentials.command.speed.description")
public class SpeedCommand extends BaseEssentialsCommand {

    private static final float DEFAULT_WALK_SPEED = 0.2f;
    private static final float DEFAULT_FLY_SPEED = 0.1f;

    private final EssentialsConfig config;

    public SpeedCommand(EssentialsConfig config) {
        this.config = config;
    }

    @CmdMapping(format = "<speed>")
    public void setSpeed(@CmdSender Player player, @CmdParam("speed") int speed) {
        if (!config.isSpeedEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }

        int maxSpeed = config.getSpeedMaxSpeed();
        if (speed < 0 || speed > maxSpeed) {
            messages.send(player, messages.key("essentials.speed.out_of_range"), Arg.number("maximum", maxSpeed));
            return;
        }

        float speedValue;
        if (speed == 0) {
            // Reset to default speed
            player.setWalkSpeed(DEFAULT_WALK_SPEED);
            player.setFlySpeed(DEFAULT_FLY_SPEED);
            messages.send(player, messages.key("essentials.speed.reset"));
        } else {
            // Set speed (1-10 mapped to 0.2-1.0)
            speedValue = Math.min(1.0f, DEFAULT_WALK_SPEED * speed);
            player.setWalkSpeed(speedValue);
            player.setFlySpeed(Math.min(1.0f, DEFAULT_FLY_SPEED * speed));
            messages.send(player, messages.key("essentials.speed.set"), Arg.number("speed", speed));
        }
    }

    @CmdMapping(format = "reset")
    public void resetSpeed(@CmdSender Player player) {
        if (!config.isSpeedEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }

        player.setWalkSpeed(DEFAULT_WALK_SPEED);
        player.setFlySpeed(DEFAULT_FLY_SPEED);
        messages.send(player, messages.key("essentials.speed.reset"));
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.speed"));
    }
}
