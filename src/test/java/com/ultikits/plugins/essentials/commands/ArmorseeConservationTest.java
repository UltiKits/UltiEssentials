package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.Material;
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

    @Autowired
    private Messages messages;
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
        assertThat(viewer.performCommand("armorsee " + target.getName())).isTrue();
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
