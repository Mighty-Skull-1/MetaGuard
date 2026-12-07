package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.config.ExcessAction;
import dev.mighty.metaguard.config.Messages;
import dev.mighty.metaguard.config.Settings;
import dev.mighty.metaguard.util.ItemBuilder;
import dev.mighty.metaguard.util.MaterialUtil;
import dev.mighty.metaguard.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Item caps editor. */
public final class CapsMenu extends PaginatedMenu<Map.Entry<Material, Integer>> {

    public CapsMenu(MetaGuard plugin, Player viewer) {
        super(plugin, viewer, "<dark_gray>MetaGuard <gray>» <dark_gray>Item Caps");
    }

    @Override
    protected List<Map.Entry<Material, Integer>> entries() {
        return new ArrayList<>(plugin.settings().allCaps().entrySet());
    }

    @Override
    protected ItemStack render(Map.Entry<Material, Integer> entry) {
        Material material = entry.getKey();
        int limit = entry.getValue();
        boolean unlimited = limit < 0;
        return new ItemBuilder(material)
                .amount(unlimited || limit == 0 ? 1 : limit)
                .name("<gold>" + Text.pretty(material))
                .lore(unlimited ? "<gray>Limit: <green>Unlimited"
                        : limit == 0 ? "<gray>Limit: <red>0 (not allowed)"
                        : "<gray>Limit: <white>" + limit)
                .blank()
                .lore("<yellow>Left-click <gray>» +1")
                .lore("<yellow>Right-click <gray>» -1")
                .lore("<yellow>Shift-click <gray>» +5 / -5")
                .lore("<yellow>Middle-click or Q <gray>» Toggle unlimited")
                .lore("<red>Ctrl + Q <gray>» Remove from list")
                .glow(!unlimited)
                .build();
    }

    @Override
    protected void onEntryClick(Map.Entry<Material, Integer> entry, InventoryClickEvent event) {
        Settings s = plugin.settings();
        Material material = entry.getKey();
        int current = s.cap(material);
        ClickType click = event.getClick();

        if (click == ClickType.CONTROL_DROP) {
            s.removeCap(material);
            plugin.messages().send(viewer, "gui-cap-removed", Messages.item(Text.pretty(material)));
            saveAndRefresh();
            return;
        }
        if (click == ClickType.MIDDLE || click == ClickType.DROP) {
            s.setCap(material, current < 0 ? s.lastLimit(material) : Settings.UNLIMITED);
            saveAndRefresh();
            return;
        }
        int step = step(event);
        if (step == 0) {
            return;
        }
        int base = Math.max(0, current);
        s.setCap(material, Math.max(0, Math.min(Settings.MAX_CAP, base + step)));
        saveAndRefresh();
    }

    @Override
    protected void onEmptyClick(InventoryClickEvent event) {
        ItemStack cursor = event.getCursor();
        if (cursor != null && !cursor.getType().isAir()) {
            addCap(cursor.getType());
        }
    }

    private void addCap(Material material) {
        Settings s = plugin.settings();
        if (MaterialUtil.isAir(material)) {
            plugin.messages().send(viewer, "gui-hold-item");
            playError();
            return;
        }
        if (s.hasCapEntry(material)) {
            plugin.messages().send(viewer, "gui-cap-exists", Messages.item(Text.pretty(material)));
            playError();
            return;
        }
        s.setCap(material, 1);
        plugin.messages().send(viewer, "gui-cap-added", Messages.item(Text.pretty(material)));
        playSuccess();
        saveAndRefresh();
    }

    @Override
    protected Menu previousMenu() {
        return new MainMenu(plugin, viewer);
    }

    @Override
    protected void drawExtras() {
        Settings s = plugin.settings();

        set(46, new ItemBuilder(s.excessAction() == ExcessAction.DROP ? Material.DROPPER : Material.LAVA_BUCKET)
                .name("<yellow>Extra items: <white>" + s.excessAction().name())
                .lore("<gray>What happens to items over a cap.")
                .lore("<gray>DROP = drop at feet, DELETE = remove.")
                .lore("<gray>Open chests always get items back first.")
                .blank()
                .lore("<yellow>Click to switch")
                .build(), e -> {
            s.setExcessAction(s.excessAction().next());
            saveAndRefresh();
        });

        set(47, new ItemBuilder(s.capsEnabled() ? Material.LIME_DYE : Material.GRAY_DYE)
                .name("<yellow>Item caps: " + state(s.capsEnabled()))
                .lore("<gray>Turn every cap on or off at once.")
                .blank()
                .lore("<yellow>Click to toggle")
                .build(), e -> {
            s.setCapsEnabled(!s.capsEnabled());
            saveAndRefresh();
        });

        set(51, new ItemBuilder(Material.HOPPER)
                .name("<green>Add an item cap")
                .lore("<gray>Pick up an item from your inventory")
                .lore("<gray>and click here, or hold it in your")
                .lore("<gray>main hand and click here.")
                .build(), e -> {
            ItemStack held = heldItem(e);
            addCap(held == null ? null : held.getType());
        });

        set(52, new ItemBuilder(MaterialUtil.resolveOr("BUNDLE", Material.CHEST))
                .name("<yellow>Count bundle contents: " + state(s.countBundleContents()))
                .lore("<gray>Stops players hiding capped")
                .lore("<gray>items inside bundles.")
                .blank()
                .lore("<yellow>Click to toggle")
                .build(), e -> {
            s.setCountBundleContents(!s.countBundleContents());
            saveAndRefresh();
        });

        set(53, new ItemBuilder(Material.SHULKER_BOX)
                .name("<yellow>Count shulker contents: " + state(s.countShulkerContents()))
                .lore("<gray>Stops players carrying capped")
                .lore("<gray>items inside shulker boxes.")
                .blank()
                .lore("<yellow>Click to toggle")
                .build(), e -> {
            s.setCountShulkerContents(!s.countShulkerContents());
            saveAndRefresh();
        });
    }
}
