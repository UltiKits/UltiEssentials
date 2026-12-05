package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class InvseeCommandsTest {
    @Autowired
    private Messages messages;

    @Autowired
    private InvseeCommand invsee;

    @Autowired
    private EnderseeCommand endersee;

    @Autowired
    private ArmorseeCommand armorsee;

    @ParameterizedTest
    @CsvSource({"invsee, invsee, false", "endersee, endersee, true", "echest, endersee, true"})
    void opensTheTargetsNativeInventory(String label, String command, boolean enderChest, ServerMock server) {
        PlayerMock viewer = viewer(server);
        PlayerMock target = server.addPlayer();
        Inventory expected = enderChest ? target.getEnderChest() : target.getInventory();
        drainMessages(viewer);

        assertThat(viewer.performCommand(label + " " + target.getName())).isTrue();

        assertThat(viewer.getOpenInventory().getTopInventory()).isSameAs(expected);
        new MessageAssertions(messages).assertMessage(viewer, messages.key("essentials." + command + ".viewing"),
                Arg.string("player", target.getName()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"invsee", "endersee", "armorsee"})
    void reportsAnOfflineTargetWithoutOpeningAWindow(String command, ServerMock server) {
        PlayerMock viewer = viewer(server);
        var before = viewer.getOpenInventory();

        assertThat(viewer.performCommand(command + " NobodyOnline")).isTrue();

        assertThat(viewer.getOpenInventory()).isSameAs(before);
        new MessageAssertions(messages).assertMessage(viewer, messages.key("essentials.error.player_not_found_or_offline"));
    }

    @Test
    void cannotUseInvseeOnYourself(ServerMock server) {
        PlayerMock viewer = viewer(server);
        var before = viewer.getOpenInventory();

        assertThat(viewer.performCommand("invsee " + viewer.getName())).isTrue();

        assertThat(viewer.getOpenInventory()).isSameAs(before);
        new MessageAssertions(messages).assertMessage(viewer, messages.key("essentials.invsee.self"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"invsee", "endersee", "armorsee"})
    void helpShowsTheUsage(String command, ServerMock server) {
        PlayerMock viewer = viewer(server);
        switch (command) {
            case "invsee" -> invsee.handleHelp(viewer);
            case "endersee" -> endersee.handleHelp(viewer);
            case "armorsee" -> armorsee.handleHelp(viewer);
            default -> throw new AssertionError(command);
        }

        new MessageAssertions(messages).assertMessage(viewer, messages.key("essentials.help." + command));
    }

    static PlayerMock viewer(ServerMock server) {
        PlayerMock viewer = server.addPlayer();
        viewer.setOp(true);
        drainMessages(viewer);
        return viewer;
    }

    static void drainMessages(PlayerMock player) {
        while (player.nextComponentMessage() != null) {
        }
    }
}
