package com.ultikits.plugins.essentials.commands;

import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.text.Text;
import com.ultikits.ultitools.ui.*;
import com.ultikits.ultitools.ui.layout.*;
import io.papermc.paper.inventory.tooltip.TooltipContext;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static com.ultikits.ultitools.ui.layout.FontSize.*;

final class EquipmentPanel {
    private static final int CARD = 0x252c41, WHITE = 0xfff9ee, MUTED = 0xc0c9df, LIME = 0xcceb91;
    private record Row(Text slot, Material icon, Text value, Text hint) {}

    static Layout<Integer> draw(Messages messages, Player viewer, Text title, PlayerInventory inventory) {
        var rows = List.of(row(messages, viewer, Text.of(messages.key("essentials.armorsee.helmet")), inventory.getHelmet()),
                row(messages, viewer, Text.of(messages.key("essentials.armorsee.chestplate")), inventory.getChestplate()),
                row(messages, viewer, Text.of(messages.key("essentials.armorsee.leggings")), inventory.getLeggings()),
                row(messages, viewer, Text.of(messages.key("essentials.armorsee.boots")), inventory.getBoots()),
                row(messages, viewer, Text.of(messages.key("essentials.armorsee.offhand")), inventory.getItemInOffHand()));
        var plain = Choice.<Integer>builder(title).theme(Theme.DARK).columns(1)
                .cancel(Text.of(messages.key("essentials.destinations.close")));
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            var slot = messages.render(r.slot, viewer);
            var value = messages.render(r.value, viewer);
            if (r.icon != null) value = Component.text(buttonValue(slot, value));
            var label = slot.append(Component.space()).append(value);
            plain.option(ChoiceOption.<Integer>builder(i, Text.literal(label)).tooltip(r.hint).build());
        }
        return Layout.<Integer>builder(title).theme(Theme.DARK).noTitle()
                .style(LayoutPart.PLATE, (s, state) -> s.fill(0x151929).border(0x57647d))
                .style(LayoutPart.LEAVE, (s, state) -> s.fill(CARD).textColor(MUTED)
                        .border(0x0d1120).borderWidth(1).radius(0).bold(false))
                .fallback(plain.build()).root((UiComponent<Integer>) scope -> {
                    var panel = Canvas.<Integer>builder(288, 162);
                    panel.at(0, 0, Shape.rectangle().width(288).height(26).radius(1).fill(0x293f40).build());
                    panel.at(1, 25, Shape.rectangle().width(286).height(1).fill(LIME).build());
                    panel.at(6, 5, Node.icon(UiIcon.item(Material.ARMOR_STAND), 16));
                    panel.at(27, 8, Node.hover(title, title, Node.<Integer>text(fit(scope, title, TITLE, 254))
                            .size(TITLE).color(WHITE).bold(true)));
                    for (int i = 0; i < rows.size(); i++) {
                        Row r = rows.get(i);
                        var card = Canvas.<Integer>builder(288, 24);
                        card.at(0, 0, Shape.rectangle().width(288).height(24).radius(1).fill(CARD).build());
                        card.at(5, 6, Shape.rectangle().width(2).height(12).fill(LIME).build());
                        if (r.icon != null) card.at(11, 4, Node.icon(UiIcon.item(r.icon), 16));
                        card.at(32, 8, Node.<Integer>text(fit(scope, r.slot, BODY, 78)).size(BODY).color(LIME).bold(true));
                        card.at(115, 8, Node.<Integer>text(fit(scope, r.value, BODY, 167)).size(BODY).color(WHITE));
                        panel.at(0, 30 + i * 27, Node.hover(r.slot, packedHint(r.hint), card.build()));
                    }
                    return panel.build();
                }).build();
    }

    private static Text packedHint(Text hint) {
        return hint instanceof Text.Literal literal ? Text.literal(drawable(literal.component())) : hint;
    }

    // The packed renderer checks these decorations on children, but leaves translation arguments to the client.
    private static Component drawable(Component component) {
        for (var decoration : List.of(TextDecoration.ITALIC, TextDecoration.UNDERLINED, TextDecoration.STRIKETHROUGH)) {
            if (component.hasDecoration(decoration)) component = component.decoration(decoration, false);
        }
        return component.children(component.children().stream().map(EquipmentPanel::drawable).toList());
    }

    // Plain single-column buttons are 150px wide. AbstractButton reserves 2px at either edge.
    private static String buttonValue(Component slot, Component value) {
        var plain = PlainTextComponentSerializer.plainText();
        String text = plain.serialize(value).replaceAll("\\R", " ");
        int budget = 146 - buttonWidth(plain.serialize(slot) + " ");
        if (buttonWidth(text) <= budget) return text;
        int end = text.indexOf(' ') + 1; // Always keep the count.
        budget -= buttonWidth(text.substring(0, end) + "...");
        while (end < text.length()) {
            int cp = text.codePointAt(end);
            budget -= advance(cp);
            if (budget < 0) break;
            end += Character.charCount(cp);
        }
        return text.substring(0, end) + "...";
    }

    private static int buttonWidth(String text) {
        return text.codePoints().map(EquipmentPanel::advance).sum();
    }

    // Vanilla glyph advances including spacing. Reserve a full cell for unknown Unicode glyphs.
    private static int advance(int cp) {
        return switch (cp) {
            case '!', '.', ',', ':', ';', 'i', '|', '\'' -> 2;
            case 'l', '`' -> 3;
            case ' ', '"', '(', ')', '*', 'I', '[', ']', 't', '{', '}' -> 4;
            case '<', '>', 'f', 'k' -> 5;
            case '@', '~' -> 7;
            case '×' -> 6;
            default -> cp < 128 ? 6 : 9;
        };
    }

    private static Text fit(BuildScope scope, Text text, FontSize size, int width) {
        String value = scope.plain(text).replaceAll("\\R", " ");
        if (scope.width(Text.plain(value), size, true) <= width) return Text.plain(value);
        int end = 0;
        while (end < value.length()) {
            int next = value.offsetByCodePoints(end, 1);
            if (scope.width(Text.plain(value.substring(0, next) + "..."), size, true) > width) break;
            end = next;
        }
        return Text.plain(value.substring(0, end) + "...");
    }

    private static Row row(Messages messages, Player viewer, Text slot, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            Text none = Text.of(messages.key("essentials.armorsee.none"));
            return new Row(slot, null, none, none);
        }
        var meta = stack.getItemMeta();
        var custom = meta.customName();
        String name = custom == null ? "" : PlainTextComponentSerializer.plainText().serialize(custom);
        if (name.isBlank()) name = stack.getType().name().toLowerCase(Locale.ROOT).replace('_', ' ');
        String count = "×" + stack.getAmount() + " ";
        var lines = tooltip(stack, viewer);
        // Paper prefixes visible tooltips with a styled name. Hidden tooltips can still carry an operator warning.
        boolean named = !lines.isEmpty() && !meta.isHideTooltip();
        var hint = Component.text().content(count).append(named && custom == null
                ? lines.getFirst() : Component.translatable(stack.getType().translationKey()));
        if (custom != null) hint.appendNewline().append(custom);
        if (meta instanceof Damageable damage) {
            int max = damage.hasMaxDamage() ? damage.getMaxDamage() : stack.getType().getMaxDurability();
            if (max > 0) {
                hint.appendNewline().append(messages.render(Text.of(messages.key("essentials.armorsee.durability")), viewer))
                        .append(Component.text(" " + (max - damage.getDamage()) + "/" + max));
            }
        }
        if (meta.isUnbreakable()) hint.appendNewline().append(messages.render(
                Text.of(messages.key("essentials.armorsee.unbreakable")), viewer));
        var enchantments = new java.util.LinkedHashSet<Component>();
        meta.getEnchants().forEach((e, level) -> enchantments.add(e.displayName(level)));
        if (meta instanceof EnchantmentStorageMeta book) {
            book.getStoredEnchants().forEach((e, level) -> enchantments.add(e.displayName(level)));
        }
        enchantments.forEach(line -> hint.appendNewline().append(line));
        if (meta instanceof BundleMeta bundle && !meta.isHideTooltip()) {
            // Bundle previews are rendered separately from Paper's text lines.
            for (ItemStack item : bundle.getItems()) {
                hint.appendNewline().append(Component.text("  ×" + item.getAmount() + " "))
                        .append(Component.translatable(item.getType().translationKey()));
                var inner = item.getItemMeta().customName();
                if (inner != null) hint.appendSpace().append(inner);
            }
        }
        for (int i = named ? 1 : 0; i < lines.size(); i++) {
            var line = lines.get(i);
            if (enchantments.contains(line)) continue;
            if (meta.isUnbreakable() && line.style(net.kyori.adventure.text.format.Style.empty())
                    .equals(Component.translatable("item.unbreakable"))) continue;
            hint.appendNewline().append(line);
        }
        return new Row(slot, icon(stack.getType()), Text.plain(count + name), Text.literal(hint.build()));
    }

    // Only use static sprites in the 16px column. Smaller dynamic icons snap to a different baseline.
    private static final Set<String> SPRITES;
    static {
        try (var stream = EquipmentPanel.class.getResourceAsStream("/equipment-icons.txt")) {
            String names = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            SPRITES = Set.copyOf(Arrays.asList(names.substring(names.indexOf('\n') + 1).split("\\s+")));
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    static Material icon(Material type) {
        return SPRITES.contains(type.name().toLowerCase(Locale.ROOT)) ? type : Material.PAPER;
    }

    static List<Component> tooltip(ItemStack stack, Player viewer) {
        return stack.computeTooltipLines(TooltipContext.create(), viewer);
    }
}
