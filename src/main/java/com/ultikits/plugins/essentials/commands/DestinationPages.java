package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.entity.HomeData;
import com.ultikits.plugins.essentials.entity.WarpData;
import com.ultikits.plugins.essentials.entity.base.LocationDataEntity;
import com.ultikits.plugins.essentials.service.HomeService;
import com.ultikits.plugins.essentials.service.WarpService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.Service;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.text.*;
import com.ultikits.ultitools.ui.*;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;

@Service
public class DestinationPages {
    @Autowired private HomeService homes;
    @Autowired private WarpService warps;
    @Autowired private EssentialsConfig config;
    @Autowired private Messages messages;
    @Autowired private Scheduler scheduler;
    @Autowired UiService ui;
    private final Map<UUID, Browser<?>> opening = new HashMap<>();

    void homes(Player player, Consumer<List<HomeData>> chat) {
        UUID owner = player.getUniqueId();
        new Browser<HomeData>(player, true, () -> homes.getHomes(owner), row -> true, HomeData::getName,
                name -> homes.getHome(owner, name.trim()), (name, row) ->
                HomeCommand.report(messages, player, homes.teleportResolvedHome(player, () -> row))).open(chat);
    }

    void warps(Player player, Consumer<List<WarpData>> chat) {
        new Browser<WarpData>(player, false, warps::getAllWarps, row -> warps.canAccess(player, row),
                WarpData::getName, name -> warps.getWarp(name.trim()), (name, row) ->
                WarpCommand.report(messages, player, name, warps.teleportResolvedWarp(player, () -> row))).open(chat);
    }

    sealed interface Action {}
    record Go(String id, String name) implements Action {}
    record Page(int number) implements Action {}
    enum Exit implements Action { CLOSE }

    private final class Browser<T extends LocationDataEntity> {
        final Player player;
        final UUID owner;
        final World origin;
        final boolean home;
        final Supplier<List<T>> query;
        final Predicate<T> visible;
        final Function<T, String> name;
        final Function<String, T> lookup;
        final BiConsumer<String, T> travel;
        UiSession<Ack> session;

        Browser(Player player, boolean home, Supplier<List<T>> query, Predicate<T> visible,
                Function<T, String> name, Function<String, T> lookup, BiConsumer<String, T> travel) {
            this.player = player;
            owner = player.getUniqueId();
            origin = player.getWorld();
            this.home = home;
            this.query = query;
            this.visible = visible;
            this.name = name;
            this.lookup = lookup;
            this.travel = travel;
        }

        boolean allowed(String permission) {
            if (player.hasPermission(permission)) return true;
            messages.send(player, MessageKey.of(MessageKey.FRAMEWORK_NAMESPACE, "command.error.no_permission"),
                    Arg.string("permission", permission));
            return false;
        }

        boolean active() {
            if (!player.isOnline() || Bukkit.getPlayer(owner) != player || player.isDead()
                    || player.getWorld() != origin || !allowed(home ? "ultiessentials.homes" : "ultiessentials.warp.list")) {
                return false;
            }
            if (!home || config.isHomeEnabled()) return true;
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return false;
        }

        void open(Consumer<List<T>> chat) {
            opening.put(owner, this);
            CompletableFuture.supplyAsync(query, scheduler.async()).whenCompleteAsync((rows, error) -> {
                if (!opening.remove(owner, this) || !active()) return;
                if (error != null) {
                    failed();
                    return;
                }
                var filtered = rows.stream().filter(visible).toList();
                session = UiPage.of(new State<>(filtered, 1)).<Action>view(this::view)
                        .onAsync(this::act).show(ui, player);
                session.result().thenAcceptAsync(result -> {
                    if (result instanceof UiResult.Closed<?> closed && closed.reason() == CloseReason.UNSUPPORTED
                            && active()) chat.accept(filtered.stream().filter(visible).toList());
                }, scheduler.global());
            }, scheduler.global());
        }

        void failed() {
            messages.send(player, messages.key("essentials.destinations.failed"));
        }

        record State<R>(List<R> rows, int page) {}

        Layout<Action> view(State<T> state) {
            int count = state.rows.size();
            int max = home ? homes.getMaxHomes(player) : 0;
            Text info = home ? Text.of(messages.key("essentials.destinations.limit"), Arg.number("count", count),
                    max == Integer.MAX_VALUE ? Arg.text("max", Text.of(messages.key("essentials.home.unlimited")))
                            : Arg.number("max", max))
                    : Text.of(messages.key("essentials.destinations.count"), Arg.number("count", count));
            var cards = state.rows.stream().skip((state.page - 1L) * 8).limit(8).map(row -> {
                boolean restricted = row instanceof WarpData w && w.getPermission() != null && !w.getPermission().isEmpty();
                String xyz = home ? "%d, %d, %d".formatted((int) row.getX(), (int) row.getY(), (int) row.getZ())
                        : String.format(Locale.ROOT, "%.1f, %.1f, %.1f", row.getX(), row.getY(), row.getZ());
                Text hint = Text.of(messages.key("essentials.destinations.hint"), Arg.string("name", name.apply(row)),
                        Arg.string("location", row.getWorld() + " (" + xyz + ")"),
                        Arg.text("access", restricted ? Text.of(messages.key("essentials.warps.entry_access"),
                                Arg.text("label", Text.of(messages.key("essentials.warps.permission_required"))))
                                : Text.plain("")));
                return new Valley.Card(new Go(row.getId(), name.apply(row)), row.getWorld(), xyz, hint, restricted);
            }).toList();
            return Valley.draw(messages, home, cards, info, state.page, Math.ceilDiv(count, 8));
        }

        CompletionStage<Optional<State<T>>> act(State<T> state, Action action) {
            if (!session.isOpen() || !active()) return CompletableFuture.completedFuture(UiPage.end());
            if (action == Exit.CLOSE) return CompletableFuture.completedFuture(UiPage.end());
            if (action instanceof Page(int page)) {
                return CompletableFuture.supplyAsync(query, scheduler.async()).handleAsync((rows, error) -> {
                    if (!session.isOpen() || !active()) return UiPage.end();
                    if (error != null) {
                        failed();
                        return UiPage.end();
                    }
                    var filtered = rows.stream().filter(visible).toList();
                    return UiPage.next(new State<>(filtered, Math.min(page, Math.max(1, Math.ceilDiv(filtered.size(), 8)))));
                }, scheduler.global());
            }
            Go go = (Go) action;
            String permission = home ? "ultiessentials.home" : "ultiessentials.warp.use";
            if (!allowed(permission)) return CompletableFuture.completedFuture(UiPage.end());
            return CompletableFuture.supplyAsync(() -> lookup.apply(go.name), scheduler.async()).handleAsync((row, error) -> {
                if (!session.isOpen() || !active() || !allowed(permission)) return UiPage.end();
                if (error != null) failed();
                else travel.accept(go.name, row != null && Objects.equals(go.id, row.getId()) ? row : null);
                return UiPage.end();
            }, scheduler.global());
        }
    }
}
