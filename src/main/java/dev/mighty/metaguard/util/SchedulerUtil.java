package dev.mighty.metaguard.util;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.function.Consumer;

/**
 * Folia-safe scheduling. Never touches Bukkit.getScheduler().
 * On Paper/Purpur these schedulers run on the main thread.
 * On Folia they run on the thread that owns the entity / global region.
 */
public final class SchedulerUtil {

    private static Plugin plugin;
    private static Boolean folia;

    private SchedulerUtil() {
    }

    public static void init(Plugin owner) {
        plugin = owner;
    }

    /** True when running on Folia (regionised threading). */
    public static boolean isFolia() {
        if (folia == null) {
            boolean found;
            try {
                Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
                found = true;
            } catch (ClassNotFoundException ex) {
                found = false;
            }
            folia = found;
        }
        return folia;
    }

    /** Runs the task on the entity's owning thread on the next tick. Returns false if the entity is gone. */
    public static boolean runForEntity(Entity entity, Runnable task) {
        return entity.getScheduler().run(plugin, scheduled -> task.run(), null) != null;
    }

    /** Runs the task on the entity's owning thread after a delay. Returns false if the entity is gone. */
    public static boolean runForEntityLater(Entity entity, long delayTicks, Runnable task) {
        return entity.getScheduler().runDelayed(plugin, scheduled -> task.run(), null, Math.max(1L, delayTicks)) != null;
    }

    /** Repeating task bound to an entity. Stops on its own when the entity is removed. */
    public static ScheduledTask runForEntityTimer(Entity entity, long delayTicks, long periodTicks, Consumer<ScheduledTask> task) {
        return entity.getScheduler().runAtFixedRate(plugin, task, null, Math.max(1L, delayTicks), Math.max(1L, periodTicks));
    }

    /** Runs the task on the global region thread (main thread on Paper). */
    public static void runGlobal(Runnable task) {
        Bukkit.getGlobalRegionScheduler().run(plugin, scheduled -> task.run());
    }

    /** Cancels everything this plugin scheduled on the global and async schedulers. */
    public static void cancelAll() {
        if (plugin == null) {
            return;
        }
        Bukkit.getGlobalRegionScheduler().cancelTasks(plugin);
        Bukkit.getAsyncScheduler().cancelTasks(plugin);
    }
}
