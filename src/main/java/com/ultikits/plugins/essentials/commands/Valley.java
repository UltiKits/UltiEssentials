package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.commands.DestinationPages.*;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.text.Text;
import com.ultikits.ultitools.ui.*;
import com.ultikits.ultitools.ui.layout.*;
import org.bukkit.Material;

import java.util.List;

import static com.ultikits.ultitools.ui.layout.FontSize.*;

final class Valley {
    private static final int INK = 0x151929, CARD = 0x252c41, WHITE = 0xfff9ee, MUTED = 0xc0c9df;
    private static final int APRICOT = 0xffb39a, LIME = 0xcceb91;
    private static final Node<Action> CABIN = scene(true), SIGN = scene(false);
    private final Canvas.Builder<Action> canvas;
    private final BuildScope scope;

    record Card(Go action, String world, String xyz, Text hint, boolean restricted) {}

    private Valley(BuildScope scope, int width, int height) {
        this.scope = scope;
        canvas = Canvas.builder(width, height);
    }

    static Layout<Action> draw(Messages messages, boolean home, List<Card> cards, Text count, int page, int total) {
        Text title = home ? Text.of(messages.key("essentials.homes.header"))
                : Text.of(messages.key("essentials.destinations.warps"));
        Text empty = home ? Text.of(messages.key("essentials.homes.hint_sethome"))
                : Text.of(messages.key("essentials.warps.empty"));
        Text prev = Text.of(messages.key("essentials.destinations.previous"));
        Text next = Text.of(messages.key("essentials.destinations.next"));
        Text number = Text.plain(page + " / " + total);
        var plain = Choice.<Action>builder(title).theme(Theme.DARK).columns(2).addBody(count);
        if (cards.isEmpty()) plain.addBody(empty).option(Exit.CLOSE, Text.of(messages.key("essentials.destinations.close")));
        if (total > 1) plain.addBody(number);
        for (Card c : cards) {
            plain.option(ChoiceOption.<Action>builder(c.action, Text.plain(c.action.name())).detail(c.hint).build());
        }
        if (page > 1) plain.option(new Page(page - 1), prev);
        if (page < total) plain.option(new Page(page + 1), next);
        return Layout.<Action>builder(title).theme(Theme.DARK).noTitle()
                .style(LayoutPart.PLATE, (s, state) -> s.fill(INK).border(0x57647d))
                .style(LayoutPart.LEAVE, (s, state) -> s.fill(CARD).textColor(MUTED)
                        .border(0x0d1120).borderWidth(1).radius(0).bold(false))
                .fallback(plain.build()).root((UiComponent<Action>) scope -> {
                    int rows = Math.ceilDiv(cards.size(), 2);
                    var p = new Valley(scope, 288, rows == 0 ? 88 : total > 1 ? 162 : 32 + rows * 27);
                    int accent = home ? APRICOT : LIME;
                    p.tile(0, 0, 288, 26, home ? 0x493144 : 0x293f40);
                    p.canvas.at(6, 5, Node.icon(UiIcon.item(home ? Material.OAK_DOOR : Material.MAP), 16));
                    Text badge = p.caption(count, 120, BODY, false);
                    int end = 281 - scope.width(badge, BODY, false);
                    Text heading = p.caption(title, end - 33, TITLE, true);
                    if (end >= 186 && scope.width(heading, TITLE, true) < 80) p.canvas.at(108, 0, home ? CABIN : SIGN);
                    p.label(27, 8, heading, TITLE, WHITE, true);
                    p.label(end, 10, badge, BODY, accent, false);
                    p.rect(1, 25, 286, 1, accent);
                    p.rect(1, 24, 38, 1, accent);
                    if (cards.isEmpty()) p.center(53, empty, 276);
                    for (int i = 0; i < cards.size(); i++) p.card(i, cards.size() == 1 ? 288 : 142, cards.get(i), accent);
                    if (total > 1) p.center(146, number, 108);
                    if (page > 1) p.button(0, prev, "previous", page - 1);
                    if (page < total) p.button(202, next, "next", page + 1);
                    return p.canvas.build();
                }).build();
    }

