package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.service.TpaService;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.scheduling.TaskHandle;
import com.ultikits.ultitools.scheduling.TaskState;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.time.TestTime;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A player who quits with a teleport request pending -- as its sender or as its target -- has that
 * request cleared at once, through the module's quit listener (UltiKits/UltiEssentials#30).
 * <p>
 * {@code TpaService#onPlayerQuit} always existed for this and nothing called it, so the request
 * stayed pending until its timeout task fired, up to {@code features.tpa.timeout} seconds later
 * (30 by default), and until then the target refused every new request as busy.
 * <p>
 * Each case drives the real {@link TpaService} through the real {@link PlayerQuitListener}, and each
 * keeps a second, unrelated request between two players who stay online as a control: the cleanup
 * must remove only the quitter's requests.
 * <p>
 * 玩家退出时立即清除其作为发送者或目标的待处理传送请求。
 */
@DisplayName("Quitting clears the quitter's pending /tpa requests (UltiKits/UltiEssentials#30)")
@UltiToolsTest(UltiEssentials.class)
class PlayerQuitListenerTpaCleanupTest {

    private final List<PlayerMock> players = new ArrayList<>();
    @Autowired
    private TpaService tpaService;
    private ServerMock server;
    private TestTime time;
    private Map<UUID, TaskHandle> timeoutTasks;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp(ServerMock server) throws Exception {
        this.server = server;
        time = new TestTime(server);
        timeoutTasks = (Map<UUID, TaskHandle>) EssentialsTestHelper.getField(tpaService, "timeoutTasks");
    }

    @AfterEach
    void tearDown() {
        players.stream().filter(PlayerMock::isOnline).forEach(PlayerMock::disconnect);
        tpaService.shutdown();
    }

    private PlayerMock online(String name) {
        PlayerMock player = server.addPlayer(name);
        players.add(player);
        return player;
    }

    private TaskHandle timeoutFor(Player target) {
        TaskHandle task = timeoutTasks.get(target.getUniqueId());
        assertThat(task).isNotNull();
        assertThat(task.state()).isEqualTo(TaskState.SCHEDULED);
        return task;
    }

    @Test
    @DisplayName("The target quits: the request to them is cleared and its timeout task cancelled; an unrelated request stays")
    void targetQuittingClearsTheRequestToThem() {
        Player sender = online("Sender");
        PlayerMock target = online("Target");
        Player otherSender = online("OtherSender");
        Player otherTarget = online("OtherTarget");
        assertThat(tpaService.sendTpaRequest(sender, target)).isEqualTo(TpaService.TpaResult.SENT);
        assertThat(tpaService.sendTpaRequest(otherSender, otherTarget)).isEqualTo(TpaService.TpaResult.SENT);

        var cancelled = timeoutFor(target);
        var unrelated = timeoutFor(otherTarget);
        assertThat(target.disconnect()).isTrue();
        time.advanceTicks(1);

        assertThat(tpaService.getRequest(target.getUniqueId())).isNull();
        assertThat(cancelled.state()).isEqualTo(TaskState.CANCELLED);
        assertThat(tpaService.getRequest(otherTarget.getUniqueId())).isNotNull();
        assertThat(unrelated.state()).isEqualTo(TaskState.SCHEDULED);
    }

    @Test
    @DisplayName("The sender quits: their request is cleared, so its target can take a new one at once; an unrelated request stays")
    void senderQuittingFreesTheTarget() {
        PlayerMock sender = online("Sender");
        Player target = online("Target");
        Player otherSender = online("OtherSender");
        Player otherTarget = online("OtherTarget");
        Player latecomer = online("Latecomer");
        assertThat(tpaService.sendTpaRequest(sender, target)).isEqualTo(TpaService.TpaResult.SENT);
        assertThat(tpaService.sendTpaRequest(otherSender, otherTarget)).isEqualTo(TpaService.TpaResult.SENT);

        var cancelled = timeoutFor(target);
        var unrelated = timeoutFor(otherTarget);
        assertThat(sender.disconnect()).isTrue();

        assertThat(tpaService.getRequest(target.getUniqueId())).isNull();
        assertThat(cancelled.state()).isEqualTo(TaskState.CANCELLED);
        // The observable consequence the issue describes: before the fix the target stayed
        // "busy" until the timeout, refusing this request with TARGET_BUSY.
        assertThat(tpaService.sendTpaRequest(latecomer, target)).isEqualTo(TpaService.TpaResult.SENT);
        assertThat(tpaService.getRequest(otherTarget.getUniqueId())).isNotNull();
        assertThat(unrelated.state()).isEqualTo(TaskState.SCHEDULED);
    }

    @Test
    @DisplayName("Control: a player with no pending request quitting leaves every request in place")
    void bystanderQuittingLeavesRequestsAlone() {
        Player sender = online("Sender");
        Player target = online("Target");
        PlayerMock bystander = online("Bystander");
        assertThat(tpaService.sendTpaRequest(sender, target)).isEqualTo(TpaService.TpaResult.SENT);

        var unrelated = timeoutFor(target);
        assertThat(bystander.disconnect()).isTrue();

        assertThat(tpaService.getRequest(target.getUniqueId())).isNotNull();
        assertThat(unrelated.state()).isEqualTo(TaskState.SCHEDULED);
    }
}
