package corp.prime.primex;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.logging.Level;

/**
 * Runtime lookup for the optional PrimeAPI AFK service.
 *
 * <p>PrimeAPI types are intentionally resolved through the PrimeAPI plugin's
 * class loader so PrimeX can still load when PrimeAPI is not installed.</p>
 */
public final class PrimeApiAfkLookup {
    private final PrimeX plugin;

    public PrimeApiAfkLookup(PrimeX plugin) {
        this.plugin = plugin;
    }

    public Object findService() {
        Plugin api = Bukkit.getPluginManager().getPlugin("PrimeAPI");
        if (api == null || !api.isEnabled()) return null;

        try {
            Class<?> contract = api.getClass().getClassLoader()
                    .loadClass("corp.prime.api.afk.AfkService");
            Method load = Bukkit.getServicesManager().getClass().getMethod("load", Class.class);
            Object provider = load.invoke(Bukkit.getServicesManager(), contract);
            if (provider == null) {
                plugin.getLogger().fine("PrimeAPI is enabled, but no AfkService provider is registered.");
                return null;
            }
            provider.getClass().getMethod("isAfk", Player.class);
            provider.getClass().getMethod("setAfk", Player.class, boolean.class);
            provider.getClass().getMethod("getCombatSecondsLeft", Player.class);
            return provider;
        } catch (ReflectiveOperationException | LinkageError exception) {
            plugin.getLogger().log(Level.WARNING,
                    "PrimeAPI AFK integration could not be initialized; legacy providers will be checked.",
                    exception);
            return null;
        }
    }
}