    private void card(int index, int width, Card card, int accent) {
        var c = new Valley(scope, width, 24);
        c.tile(0, 0, width, 24, CARD);
        c.rect(5, 6, 2, 12, accent);
        if (card.restricted) {
            c.rect(4, 9, 4, 6, 0xffdb87);
            c.rect(5, 10, 2, 2, INK);
        }
        String name = card.action.name();
        FontSize size = scope.width(Text.plain(name), MEDIUM, true) <= width - 18 ? MEDIUM : SMALL;
        c.label(12, size == SMALL ? 5 : 3, fit(name, width - 18, size, true), size, WHITE, true);
        Text coordinates = Text.plain(card.xyz);
        int split = width - 6 - scope.width(coordinates, SMALL, false);
        c.label(12, 14, fit(card.world, split - 16, SMALL, false), SMALL, MUTED, false);
        c.label(split, 14, coordinates, SMALL, MUTED, false);
        canvas.at(index % 2 * 146, 31 + index / 2 * 27, Node.<Action>target(Text.plain(name), card.action,
                c.canvas.build()).key("go-" + card.action.id() + "-" + index).hint(card.hint));
    }

    private Text caption(Text text, int width, FontSize size, boolean bold) {
        String value = scope.plain(text).replaceAll("(?i)[&§](?:#[0-9a-f]{6}|[0-9a-fk-orx])", "").replaceAll("\\R", " ");
        return fit(value, width, size, bold);
    }

    private Text fit(String value, int width, FontSize size, boolean bold) {
        if (scope.width(Text.plain(value), size, bold) <= width) return Text.plain(value);
        int end = 0;
        while (end < value.length()) {
            int next = value.offsetByCodePoints(end, 1);
            if (scope.width(Text.plain(value.substring(0, next) + "..."), size, bold) > width) break;
            end = next;
        }
        return Text.plain(value.substring(0, end) + "...");
    }

    private void button(int x, Text text, String key, int page) {
        var b = new Valley(scope, 86, 18);
        b.tile(0, 0, 86, 18, 0x0d1120);
        b.tile(0, 0, 86, 16, 0x38435c);
        b.rect(2, 0, 82, 1, 0x57647d);
        Text caption = caption(text, 78, BODY, false);
        b.label((86 - scope.width(caption, BODY, false)) / 2, 5, caption, BODY, WHITE, false);
        canvas.at(x, 141, Node.<Action>target(caption, new Page(page), b.canvas.build()).key(key));
    }

    private void center(int y, Text source, int width) {
        Text text = caption(source, width, BODY, false);
        label((288 - scope.width(text, BODY, false)) / 2, y, text, BODY, MUTED, false);
    }

    private void label(int x, int y, Text text, FontSize size, int color, boolean bold) {
        canvas.at(x, y, Node.<Action>text(text).size(size).color(color).bold(bold));
    }

    private void rect(int x, int y, int w, int h, int color) {
        canvas.at(x, y, Shape.rectangle().width(w).height(h).fill(color).build());
    }

    private void tile(int x, int y, int w, int h, int color) {
        canvas.at(x, y, Shape.rectangle().width(w).height(h).radius(1).fill(color).build());
    }

    private static Node<Action> scene(boolean home) {
        var p = new Valley(null, 76, 25);
        int sky = home ? 0xa95657 : 0x55827a, light = home ? APRICOT : LIME;
        p.rect(6, 12, 64, 13, sky);
        p.rect(14, 8, 48, 4, sky);
        p.tile(home ? 21 : 49, 3, 9, 9, 0xffe4af);
        for (int x : new int[]{15, 58}) {
            for (int i = 0; i < 7; i++) {
                p.rect(x - 2*i, 7 + i*2, 3 + 4*i, 2, i < 2 ? WHITE : home ? 0x653d53 : 0x344c59);
            }
        }
        p.rect(0, 21, 76, 4, INK);
        p.rect(8, 19, 18, 2, INK);
        p.rect(51, 19, 14, 2, INK);
        if (home) {
            p.rect(30, 14, 16, 8, INK);
            p.rect(42, 7, 3, 7, INK);
            for (int j = 0; j < 5; j++) p.rect(28 + 2*j, 14 - j*2, 20 - 4*j, 2, INK);
            p.rect(33, 17, 3, 3, 0xffdb87);
            p.rect(40, 17, 3, 3, 0xffdb87);
            p.rect(44, 4, 3, 1, light);
            p.rect(48, 2, 4, 1, light);
        } else {
            p.rect(35, 3, 3, 19, INK);
            p.rect(29, 5, 16, 5, INK);
            p.rect(45, 6, 2, 3, INK);
            p.rect(32, 7, 10, 1, light);
            p.rect(26, 12, 16, 5, INK);
            p.rect(24, 13, 2, 3, INK);
            p.rect(29, 14, 10, 1, light);
        }
        return p.canvas.build();
    }
}
