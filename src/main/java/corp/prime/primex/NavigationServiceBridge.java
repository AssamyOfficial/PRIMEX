package corp.prime.primex;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Optional, reflection-based consumer of PrimeAPI NavigationService.
 * PrimeX remains fully functional when PrimeAPI or a navigation provider
 * is not installed.
 */
public final class NavigationServiceBridge {
    private static final String SERVICE_CLASS = "corp.prime.api.navigation.NavigationService";
    private final PrimeX plugin;

    public NavigationServiceBridge(PrimeX plugin) {
        this.plugin = plugin;
    }

    private Object provider() {
        try {
            var api = Bukkit.getPluginManager().getPlugin("PrimeAPI");
            if (api == null || !api.isEnabled()) return null;

            Class<?> serviceClass = Class.forName(SERVICE_CLASS, true, api.getClass().getClassLoader());
            @SuppressWarnings({"rawtypes", "unchecked"})
            RegisteredServiceProvider<?> registration =
                    Bukkit.getServicesManager().getRegistration((Class) serviceClass);
            return registration == null ? null : registration.getProvider();
        } catch (ClassNotFoundException | LinkageError exception) {
            return null;
        } catch (RuntimeException exception) {
            plugin.getLogger().warning("PrimeAPI NavigationService lookup failed: " + exception.getMessage());
            return null;
        }
    }

    public boolean isAvailable() {
        return provider() != null;
    }

    public Result execute(Player actor, String actionName, String argument) {
        try {
            Object provider = provider();
            if (provider == null) return null;

            var api = Bukkit.getPluginManager().getPlugin("PrimeAPI");
            ClassLoader loader = api.getClass().getClassLoader();
            Class<?> serviceClass = Class.forName(SERVICE_CLASS, true, loader);
            Class<?> actionClass = Class.forName(
                    "corp.prime.api.navigation.NavigationAction", true, loader);
            @SuppressWarnings({"rawtypes", "unchecked"})
            Object action = Enum.valueOf((Class<? extends Enum>) actionClass, actionName);

            Method execute = serviceClass.getMethod(
                    "execute", Player.class, actionClass, String.class, Player.class);
            Object response = execute.invoke(provider, actor, action, argument, null);
            return readResult(response);
        } catch (ReflectiveOperationException | LinkageError | IllegalArgumentException exception) {
            plugin.getLogger().warning("PrimeAPI navigation operation failed: " + exception.getMessage());
            return new Result("INTERNAL_ERROR", "navigation.internal_error");
        }
    }

    public List<String> entries(Player viewer, String typeName) {
        try {
            Object provider = provider();
            if (provider == null) return List.of();

            var api = Bukkit.getPluginManager().getPlugin("PrimeAPI");
            ClassLoader loader = api.getClass().getClassLoader();
            Class<?> serviceClass = Class.forName(SERVICE_CLASS, true, loader);
            Class<?> typeClass = Class.forName(
                    "corp.prime.api.navigation.NavigationEntryType", true, loader);
            @SuppressWarnings({"rawtypes", "unchecked"})
            Object type = Enum.valueOf((Class<? extends Enum>) typeClass, typeName);

            Method getEntries = serviceClass.getMethod("getEntries", Player.class, typeClass);
            Object response = getEntries.invoke(provider, viewer, type);
            if (!(response instanceof Iterable<?> iterable)) return List.of();

            List<String> names = new ArrayList<>();
            for (Object entry : iterable) {
                Object name = entry.getClass().getMethod("name").invoke(entry);
                if (name instanceof String value && !value.isBlank()) names.add(value);
            }
            return List.copyOf(names);
        } catch (ReflectiveOperationException | LinkageError | IllegalArgumentException exception) {
            plugin.getLogger().warning("PrimeAPI navigation entries lookup failed: " + exception.getMessage());
            return List.of();
        }
    }

    private Result readResult(Object response) throws ReflectiveOperationException {
        if (response == null) return new Result("INTERNAL_ERROR", "navigation.empty_result");
        Object status = response.getClass().getMethod("status").invoke(response);
        Object messageKey = response.getClass().getMethod("messageKey").invoke(response);
        return new Result(
                status == null ? "INTERNAL_ERROR" : status.toString(),
                messageKey == null ? "" : messageKey.toString());
    }

    public record Result(String status, String messageKey) {
        public boolean success() {
            return "SUCCESS".equals(status);
        }
    }
}
