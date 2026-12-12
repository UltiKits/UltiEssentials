package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.entity.WarpData;
import com.ultikits.plugins.essentials.service.WarpService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.text.Text;
import io.papermc.paper.plugin.lifecycle.event.registrar.ReloadableRegistrarEvent;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.CommandSourceStackMock;
import org.mockbukkit.mockbukkit.command.brigadier.PaperCommandsMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.lifecycle.event.LifecycleEventRunnerMock;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = @ConfigOverride(module = UltiEssentials.class,
        entity = EssentialsConfig.class, key = "features.warp.teleport-warmup", value = "0"))
class WarpCommandsTest {
    @Autowired private UltiEssentials module;
    @Autowired private EssentialsConfig config;
    @Autowired private WarpService warps;
    @Autowired private Messages messages;
    @Autowired private WarpCommand warp;
    @Autowired private WarpsCommand list;
    @Autowired private SetWarpCommand create;
    @Autowired private DelWarpCommand delete;

    private PlayerMock player;
    private Plugin framework;
    private Location destination;
    private Location origin;

    @BeforeEach
    void setUp(ServerMock server) {
        player = server.addPlayer();
        player.setLocale(Locale.ENGLISH);
        framework = server.getPluginManager().getPlugin("UltiTools");
        for (String permission : List.of("use", "list", "set", "delete")) {
            player.addAttachment(framework, "ultiessentials.warp." + permission, true);
        }
        destination = new Location(player.getWorld(), 24.5, 71, 314.5);
        origin = player.getLocation();
        while (player.nextComponentMessage() != null) {
        }
    }

    @AfterEach
    void cleanUp() {
        config.setWarpEnabled(true);
        config.setWarpTeleportWarmup(0);
        warps.getAllWarps().forEach(record -> warps.deleteWarp(record.getName()));
        player.disconnect();
    }

    @ParameterizedTest
    @ValueSource(strings = {"warp", "delwarp"})
    void quotesMultiwordWarpSuggestions(String label) {
        var registrar = new PaperCommandsMock();
        registrar.newDispatcher();
        LifecycleEventRunnerMock.INSTANCE.callReloadableRegistrarEvent(LifecycleEvents.COMMANDS,
                registrar, Plugin.class, ReloadableRegistrarEvent.Cause.RELOAD);
        var dispatcher = registrar.getDispatcherInternal();
        var source = new CommandSourceStackMock(origin, player, player);
        run("setwarp \"market square\"");
        seed("market");

        String input = label + " ";
        var suggestions = dispatcher.getCompletionSuggestions(dispatcher.parse(input, source)).join().getList();
        assertThat(suggestions).extracting(s -> s.apply(input))
                .contains(label + " market", label + " \"market square\"")
                .doesNotContain(label + " market square");
    }

    @Test
    void createsUsesAndDeletesAPublicWarp() {
        assertThat(player.teleport(destination)).isTrue();
        run("setwarp Depot");
        expect("essentials.warp.created", Arg.string("warp", "Depot"));
        assertThat(warps.getWarp("depot").getPermission()).isNull();
        assertThat(warps.getWarp("depot").toLocation()).isEqualTo(destination);

        assertThat(player.teleport(origin)).isTrue();
        run("warp depot");
        expect("essentials.warp.teleported", Arg.string("warp", "depot"));
        assertThat(player.getLocation()).isEqualTo(destination);

        run("delwarp Depot");
        expect("essentials.warp.deleted", Arg.string("warp", "Depot"));
        assertThat(warps.getWarp("depot")).isNull();
        run("delwarp Depot");
        expect("essentials.warp.not_found", Arg.string("warp", "Depot"));
    }

