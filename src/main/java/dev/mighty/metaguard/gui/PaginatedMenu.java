package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * 6-row menu with 28 content slots and page arrows.
 * Bottom row: 45 back, 48 previous, 49 close, 50 next. Slots 46, 47, 51, 52, 53 are free for extra buttons.
 */
public abstract class PaginatedMenu<T> extends Menu {

    protected static final int[] CONTENT_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private int page;

    protected PaginatedMenu(MetaGuard plugin, Player viewer, String title) {
        super(plugin, viewer, 6, title);
    }

    protected abstract List<T> entries();

    protected abstract ItemStack render(T entry);

    protected abstract void onEntryClick(T entry, InventoryClickEvent event);

    /** Click on an empty content slot (e.g. to add the cursor item). */
    protected void onEmptyClick(InventoryClickEvent event) {
    }

    /** The menu the Back button goes to. */
    protected abstract Menu previousMenu();

    /** Extra buttons for slots 46, 47, 51, 52, 53. */
    protected abstract void drawExtras();

    /** Shown in an empty list. */
    protected ItemStack emptyIcon() {
        return null;
    }

    @Override
    protected final void draw() {
        border();
        List<T> list = entries();
        int perPage = CONTENT_SLOTS.length;
        int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));

        int start = page * perPage;
        for (int i = 0; i < perPage; i++) {
            int slot = CONTENT_SLOTS[i];
            int index = start + i;
            if (index < list.size()) {
                T entry = list.get(index);
                set(slot, render(entry), e -> onEntryClick(entry, e));
            } else {
                set(slot, null, this::onEmptyClick);
            }
        }
        if (list.isEmpty() && emptyIcon() != null) {
            set(22, emptyIcon(), this::onEmptyClick);
        }

        backButton(45, this::previousMenu);
        closeButton(49);
        if (page > 0) {
            set(48, new ItemBuilder(Material.ARROW).name("<yellow>« Previous page")
                    .lore("<gray>Page " + page + " of " + pages).build(), e -> {
                page--;
                redraw();
            });
        }
        if (page < pages - 1) {
            set(50, new ItemBuilder(Material.ARROW).name("<yellow>Next page »")
                    .lore("<gray>Page " + (page + 2) + " of " + pages).build(), e -> {
                page++;
                redraw();
            });
        }
        drawExtras();
    }
}
