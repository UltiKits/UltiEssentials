package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.text.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.OfflinePlayerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;

@UltiToolsTest(UltiEssentials.class)
class WhitelistCommandTest {
    @Autowired private EssentialsConfig config;
    @Autowired private WhitelistCommand command;
    @Autowired private Messages messages;
    private ServerMock server;
    private PlayerMock actor;

    @BeforeEach
    void join(ServerMock server) {
        this.server = server;
        actor = server.addPlayer();
        actor.setLocale(Locale.ENGLISH);
        actor.addAttachment(server.getPluginManager().getPlugin("UltiTools"), "ultiessentials.whitelist.manage", true);
        while (actor.nextComponentMessage() != null) {
        }
    }

    @AfterEach
    void resetWhitelist() {
        config.setWhitelistEnabled(true);
        server.setWhitelist(false);
        server.getWhitelistedPlayers().clear();
        actor.disconnect();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Guest", "A234567890123456"})
    void addsAndRemovesAnOfflineNameThroughTheCommandTree(String name) {
        OfflinePlayer guest = removableEntry(name);
        try (var bukkit = mockStatic(Bukkit.class, CALLS_REAL_METHODS)) {
            bukkit.when(() -> Bukkit.getOfflinePlayer(name)).thenReturn(guest);
            run("add " + name);
        }
        expect("essentials.whitelist.added", Arg.string("player", name));
        assertThat(names()).containsExactly(name);

        run("remove " + name.toLowerCase(Locale.ROOT));
        expect("essentials.whitelist.removed", Arg.string("player", name));
        assertThat(names()).isEmpty();
    }

    @Test
    void rejectsTheSeventeenthCharacterWithoutAskingPaperToResolveTheName() {
        String name = "A2345678901234567";
        try (var bukkit = mockStatic(Bukkit.class, CALLS_REAL_METHODS)) {
            run("add " + name);
            bukkit.verify(() -> Bukkit.getOfflinePlayer(anyString()), never());
        }
        expect("essentials.whitelist.name_too_long");
        assertThat(names()).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void rejectsAnEmptyNameBeforeOfflineResolution(String name) {
        try (var bukkit = mockStatic(Bukkit.class, CALLS_REAL_METHODS)) {
            command.add(actor, name);
            bukkit.verify(() -> Bukkit.getOfflinePlayer(anyString()), never());
        }
        expect("essentials.whitelist.name_empty");
        assertThat(names()).isEmpty();
    }

    @Test
    void incidentalWhitespaceIsTrimmedBeforeOfflineResolution() {
        command.add(actor, "    A234567890123456    ");

        expect("essentials.whitelist.added", Arg.string("player", "A234567890123456"));
        assertThat(names()).containsExactly("A234567890123456");
    }

    @Test
    void aMissingPlatformLookupDoesNotAddAPlayer() {
        try (var bukkit = mockStatic(Bukkit.class, CALLS_REAL_METHODS)) {
            bukkit.when(() -> Bukkit.getOfflinePlayer("Unresolved")).thenReturn(null);
            run("add Unresolved");
        }
        expect("essentials.whitelist.player_not_found");
        assertThat(names()).isEmpty();
    }

    @Test
    void removingAnUnknownNameDoesNotTriggerOfflineResolution() {
        try (var bukkit = mockStatic(Bukkit.class, CALLS_REAL_METHODS)) {
            run("remove A2345678901234567");
            bukkit.verify(() -> Bukkit.getOfflinePlayer(anyString()), never());
        }
        expect("essentials.whitelist.player_not_found");
        assertThat(names()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"A2345678901234567", ""})
    void removalStillSupportsExistingMalformedEntries(String malformed) {
        OfflinePlayer entry = removableEntry(malformed);
        entry.setWhitelisted(true);
        assertThat(names()).containsExactly(malformed);

        command.remove(actor, malformed);

        expect("essentials.whitelist.removed", Arg.string("player", malformed));
        assertThat(names()).isEmpty();
    }

    @Test
    void listAndStatusReadTheRealWhitelistAndEnabledState() {
        run("list");
        expect("essentials.whitelist.empty");
        new OfflinePlayerMock("Guest").setWhitelisted(true);
        run("list");
        expect("essentials.whitelist.list", Arg.number("count", 1), Arg.string("players", "Guest"));

        run("on");
        expect("essentials.whitelist.enabled");
        assertThat(server.hasWhitelist()).isTrue();
        run("status");
        expectStatus("on");
        run("off");
        expect("essentials.whitelist.disabled");
        assertThat(server.hasWhitelist()).isFalse();
        run("status");
        expectStatus("off");
    }

    @ParameterizedTest
    @ValueSource(strings = {"add Another", "remove Guest", "list", "on", "off", "status"})
    void theFeatureSwitchBlocksEveryOperation(String input) {
        server.setWhitelist(input.equals("off"));
        new OfflinePlayerMock("Guest").setWhitelisted(true);
        config.setWhitelistEnabled(false);

        run(input);

        expect("essentials.error.feature_disabled");
        assertThat(names()).containsExactly("Guest");
        assertThat(server.hasWhitelist()).isEqualTo(input.equals("off"));
    }

    @Test
    void helpDocumentsEveryOperation() {
        command.handleHelp(actor);

        for (String suffix : List.of("header", "add", "remove", "list", "toggle", "status")) {
            expect("essentials.help.whitelist." + suffix);
        }
        assertThat(actor.nextComponentMessage()).isNull();
    }

    private void run(String input) {
        assertThat(actor.performCommand("wl " + input)).isTrue();
    }

    private OfflinePlayer removableEntry(String name) {
        return new OfflinePlayerMock(name) {
            @Override
            public void setWhitelisted(boolean whitelisted) {
                if (whitelisted) {
                    super.setWhitelisted(true);
                } else {
                    server.getWhitelistedPlayers().remove(this);
                }
            }
        };
    }

    private List<String> names() {
        return server.getWhitelistedPlayers().stream().map(OfflinePlayer::getName).toList();
    }

    private void expectStatus(String state) {
        expect("essentials.whitelist.status", Arg.text("status", Text.of(messages.key("essentials.whitelist.state_" + state))),
                Arg.number("count", 1));
    }

    private void expect(String key, Arg... args) {
        new MessageAssertions(messages).assertMessage(actor, messages.key(key), args);
    }
}