    @Test
    void restrictedWarpIsListedAndReachableOnlyWithItsOwnPermission() {
        assertThat(player.teleport(destination)).isTrue();
        run("addwarp vault example.warp.vault");
        expect("essentials.warp.created_with_permission", Arg.string("warp", "vault"),
                Arg.string("permission", "example.warp.vault"));
        assertThat(warps.getWarp("vault").getPermission()).isEqualTo("example.warp.vault");
        assertThat(player.teleport(origin)).isTrue();

        run("warp vault");
        expect("essentials.warp.no_permission");
        assertThat(player.getLocation()).isEqualTo(origin);
        run("warps");
        expect("essentials.warps.empty");

        player.addAttachment(framework, "example.warp.vault", true);
        run("warps");
        expect("essentials.warps.header");
        entry("vault", Text.of(messages.key("essentials.warps.entry_access"),
                Arg.text("label", Text.of(messages.key("essentials.warps.permission_required")))));
        expect("essentials.warps.total", Arg.number("count", 1));
        run("warp vault");
        expect("essentials.warp.teleported", Arg.string("warp", "vault"));
        assertThat(player.getLocation()).isEqualTo(destination);
    }

    @Test
    void publicWarpListDoesNotAddAPermissionBadge() {
        seed("square");

        run("warplist");

        expect("essentials.warps.header");
        entry("square", Text.plain(""));
        expect("essentials.warps.total", Arg.number("count", 1));
    }

    @Test
    void missingWarpOrMissingWorldDoesNotMoveThePlayer() {
        run("warp missing");
        expect("essentials.warp.not_found", Arg.string("warp", "missing"));

        module.getDataOperator(WarpData.class).insert(WarpData.builder().uuid(UUID.randomUUID()).name("oldworld")
                .world("not_a_loaded_world").x(10).y(70).z(20).build());
        run("warp oldworld");
        expect("essentials.warp.world_not_found");
        assertThat(player.getLocation()).isEqualTo(origin);
    }

    @Test
    void duplicateInvalidAndDisabledWarpsDoNotOverwriteARecord() {
        seed("existing");
        run("setwarp Existing");
        expect("essentials.warp.exists", Arg.string("warp", "Existing"));
        run("setwarp " + "x".repeat(33));
        expect("essentials.warp.invalid_name");

        config.setWarpEnabled(false);
        run("setwarp disabled");
        expect("essentials.warp.disabled");
        run("warp existing");
        expect("essentials.warp.disabled");
        assertThat(player.getLocation()).isEqualTo(origin);
        assertThat(warps.getAllWarps()).extracting(WarpData::getName).containsExactly("existing");
        assertThat(warps.getWarp("existing").toLocation()).isEqualTo(destination);
    }

    @Test
    void warmupDoesNotMoveUntilTheDeadlineAndRefusesASecondRequest(ServerMock server) {
        config.setWarpTeleportWarmup(1);
        seed("gate");
        run("warp gate");
        expect("essentials.warp.warmup");
        run("warp gate");
        expect("essentials.warp.in_progress");

        var time = new TestTime(server);
        time.advanceTicks(20);
        expect("essentials.teleport.warmup", Arg.number("seconds", 1));
        assertThat(player.getLocation()).isEqualTo(origin);
        time.advanceTicks(1);

        assertThat(player.getLocation()).isEqualTo(destination);
        expect("essentials.teleport.success_warmup");
    }

    @Test
    void everyWarpHelpExplainsItsCommand() {
        warp.handleHelp(player);
        expectHelp("warp");
        list.handleHelp(player);
        expectHelp("warps");
        create.handleHelp(player);
        expectHelp("setwarp");
        expect("essentials.help.setwarp.permission");
        delete.handleHelp(player);
        expectHelp("delwarp");
        assertThat(player.nextComponentMessage()).isNull();
    }

    private void seed(String name) {
        assertThat(warps.createWarp(name, destination, player.getUniqueId(), null))
                .isEqualTo(WarpService.WarpResult.CREATED);
    }

    private void entry(String name, Text access) {
        expect("essentials.warps.entry", Arg.string("warp", name),
                Arg.string("world", destination.getWorld().getName()), Arg.number("x", destination.getX()),
                Arg.number("y", destination.getY()), Arg.number("z", destination.getZ()), Arg.text("access", access));
    }

    private void run(String command) {
        assertThat(player.performCommand(command)).isTrue();
    }

    private void expectHelp(String command) {
        expect("essentials.help." + command + ".usage");
        expect("essentials.help." + command);
    }

    private void expect(String key, Arg... args) {
        new MessageAssertions(messages).assertMessage(player, messages.key(key), args);
    }
}
