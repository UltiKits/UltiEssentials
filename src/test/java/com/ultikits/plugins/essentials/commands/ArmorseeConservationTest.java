package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.ui.*;
import com.ultikits.ultitools.testkit.ui.TestDialogs;
import org.bukkit.Material;
import com.ultikits.ultitools.ui.layout.*;
import com.ultikits.ultitools.text.Text;
import com.ultikits.ultitools.testkit.ui.TestLayout;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import java.util.List;
import static org.mockito.Mockito.*;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class ArmorseeConservationTest {
    @Test
    void emptySlots(ServerMock server, TestDialogs dialogs) {
        var player = server.addPlayer("Alice");
        player.setOp(true);
        player.setLocale(java.util.Locale.ENGLISH);
        player.performCommand("armorsee Alice");
        new TestTime(server).advanceTicks(2);
        assertThat(dialogs.layout(player).orElseThrow().lines()).contains("Helmet", "Chestplate", "Leggings", "Boots", "Off hand", "None");
    }

    // MockBukkit has no CraftItemStack delegate for Paper tooltip computation.
    private org.mockito.MockedStatic<EquipmentPanel> stubPaperTooltip() {
        return mockStatic(EquipmentPanel.class, invocation -> invocation.getMethod().getName().equals("tooltip")
                ? List.of(Component.text("Native lore")) : invocation.callRealMethod());
    }

    @Test
    void preservesTitleAndDetails(ServerMock server, TestDialogs dialogs) {
        var p = server.addPlayer("ArmorOwner");
        p.setLocale(java.util.Locale.CHINESE);
        p.setOp(true);
        var helmet = new ItemStack(Material.DIAMOND_HELMET);
        var meta = (Damageable) helmet.getItemMeta();
        meta.setDamage(7);
        meta.customName(Component.text("<red>Long custom name".repeat(3)));
        meta.addEnchant(Enchantment.PROTECTION, 4, true);
        helmet.setItemMeta(meta);
        p.getInventory().setHelmet(helmet);
        var book = new ItemStack(Material.ENCHANTED_BOOK);
        var stored = (EnchantmentStorageMeta) book.getItemMeta();
        stored.addStoredEnchant(Enchantment.MENDING, 1, true);
        stored.addStoredEnchant(Enchantment.UNBREAKING, 3, true);
        book.setItemMeta(stored);
        p.getInventory().setItemInOffHand(book);
        var title = Text.literal(Component.text("Staff gear", net.kyori.adventure.text.format.NamedTextColor.GOLD));
        try (var ignored = stubPaperTooltip()) {
            var layout = EquipmentPanel.draw(messages, p, title, p.getInventory());
            assertThat(layout.title()).isSameAs(title);
            var plain = (Choice<?>) layout.fallback();
            assertThat(plain.title()).isSameAs(title);
            assertThat(plain.options()).hasSize(5);
            var scope = TestLayout.scope(layout, p.locale(), text -> messages.render(text, p));
            assertThat(scope.plain(plain.options().get(1).label())).isEqualTo("胸甲 无");
            var gson = GsonComponentSerializer.gson();
            assertThat(gson.serialize(messages.render(plain.options().getFirst().tooltip(), p)))
                    .contains("Long custom name", "Native lore", "protection", "356/363", "×1");
            assertThat(gson.serialize(messages.render(plain.options().getLast().tooltip(), p)))
                    .contains("mending", "unbreaking");
            p.performCommand("armorsee ArmorOwner");
            new TestTime(server).advanceTicks(2);
            var panel = dialogs.layout(p).orElseThrow();
            assertThat(panel.lines()).contains("头盔", "胸甲", "护腿", "靴子", "副手", "无");
            assertThat(panel.targets()).anyMatch(t -> t.hint().contains("Native lore"));
            dialogs.close(p);
            assertThat(p.getInventory().getHelmet()).isEqualTo(helmet);
            assertThat(p.getInventory().getItemInOffHand()).isEqualTo(book);
        }
    }

    @Test
    void fullShulkersFit(ServerMock server) {
        var p = server.addPlayer();
        var box = new ItemStack(Material.SHULKER_BOX);
        var block = (org.bukkit.inventory.meta.BlockStateMeta) box.getItemMeta();
        var shulker = (org.bukkit.block.ShulkerBox) block.getBlockState();
        var item = new ItemStack(Material.DIAMOND_HELMET);
        item.addUnsafeEnchantment(Enchantment.PROTECTION, 4);
        for (int i = 0; i < 27; i++) shulker.getInventory().setItem(i, item.clone());
        block.setBlockState(shulker);
        block.addEnchant(Enchantment.UNBREAKING, 3, true);
        box.setItemMeta(block);
        var inventory = mock(org.bukkit.inventory.PlayerInventory.class, invocation -> box);
        try (var ignored = stubPaperTooltip()) {
            var layout = EquipmentPanel.draw(messages, p, Text.plain("Gear"), inventory);
            var scope = TestLayout.scope(layout, p.locale(), text -> messages.render(text, p));
            var root = (Node.Stack<?>) ((UiComponent<?>) layout.root()).build(scope);
            var json = new com.google.gson.GsonBuilder()
                    .registerTypeHierarchyAdapter(Component.class, (com.google.gson.JsonSerializer<Component>)
                            (component, type, context) -> GsonComponentSerializer.gson().serializeToTree(component))
                    .registerTypeAdapter(Node.class, (com.google.gson.JsonSerializer<Node<?>>)
                            (node, type, context) -> context.serialize(node, node.getClass()))
                    .create().toJson(root);
            int bytes = json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
            System.out.println("Equipment layout JSON bytes " + bytes);
            assertThat(bytes).isBetween(2000, 120 * 1024 - 1);
        }
    }

    @Autowired
    private Messages messages;
    @Autowired private ArmorseeCommand command;
    private PlayerMock viewer;
    private PlayerMock target;
    private ItemStack[] equipment;
    private ItemStack offhand;
    private TestTime time;

    private void openEquipmentView(ServerMock server, boolean self) {
        viewer = server.addPlayer();
        target = self ? viewer : server.addPlayer();
        viewer.setOp(true);
        equipment = new ItemStack[]{new ItemStack(Material.IRON_BOOTS), new ItemStack(Material.GOLDEN_LEGGINGS),
                new ItemStack(Material.DIAMOND_CHESTPLATE), new ItemStack(Material.LEATHER_HELMET)};
        offhand = new ItemStack(Material.SHIELD);
        target.getInventory().setArmorContents(Arrays.stream(equipment).map(ItemStack::clone).toArray(ItemStack[]::new));
        target.getInventory().setItemInOffHand(offhand.clone());
        viewer.getInventory().setItem(0, new ItemStack(Material.APPLE, 3));

        while (viewer.nextComponentMessage() != null) {
        }
        // Keep exercising all transfer protections for clients without dialog support.
        var real = command.ui;
        var unsupported = mock(UiService.class, org.mockito.AdditionalAnswers.delegatesTo(real));
        UiSession<Integer> session = mock(UiSession.class);
        when(session.result()).thenReturn(java.util.concurrent.CompletableFuture.completedFuture(
                new UiResult.Closed<>(CloseReason.UNSUPPORTED)));
        doReturn(session).when(unsupported).show(eq(viewer), any(Layout.class));
        try (var panel = stubPaperTooltip()) {
            command.ui = unsupported;
            assertThat(viewer.performCommand("armorsee " + target.getName())).isTrue();
            new TestTime(server).advanceTicks(3);
        } finally {
            command.ui = real;
        }
        new MessageAssertions(messages).assertMessage(viewer, messages.key("essentials.armorsee.viewing"),
                Arg.string("player", target.getName()));
        time = new TestTime(server);
        time.advanceTicks(1);
        var display = viewer.getOpenInventory().getTopInventory();
        assertThat(display.getSize()).isEqualTo(9);
        assertThat(display.getItem(0)).isEqualTo(equipment[3]);
        assertThat(display.getItem(1)).isEqualTo(equipment[2]);
        assertThat(display.getItem(2)).isEqualTo(equipment[1]);
        assertThat(display.getItem(3)).isEqualTo(equipment[0]);
        assertThat(display.getItem(5)).isEqualTo(offhand);
    }

    @Test
    void staffCanInspectTheirOwnGear(ServerMock server) {
        openEquipmentView(server, true);
        assertContentsUnchanged(null);
    }

    @ParameterizedTest
    @CsvSource({
            "LEFT, PICKUP_ALL, 0", "RIGHT, PICKUP_HALF, 1", "SHIFT_LEFT, MOVE_TO_OTHER_INVENTORY, 2",
            "NUMBER_KEY, HOTBAR_SWAP, 3", "SWAP_OFFHAND, HOTBAR_SWAP, 5", "DROP, DROP_ONE_SLOT, 5",
            "SHIFT_LEFT, MOVE_TO_OTHER_INVENTORY, 9", "DOUBLE_CLICK, COLLECT_TO_CURSOR, 9",
            "LEFT, PLACE_ALL, 4"
    })
    void preventsTransfers(ClickType click, InventoryAction action, int slot, ServerMock server) {
        openEquipmentView(server, false);
        ItemStack cursor = switch (action) {
            case COLLECT_TO_CURSOR -> equipment[3].clone();
            case PLACE_ALL -> new ItemStack(Material.STICK);
            default -> null;
        };
        viewer.setItemOnCursor(cursor);
        var event = new InventoryClickEvent(viewer.getOpenInventory(), InventoryType.SlotType.CONTAINER,
                slot, click, action, click == ClickType.NUMBER_KEY ? 0 : -1);
        viewer.getServer().getPluginManager().callEvent(event);

        assertThat(event.isCancelled()).isTrue();
        time.advanceTicks(3);
        assertContentsUnchanged(cursor);
    }

    @Test
    void preventsDraggingAcrossTheDisplay(ServerMock server) {
        openEquipmentView(server, false);
        ItemStack cursor = new ItemStack(Material.APPLE, 3);
        viewer.setItemOnCursor(cursor);
        var event = new InventoryDragEvent(viewer.getOpenInventory(), new ItemStack(Material.APPLE), cursor,
                false, Map.of(4, new ItemStack(Material.APPLE), 9, new ItemStack(Material.APPLE)));
        viewer.getServer().getPluginManager().callEvent(event);

        assertThat(event.isCancelled()).isTrue();
        time.advanceTicks(3);
        assertContentsUnchanged(cursor);
    }

    private void assertContentsUnchanged(ItemStack cursor) {
        assertThat(target.getInventory().getArmorContents()).containsExactly(equipment);
        assertThat(target.getInventory().getItemInOffHand()).isEqualTo(offhand);
        assertThat(viewer.getInventory().getStorageContents()).filteredOn(item -> item != null && !item.isEmpty())
                .containsExactly(new ItemStack(Material.APPLE, 3));
        assertThat(viewer.getItemOnCursor().isEmpty() ? null : viewer.getItemOnCursor()).isEqualTo(cursor);
    }
}
