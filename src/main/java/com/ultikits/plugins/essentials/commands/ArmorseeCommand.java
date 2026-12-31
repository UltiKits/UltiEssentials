package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Text;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.ui.CloseReason;
import com.ultikits.ultitools.ui.UiResult;
import com.ultikits.ultitools.ui.BindingMode;
import com.ultikits.ultitools.ui.ContainerSpec;
import com.ultikits.ultitools.ui.Grid;
import com.ultikits.ultitools.ui.UiService;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;

/**
 * Command to view another player's armor and offhand.
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"armorsee"}, permission = "ultiessentials.armorsee", description = "essentials.command.armorsee.description")
public class ArmorseeCommand extends BaseEssentialsCommand {

    private final EssentialsConfig config;

    @Autowired
    UiService ui;

    @Autowired
    private Scheduler scheduler;

    public ArmorseeCommand(EssentialsConfig config) {
        this.config = config;
    }

    @CmdMapping(format = "<player>")
    public void armorseeByName(@CmdSender Player sender, @CmdParam(value = "player", suggest = "suggestVisiblePlayers") String name) {
        armorsee(sender, Bukkit.getPlayerExact(name));
    }

    public void armorsee(Player sender, Player target) {
        if (!config.isInvseeEnabled()) {
            messages.send(sender, messages.key("essentials.error.feature_disabled"));
            return;
        }

        if (target == null) {
            messages.send(sender, messages.key("essentials.error.player_not_found_or_offline"));
            return;
        }

        Arg player = Arg.string("player", target.getName());
        Text title = Text.of(messages.key("essentials.armorsee.title"), player);
        var panel = EquipmentPanel.draw(messages, sender, title, target.getInventory());
        ui.show(sender, panel).result().thenAcceptAsync(result -> {
            if (result instanceof UiResult.Closed<?> closed && closed.reason() == CloseReason.UNSUPPORTED
                    && sender.isOnline() && !sender.isDead() && sender.hasPermission("ultiessentials.armorsee")
                    && target.isOnline() && config.isInvseeEnabled()) {
                showLegacy(sender, target, title);
            }
        }, scheduler.entity(sender)).exceptionally(error -> null);
        messages.send(sender, messages.key("essentials.armorsee.viewing"), player);
    }

    private void showLegacy(Player sender, Player target, Text title) {
        ItemStack[] armor = target.getInventory().getArmorContents();
        ItemStack[] display = new ItemStack[9];
        Arrays.fill(display, ItemStack.empty());
        for (int slot = 0; slot < armor.length; slot++) {
            ItemStack piece = armor[armor.length - 1 - slot];
            if (piece != null) {
                display[slot] = piece;
            }
        }
        display[5] = target.getInventory().getItemInOffHand();

        var equipment = ui.container(ContainerSpec.template(display.length).baseline(Arrays.asList(display)).build());
        ui.show(sender, Grid.builder(title, 1)
                .bindRange(0, 0, display.length, equipment, 0, BindingMode.VIEW)
                .build());
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.armorsee"));
    }
}
