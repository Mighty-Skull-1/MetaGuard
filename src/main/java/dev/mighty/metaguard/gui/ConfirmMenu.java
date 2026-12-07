package dev.mighty.metaguard.gui;

import dev.mighty.metaguard.MetaGuard;
import dev.mighty.metaguard.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.function.Supplier;

/** Generic "Are you sure?" screen. */
public final class ConfirmMenu extends Menu {

    private final ItemStack info;
    private final String confirmText;
    private final Runnable onConfirm;
    private final Supplier<Menu> onCancel;

    /**
     * @param onConfirm runs on Confirm. It should open the next menu itself.
     * @param onCancel  the menu Cancel goes back to.
     */
    public ConfirmMenu(MetaGuard plugin, Player viewer, String title, ItemStack info, String confirmText,
                       Runnable onConfirm, Supplier<Menu> onCancel) {
        super(plugin, viewer, 3, title);
        this.info = info;
        this.confirmText = confirmText;
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
    }

    @Override
    protected void draw() {
        border();

        set(11, new ItemBuilder(Material.LIME_CONCRETE)
                .name("<green><bold>Confirm")
                .lore("<gray>" + confirmText)
                .build(), e -> {
            playSuccess();
            onConfirm.run();
        });

        set(13, info);

        set(15, new ItemBuilder(Material.RED_CONCRETE)
                .name("<red><bold>Cancel")
                .lore("<gray>Go back without changing anything.")
                .build(), e -> onCancel.get().open());
    }
}
