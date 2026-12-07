package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.util.ItemBuilder;
import dev.mighty.metaguard.util.SchedulerUtil;
import dev.mighty.metaguard.util.Text;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Base chest menu. The menu is its own InventoryHolder, so {@link MenuListener}
 * can recognise it and cancel every click (no item theft, no dupes).
 */
public abstract class Menu implements InventoryHolder {

    private static final Sound CLICK = Sound.sound(Key.key("minecraft", "ui.button.click"), Sound.Source.MASTER, 0.5f, 1.0f);
    private static final Sound SUCCESS = Sound.sound(Key.key("minecraft", "entity.experience_orb.pickup"), Sound.Source.MASTER, 0.6f, 1.2f);
    private static final Sound ERROR = Sound.sound(Key.key("minecraft", "block.note_block.bass"), Sound.Source.MASTER, 0.7f, 0.7f);

    protected final MetaGuard plugin;
    protected final Player viewer;
    private final Inventory inventory;
    private final Map<Integer, Consumer<InventoryClickEvent>> actions = new HashMap<>();

    protected Menu(MetaGuard plugin, Player viewer, int rows, String titleMiniMessage) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.inventory = Bukkit.createInventory(this, rows * 9, Text.mm(titleMiniMessage));
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    /** Admin-only menus close for players without metaguard.admin. */
    protected boolean adminOnly() {
        return true;
    }

    /** Fills the inventory. Called on open and after every change. */
    protected abstract void draw();

    /** Opens the menu on the viewer's thread (safe to call from a click handler). */
    public final void open() {
        SchedulerUtil.runForEntity(viewer, () -> {
            redraw();
            viewer.openInventory(inventory);
        });
    }

    public final void redraw() {
        inventory.clear();
        actions.clear();
        draw();
    }

    final void handleClick(InventoryClickEvent event) {
        Consumer<InventoryClickEvent> action = actions.get(event.getRawSlot());
        if (action != null) {
            viewer.playSound(CLICK);
            action.accept(event);
        }
    }

    // ------------------------------------------------------------------ helpers

    protected final void set(int slot, ItemStack item) {
        inventory.setItem(slot, item);
    }

    protected final void set(int slot, ItemStack item, Consumer<InventoryClickEvent> action) {
        inventory.setItem(slot, item);
        actions.put(slot, action);
    }

    protected final int size() {
        return inventory.getSize();
    }

    /** Glass pane border around the menu. */
    protected final void border() {
        ItemStack pane = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").build();
        int rows = size() / 9;
        for (int slot = 0; slot < size(); slot++) {
            int row = slot / 9;
            int col = slot % 9;
            if (row == 0 || row == rows - 1 || col == 0 || col == 8) {
                set(slot, pane);
            }
        }
    }

    protected final void backButton(int slot, Supplier<Menu> previous) {
        set(slot, new ItemBuilder(Material.ARROW).name("<yellow>« Back").build(), e -> previous.get().open());
    }

    protected final void closeButton(int slot) {
        set(slot, new ItemBuilder(Material.BARRIER).name("<red>Close").build(),
                e -> SchedulerUtil.runForEntity(viewer, viewer::closeInventory));
    }

    /** Saves config.yml and redraws the menu. Call after changing a setting. */
    protected final void saveAndRefresh() {
        plugin.configManager().save();
        redraw();
    }

    protected final void playSuccess() {
        viewer.playSound(SUCCESS);
    }

    protected final void playError() {
        viewer.playSound(ERROR);
    }

    /** Item on the cursor, or else the item in the main hand. Null if both are empty. */
    protected final ItemStack heldItem(InventoryClickEvent event) {
        ItemStack cursor = event.getCursor();
        if (cursor != null && !cursor.getType().isAir()) {
            return cursor;
        }
        ItemStack hand = viewer.getInventory().getItemInMainHand();
        return hand.getType().isAir() ? null : hand;
    }

    /** +1 / -1 / ±5 step for a click. 0 for clicks that are not +/- clicks. */
    protected static int step(InventoryClickEvent event) {
        return switch (event.getClick()) {
            case LEFT -> 1;
            case RIGHT -> -1;
            case SHIFT_LEFT -> 5;
            case SHIFT_RIGHT -> -5;
            default -> 0;
        };
    }

    /** Toggle state as a nice MiniMessage string. */
    protected static String state(boolean on) {
        return on ? "<green><bold>ON" : "<red><bold>OFF";
    }
}
