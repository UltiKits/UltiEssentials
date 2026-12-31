package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.service.*;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.testkit.ui.*;
import com.ultikits.ultitools.ui.*;
import com.ultikits.ultitools.ui.layout.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import com.ultikits.ultitools.text.Text;
import com.ultikits.plugins.essentials.entity.HomeData;
import com.ultikits.plugins.essentials.entity.WarpData;
import java.util.List;
import java.util.Locale;
import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class DestinationTest {
    @Autowired private HomeService homes;
    @Autowired private WarpService warps;
    @Autowired private DestinationPages browser;

    @SuppressWarnings("unchecked")
    static UiService unsupported() {
        UiService service = org.mockito.Mockito.mock(UiService.class);
        UiSession<Ack> refused = org.mockito.Mockito.mock(UiSession.class);
        org.mockito.Mockito.when(refused.result()).thenReturn(java.util.concurrent.CompletableFuture.completedFuture(
                new UiResult.Closed<>(CloseReason.UNSUPPORTED)));
        org.mockito.Mockito.when(service.page(org.mockito.Mockito.any(), org.mockito.Mockito.any())).thenReturn(refused);
        return service;
    }

    static void settle(ServerMock server) {
        var time = new TestTime(server);
        for (int i = 0; i < 20; i++) {
            time.advanceTicks(1);
            try { Thread.sleep(5); } catch (InterruptedException ex) { throw new AssertionError(ex); }
        }
        time.advance(java.time.Duration.ofMillis(400));
    }

    @ParameterizedTest
    @ValueSource(strings = {"en", "zh"})
    void pages(String language, ServerMock server, TestDialogs dialogs) {
        var p = server.addPlayer("WWWWWWWWWWWWWWWW");
        p.setOp(true);
        p.setLocale(Locale.forLanguageTag(language));
        var target = p.getLocation();
        for (int i = 0; i < 9; i++) {
            String name = (language.equals("en") ? "w" : "家").repeat(31) + i;
            homes.setHome(p, name);
            warps.createWarp(name, target, p.getUniqueId(), null);
        }
        for (String cmd : new String[]{"homelist", "warps"}) {
            p.teleport(target.clone().add(30, 0, 0));
            assertThat(p.performCommand(cmd)).isTrue();
            settle(server);
            var layout = dialogs.layout(p).orElseThrow();
            assertThat(layout.targets().stream().filter(t -> t.key() != null && t.key().startsWith("go-"))).hasSize(8);
            assertThat(layout.lines()).allSatisfy(line -> assertThat(line).doesNotContain("§", "item.minecraft.", "block.minecraft."));
            if (cmd.equals("homelist")) assertThat(layout.lines()).anyMatch(line -> line.contains(language.equals("en") ? "unlimited" : "无限"));
            dialogs.clickKey(p, "next");
            settle(server);
            var row = dialogs.layout(p).orElseThrow().targets().stream()
                .filter(t -> t.key() != null && t.key().startsWith("go-")).findFirst().orElseThrow();
            assertThat(row.hint()).contains(target.getWorld().getName());
            dialogs.clickKey(p, row.key());
            settle(server);
            assertThat(p.getLocation()).isEqualTo(target);
        }
    }

    @Autowired private com.ultikits.ultitools.text.Messages messages;

    @ParameterizedTest
    @ValueSource(strings = {"en", "zh"})
    void plainDialogsAndPanelBounds(String language, ServerMock server, TestDialogs dialogs) {
        var p = server.addPlayer("WWWWWWWWWWWWWWWW");
        p.setLocale(Locale.forLanguageTag(language));
        p.setOp(true);
        var target = p.getLocation();
        for (int i = 0; i < 9; i++) {
            String name = (language.equals("en") ? "w" : "家").repeat(31) + i;
            homes.setHome(p, name);
            warps.createWarp(name, target, p.getUniqueId(), "example.vip");
        }
        UiService real = browser.ui;
        browser.ui = (UiService) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{UiService.class}, (proxy, method, args) -> {
                    if (args[1] instanceof UiPage<?, ?> page) args[1] = plain(page, p);
                    return method.invoke(real, args);
                });
        try {
            for (String cmd : new String[]{"homes", "warplist"}) {
                p.teleport(target.clone().add(30, 0, 0));
                assertThat(p.performCommand(cmd)).isTrue();
                settle(server);
                assertThat(dialogs.layout(p)).isEmpty();
                assertThat(dialogs.current(p).orElseThrow().buttons()).hasSizeGreaterThanOrEqualTo(9);
                dialogs.click(p, new DestinationPages.Page(2));
                settle(server);
                assertThat(dialogs.current(p).orElseThrow().buttons()).hasSizeLessThan(9);
                dialogs.click(p, new DestinationPages.Page(1));
                settle(server);
                String name = (language.equals("en") ? "w" : "家").repeat(31) + 0;
                String id = cmd.equals("homes") ? homes.getHome(p.getUniqueId(), name).getId() : warps.getWarp(name).getId();
                dialogs.click(p, new DestinationPages.Go(id, name));
                settle(server);
                assertThat(p.getLocation()).isEqualTo(target);
            }
        } finally {
            browser.ui = real;
        }
    }

    private <S,A> UiPage<S,A> plain(UiPage<S,A> page, org.bukkit.entity.Player player) {
        return UiPage.of(page.initial()).<A>view(state -> {
            Layout<? extends A> layout = (Layout<? extends A>) page.view(state);
            var scope = TestLayout.scope(layout, player.locale(), text -> messages.render(text, player));
            var root = (Node.Stack<?>) ((UiComponent<?>) layout.root()).build(scope);
            assertThat(layout.explicitTheme()).isSameAs(Theme.DARK);
            assertThat(layout.fallback().explicitTheme()).isSameAs(Theme.DARK);
            assertThat(root.width()).isEqualTo(288);
            assertThat(root.height()).isLessThanOrEqualTo(162);
            assertThat(root.layers()).anyMatch(layer -> layer.child() instanceof Node.Icon<?> icon &&
                    (icon.icon().equals(UiIcon.item(org.bukkit.Material.OAK_DOOR))
                            || icon.icon().equals(UiIcon.item(org.bukkit.Material.MAP))));
            int size = new com.google.gson.GsonBuilder()
                    .registerTypeAdapter(Node.class, (com.google.gson.JsonSerializer<Node<?>>)
                            (node, type, context) -> context.serialize(node, node.getClass()))
                    .create().toJson(root).getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
            System.out.println(scope.plain(layout.title()) + " layout JSON bytes " + size);
            assertThat(size).isGreaterThan(2000).isLessThan(120 * 1024);
            return layout.fallback();
        }).onAsync(page::on);
    }

    @ParameterizedTest
    @ValueSource(strings = {"homes", "warps"})
    void emptyThenStale(String cmd, ServerMock server, TestDialogs dialogs) {
        var p = server.addPlayer();
        p.setOp(true);
        p.setLocale(Locale.ENGLISH);
        boolean home = cmd.equals("homes");
        p.performCommand(cmd);
        settle(server);
        assertThat(dialogs.layout(p).orElseThrow().lines()).anyMatch(s -> s.contains(home ? "/sethome" : "No warps"));
        dialogs.close(p);
        var start = p.getLocation();
        if (home) homes.setHome(p, "old");
        else warps.createWarp("old", start, p.getUniqueId(), null);
        p.teleport(start.clone().add(40, 0, 0));
        p.performCommand(cmd);
        settle(server);
        var row = dialogs.layout(p).orElseThrow().targets().stream()
                .filter(t -> t.key() != null && t.key().startsWith("go-")).findFirst().orElseThrow();
        if (home) homes.deleteHome(p.getUniqueId(), "old");
        else warps.deleteWarp("old");
        dialogs.clickKey(p, row.key());
        settle(server);
        assertThat(p.getLocation()).isNotEqualTo(start);
        assertThat(p.nextMessage()).contains("not found");
    }

    @org.junit.jupiter.api.AfterEach
    void clearWarps() {
        warps.getAllWarps().forEach(w -> warps.deleteWarp(w.getName()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"vip", "ultiessentials.warp.use", "ultiessentials.warp.list", "world", "death", "quit", "close"})
    void rechecksAtSelection(String change, ServerMock server, TestDialogs dialogs) {
        var p = server.addPlayer();
        p.setLocale(Locale.ENGLISH);
        var plugin = server.getPluginManager().getPlugin("UltiTools");
        for (String permission : new String[]{"ultiessentials.warp.list", "ultiessentials.warp.use",
                "ultiessentials.warp.nowarmup", "vip"}) p.addAttachment(plugin, permission, true);
        var start = p.getLocation();
        var destination = start.clone().add(10, 0, 0);
        warps.createWarp("staff lounge", destination, p.getUniqueId(), "vip");
        warps.createWarp("hidden", destination, p.getUniqueId(), "other");
        p.performCommand("listwarp");
        settle(server);
        var rows = dialogs.layout(p).orElseThrow().targets().stream()
                .filter(t -> t.key() != null && t.key().startsWith("go-")).toList();
        assertThat(rows).hasSize(1);
        assertThat(rows.getFirst().hint()).contains("staff lounge", "Permission required");
        switch (change) {
            case "world" -> p.teleport(server.addSimpleWorld("other").getSpawnLocation());
            case "death" -> p.setHealth(0);
            case "quit" -> p.disconnect();
            case "close" -> dialogs.close(p);
            default -> p.addAttachment(plugin, change, false);
        }
        if (dialogs.layout(p).isPresent()) dialogs.clickKey(p, rows.getFirst().key());
        settle(server);
        assertThat(p.getLocation()).isNotEqualTo(destination);
        if (change.startsWith("ultiessentials")) assertThat(p.nextMessage()).contains(change);
        if (change.equals("vip")) assertThat(p.nextMessage()).contains("permission");
    }

    @ParameterizedTest
    @ValueSource(strings = {"homes", "warps"})
    void literalNames(String cmd, ServerMock server, TestDialogs dialogs) {
        var p = server.addPlayer();
        p.setOp(true);
        for (String name : new String[]{"r&d", "&a"}) {
            if (cmd.equals("homes")) homes.setHome(p, name);
            else warps.createWarp(name, p.getLocation(), p.getUniqueId(), null);
        }
        p.performCommand(cmd);
        settle(server);
        var panel = dialogs.layout(p).orElseThrow();
        assertThat(panel.lines()).contains("r&d", "&a");
        assertThat(panel.targets()).extracting(t -> t.name()).contains("r&d", "&a");
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void longTranslations(boolean home, ServerMock server) {
        var p = server.addPlayer();
        Text translated = Text.of(messages.key("essentials.destinations.count"));
        var go = new DestinationPages.Go("id", "r&d");
        var card = new Valley.Card(go, "a&b", "0, 64, 0", translated, false);
        for (boolean empty : new boolean[]{true, false}) {
            var layout = Valley.draw(messages, home, empty ? List.of() : List.of(card), translated,
                    empty ? 1 : 2, empty ? 1 : 3);
            var scope = TestLayout.scope(layout, Locale.ENGLISH, text -> text instanceof Text.Translated
                    ? net.kyori.adventure.text.Component.text("&n&o&m§aLong\n" + "W".repeat(400))
                    : messages.render(text, p));
            var panel = TestLayout.record(layout, scope);
            assertThat(panel.lines()).filteredOn(line -> line.startsWith("Long "))
                    .hasSize(empty ? 3 : 4).allMatch(line -> line.endsWith("..."));
            if (!empty) {
                assertThat(panel.lines()).contains("a&b");
                assertThat(panel.clickKey("previous")).isEqualTo(new DestinationPages.Page(1));
                assertThat(panel.clickKey("next")).isEqualTo(new DestinationPages.Page(3));
                assertThat(panel.clickKey("go-id-0")).isEqualTo(go);
            }
        }
    }

    @Autowired private UltiEssentials module;
    @Autowired private TeleportService teleports;

    @ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
            "homes,move", "warps,move", "homes,missing", "warps,missing",
            "homes,recreate", "warps,recreate", "homes,error", "warps,error"})
    void travelChecks(String cmd, String change, ServerMock server, TestDialogs dialogs) throws Exception {
        var p = server.addPlayer();
        p.setLocale(Locale.ENGLISH);
        var plugin = server.getPluginManager().getPlugin("UltiTools");
        boolean home = cmd.equals("homes");
        p.addAttachment(plugin, home ? "ultiessentials.homes" : "ultiessentials.warp.list", true);
        p.addAttachment(plugin, home ? "ultiessentials.home" : "ultiessentials.warp.use", true);
        var id = p.getUniqueId();
        var target = p.getLocation();
        if (home) homes.setHome(p, "old");
        else warps.createWarp("old", target, id, null);
        var start = target.clone().add(40, 0, 0);
        p.teleport(start);
        p.performCommand(cmd);
        settle(server);
        String key = dialogs.layout(p).orElseThrow().targets().stream().map(t -> t.key())
                .filter(k -> k != null && k.startsWith("go-")).findFirst().orElseThrow();
        if (change.equals("missing")) {
            if (home) {
                var row = homes.getHome(id, "old");
                row.setWorld("unloaded");
                module.getDataOperator(HomeData.class).update(row);
            } else {
                var row = warps.getWarp("old");
                row.setWorld("unloaded");
                module.getDataOperator(WarpData.class).update(row);
            }
        } else if (change.equals("recreate")) {
            if (home) {
                homes.deleteHome(id, "old");
                homes.setHome(p, "old");
            } else {
                warps.deleteWarp("old");
                warps.createWarp("old", start, id, null);
            }
        }
        if (change.equals("error")) {
            Object service = home ? homes : warps;
            var field = (home ? HomeService.class : WarpService.class).getDeclaredField(home ? "homeOperator" : "warpOperator");
            field.setAccessible(true);
            Object original = field.get(service);
            try {
                field.set(service, org.mockito.Mockito.mock(com.ultikits.ultitools.interfaces.DataOperator.class,
                        call -> { throw new IllegalStateException("read failed"); }));
                dialogs.clickKey(p, key);
                settle(server);
            } finally {
                field.set(service, original);
            }
        } else {
            dialogs.clickKey(p, key);
            settle(server);
        }
        assertThat(p.getLocation()).isEqualTo(start);
        if (change.equals("move")) {
            assertThat(teleports.isTeleporting(id)).isTrue();
            var moved = start.clone().add(4, 0, 0);
            p.teleport(moved);
            new TestTime(server).advanceTicks(100);
            assertThat(p.getLocation()).isEqualTo(moved);
            var chat = new StringBuilder();
            for (String line; (line = p.nextMessage()) != null;) chat.append(line);
            assertThat(chat.toString()).contains("please do not move", "Teleport cancelled: you moved");
        } else {
            assertThat(p.nextMessage()).contains(switch (change) {
                case "missing" -> "world does not exist";
                case "error" -> "Could not load destinations";
                default -> "not found";
            });
        }
        assertThat(teleports.isTeleporting(id)).isFalse();
    }
}
