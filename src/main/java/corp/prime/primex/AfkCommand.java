package corp.prime.primex;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;
import java.util.logging.Level;

public final class AfkCommand implements CommandExecutor {
    private final PrimeX plugin;
    private final AfkManager localManager;

    public AfkCommand(PrimeX plugin, AfkManager localManager) {
        this.plugin = plugin;
        this.localManager = localManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                    .deserialize(plugin.getConfig().getString("messages.players-only", "<red>Только игрок.</red>")));
            return true;
        }

        Object primeApiAfk = findPrimeApiService();
        Object pafk = primeApiAfk == null ? findPAfkService() : null;
        Object primeChatManager = primeApiAfk == null && pafk == null ? findPrimeChatManager() : null;

        boolean currentlyAfk = primeApiAfk != null
                ? booleanCall(primeApiAfk, "isAfk", player)
                : pafk != null
                    ? booleanCall(pafk, "isAfk", player)
                    : primeChatManager != null
                        ? booleanCall(primeChatManager, "isAfk", player)
                        : localManager != null && localManager.isAfk(player);

        if (!plugin.getConfig().getBoolean("settings.afk.enabled", true) && !currentlyAfk) {
            send(player, "afk-feature-disabled");
            return true;
        }

        if (primeApiAfk != null) {
            boolean pafkOwnsService = Bukkit.getPluginManager().isPluginEnabled("P-AFK");
            if (pafkOwnsService && !player.hasPermission("pafk.use")) {
                send(player, "no-permission");
                return true;
            }
            if (!pafkOwnsService && !player.hasPermission("primex.afk")) {
                send(player, "no-permission");
                return true;
            }
            long combat = numberCall(primeApiAfk, "getCombatSecondsLeft", player);
            if (!currentlyAfk && combat > 0L
                    && (!pafkOwnsService || !player.hasPermission("pafk.bypass.combat"))) {
                send(player, "afk-combat", combat);
                return true;
            }
            boolean changed = booleanCall(primeApiAfk, "setAfk", player, !currentlyAfk);
            if (!changed && !currentlyAfk) {
                combat = numberCall(primeApiAfk, "getCombatSecondsLeft", player);
                if (combat > 0L) send(player, "afk-combat", combat);
                else send(player, "afk-feature-disabled");
            }
            return true;
        }

        if (pafk != null) {
            if (!player.hasPermission("pafk.use")) {
                send(player, "no-permission");
                return true;
            }
            long combat = numberCall(pafk, "getCombatSecondsLeft", player);
            if (!currentlyAfk && combat > 0L && !player.hasPermission("pafk.bypass.combat")) {
                send(player, "afk-combat", combat);
                return true;
            }
            boolean changed = booleanCall(pafk, "setAfk", player, !currentlyAfk);
            if (!changed && !currentlyAfk) {
                combat = numberCall(pafk, "getCombatSecondsLeft", player);
                if (combat > 0L) send(player, "afk-combat", combat);
                else send(player, "afk-feature-disabled");
            }
            return true;
        }

        if (primeChatManager != null) {
            if (!player.hasPermission("primechat.afk")) {
                send(player, "no-permission");
                return true;
            }
            long combat = numberCall(primeChatManager, "getCombatSecondsLeft", player);
            if (!currentlyAfk && combat > 0L) {
                send(player, "afk-combat", combat);
                return true;
            }
            boolean nowAfk = booleanCall(primeChatManager, "toggle", player);
            send(player, nowAfk ? "afk-enabled" : "afk-disabled");
            return true;
        }

        if (localManager == null) {
            send(player, "afk-feature-disabled");
            return true;
        }
        if (!player.hasPermission("primex.afk")) {
            send(player, "no-permission");
            return true;
        }
        if (!currentlyAfk) {
            long combat = localManager.getCombatSecondsLeft(player);
            if (combat > 0L) {
                send(player, "afk-combat", combat);
                return true;
            }
        }
        boolean enabled = localManager.toggle(player);
        send(player, enabled ? "afk-enabled" : "afk-disabled");
        return true;
    }

    private Object findPrimeApiService() {
        Plugin api = Bukkit.getPluginManager().getPlugin("PrimeAPI");
        if (api == null || !api.isEnabled()) return null;
        try {
            Class<?> contract = api.getClass().getClassLoader()
                    .loadClass("corp.prime.api.afk.AfkService");
            Method load = Bukkit.getServicesManager().getClass().getMethod("load", Class.class);
            Object provider = load.invoke(Bukkit.getServicesManager(), contract);
            if (provider == null) {
                plugin.getLogger().fine("PrimeAPI is enabled, but no AfkService provider is registered; checking legacy providers.");
                return null;
            }
            provider.getClass().getMethod("isAfk", Player.class);
            provider.getClass().getMethod("setAfk", Player.class, boolean.class);
            provider.getClass().getMethod("getCombatSecondsLeft", Player.class);
            return provider;
        } catch (ReflectiveOperationException | LinkageError exception) {
            plugin.getLogger().log(Level.WARNING,
                    "PrimeAPI AFK integration could not be initialized; falling back to legacy AFK providers.",
                    exception);
            return null;
        }
    }

    private Object findPAfkService() {
        Plugin owner = Bukkit.getPluginManager().getPlugin("P-AFK");
        if (owner == null || !owner.isEnabled()) return null;
        for (RegisteredServiceProvider<?> registration : Bukkit.getServicesManager().getRegistrations(owner)) {
            Object provider = registration.getProvider();
            try {
                provider.getClass().getMethod("isAfk", Player.class);
                provider.getClass().getMethod("setAfk", Player.class, boolean.class);
                return provider;
            } catch (NoSuchMethodException ignored) { }
        }
        return null;
    }

    private Object findPrimeChatManager() {
        Plugin owner = Bukkit.getPluginManager().getPlugin("PrimeChat");
        if (owner == null || !owner.isEnabled()) return null;
        try {
            Method getter = owner.getClass().getMethod("getAfkManager");
            getter.setAccessible(true);
            return getter.invoke(owner);
        } catch (ReflectiveOperationException exception) {
            plugin.getLogger().log(Level.WARNING,
                    "PrimeChat AFK integration could not be initialized: " + exception.getMessage(), exception);
            return null;
        }
    }

    private boolean booleanCall(Object target, String methodName, Object... args) {
        Object result = invoke(target, methodName, args);
        return result instanceof Boolean value && value;
    }

    private long numberCall(Object target, String methodName, Object... args) {
        Object result = invoke(target, methodName, args);
        return result instanceof Number number ? number.longValue() : 0L;
    }

    private Object invoke(Object target, String methodName, Object... args) {
        if (target == null) return null;
        try {
            Class<?>[] types = new Class<?>[args.length];
            for (int i = 0; i < args.length; i++) types[i] = args[i] instanceof Player ? Player.class : args[i].getClass();
            Method method = target.getClass().getMethod(methodName, types);
            return method.invoke(target, args);
        } catch (ReflectiveOperationException exception) {
            plugin.getLogger().log(Level.WARNING, "AFK bridge call failed (" + methodName + ").", exception);
            return null;
        }
    }

    private void send(Player player, String key) { send(player, key, -1L); }

    private void send(Player player, String key, long seconds) {
        String prefix = plugin.getConfig().getString("settings.prefix", "");
        String message = plugin.getConfig().getString("messages." + key, "<gray>Сообщение не найдено.</gray>");
        if (seconds >= 0L) message = message.replace("%seconds%", String.valueOf(seconds));
        player.sendMessage(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(prefix + " " + message));
    }
}
