package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.commands.BackCommand;
import com.ultikits.plugins.essentials.commands.HideCommand;
import com.ultikits.plugins.essentials.service.TeleportService;
import com.ultikits.plugins.essentials.service.TpaService;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Splitting the ender chest view cleanup into its own {@code MONITOR} handler
 * (UltiKits/UltiEssentials#105) must leave the rest of the quit cleanup in
 * {@link PlayerQuitListener#onPlayerQuit} working: the quitter's {@code /back} location, vanish
 * state, pending warm-up teleport and pending {@code /tpa} request are all cleared, while a player
 * who stays online keeps theirs.
 */
@DisplayName("Quitting still clears /back, /hide, pending teleport and /tpa state (#105 regression)")
@UltiToolsTest(UltiEssentials.class)
class PlayerQuitListenerStateCleanupTest {

    private final List<PlayerMock> players = new ArrayList<>();
    @Autowired
    private TpaService tpaService;
    @Autowired
    private TeleportService teleportService;
    private ServerMock server;
    private Map<UUID, Location> backLocations;
    private Set<UUID> hiddenPlayers;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp(ServerMock server) throws Exception {
        this.server = server;
        backLocations = (Map<UUID, Location>) EssentialsTestHelper.getStaticField(BackCommand.class, "LAST_LOCATIONS");
        hiddenPlayers = (Set<UUID>) EssentialsTestHelper.getStaticField(HideCommand.class, "HIDDEN_PLAYERS");
    }

    @AfterEach
    void tearDown() {
        players.stream().filter(PlayerMock::isOnline).forEach(PlayerMock::disconnect);
        players.clear();
        backLocations.clear();
        hiddenPlayers.clear();
        tpaService.shutdown();
        teleportService.shutdown();
    }

    private PlayerMock online(String name) {
        PlayerMock player = server.addPlayer(name);
        players.add(player);
        return player;
    }

    private void giveState(PlayerMock player, PlayerMock tpaTarget) {
        UUID uuid = player.getUniqueId();
        Location away = player.getLocation().clone().add(100, 0, 100);
        backLocations.put(uuid, player.getLocation().clone());
        hiddenPlayers.add(uuid);
        teleportService.teleport(player, away, 5, false);
        assertThat(tpaService.sendTpaRequest(player, tpaTarget)).isEqualTo(TpaService.TpaResult.SENT);

        assertThat(backLocations).containsKey(uuid);
        assertThat(HideCommand.isHidden(player)).isTrue();
        assertThat(teleportService.isTeleporting(uuid)).isTrue();
        assertThat(tpaService.getRequest(tpaTarget.getUniqueId())).isNotNull();
        assertThat(tpaService.getRequest(tpaTarget.getUniqueId()).getSenderUuid()).isEqualTo(uuid);
    }

    @Test
    @DisplayName("The quitter's state is cleared; a player who stays online keeps theirs")
    void quitClearsOnlyTheQuittersState() {
        PlayerMock quitter = online("Quitter");
        PlayerMock stayer = online("Stayer");
        PlayerMock quitterTpaTarget = online("QuitterTpaTarget");
        PlayerMock stayerTpaTarget = online("StayerTpaTarget");
        giveState(quitter, quitterTpaTarget);
        giveState(stayer, stayerTpaTarget);
        UUID quitterId = quitter.getUniqueId();

        assertThat(quitter.disconnect()).isTrue();

        assertThat(backLocations).doesNotContainKey(quitterId);
        assertThat(hiddenPlayers).doesNotContain(quitterId);
        assertThat(teleportService.isTeleporting(quitterId)).isFalse();
        assertThat(tpaService.getRequest(quitterTpaTarget.getUniqueId())).isNull();

        assertThat(backLocations).containsKey(stayer.getUniqueId());
        assertThat(HideCommand.isHidden(stayer)).isTrue();
        assertThat(teleportService.isTeleporting(stayer.getUniqueId())).isTrue();
        assertThat(tpaService.getRequest(stayerTpaTarget.getUniqueId())).isNotNull();
    }
}
