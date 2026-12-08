package corp.prime.lib;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** PrimeDev Folia-aware scheduler adapter shared with PrimeChat. */
public final class PrimeScheduler {
    private final JavaPlugin plugin;
    private final boolean folia;
    public PrimeScheduler(JavaPlugin plugin) {
        this.plugin = plugin;
        boolean detected;
        try { Class.forName("io.papermc.paper.threadedregions.RegionizedServer"); detected = true; }
        catch (ClassNotFoundException ignored) { detected = false; }
        this.folia = detected;
    }
    public void run(Runnable task) {
        if (folia) { if (global(task, 0L)) return; throw new IllegalStateException("Folia GlobalRegionScheduler unavailable"); }
        Bukkit.getScheduler().runTask(plugin, task);
    }
    public void runLater(Runnable task, long delay) {
        if (folia) { if (global(task, delay)) return; throw new IllegalStateException("Folia GlobalRegionScheduler unavailable"); }
        Bukkit.getScheduler().runTaskLater(plugin, task, delay);
    }
    public void run(Player player, Runnable task) {
        if (folia && player != null) { if (entity(player, task, 0L)) return; throw new IllegalStateException("Folia EntityScheduler unavailable"); }
        Bukkit.getScheduler().runTask(plugin, task);
    }
    public void runLater(Player player, Runnable task, long delay) {
        if (folia && player != null) { if (entity(player, task, delay)) return; throw new IllegalStateException("Folia EntityScheduler unavailable"); }
        Bukkit.getScheduler().runTaskLater(plugin, task, delay);
    }
    public void runAsync(Runnable task) {
        if (folia) {
            try {
                Object s = Bukkit.class.getMethod("getAsyncScheduler").invoke(null);
                Method m = s.getClass().getMethod("runNow", Plugin.class, Consumer.class);
                m.invoke(s, plugin, (Consumer<Object>) ignored -> task.run());
                return;
            } catch (ReflectiveOperationException | RuntimeException e) { throw new IllegalStateException("Folia AsyncScheduler unavailable", e); }
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
    }
    private boolean global(Runnable task, long delay) {
        try {
            Object s = Bukkit.class.getMethod("getGlobalRegionScheduler").invoke(null);
            Method m = s.getClass().getMethod("runDelayed", Plugin.class, Consumer.class, long.class);
            m.invoke(s, plugin, (Consumer<Object>) ignored -> task.run(), delay);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) { return false; }
    }
    private boolean entity(Player p, Runnable task, long delay) {
        try {
            Object s = p.getClass().getMethod("getScheduler").invoke(p);
            Method m = s.getClass().getMethod("runDelayed", Plugin.class, Consumer.class, Runnable.class, long.class);
            m.invoke(s, plugin, (Consumer<Object>) ignored -> task.run(), null, delay);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) { return false; }
    }
}