package corp.prime.primex;

import corp.prime.lib.PrimeScheduler;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class PrimeX extends JavaPlugin {
    private PrimeScheduler scheduler;
    private SessionTracker sessionTracker;
    private VanishManager vanishManager;
    private HomeManager homeManager;
    private WarpManager warpManager;
    private NavigationServiceBridge navigationBridge;
    private final net.kyori.adventure.text.minimessage.MiniMessage mini = net.kyori.adventure.text.minimessage.MiniMessage.miniMessage();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        scheduler = new PrimeScheduler(this);
        sessionTracker = new SessionTracker();
        vanishManager = new VanishManager(this);
        registerNavigationPermissions();
        homeManager = new HomeManager(this);
        warpManager = new WarpManager(this);
        navigationBridge = new NavigationServiceBridge(this);
        getServer().getPluginManager().registerEvents(sessionTracker, this);
        getServer().getPluginManager().registerEvents(vanishManager, this);
        Bukkit.getOnlinePlayers().forEach(sessionTracker::start);

        boolean externalAfkProvider = Bukkit.getPluginManager().isPluginEnabled("P-AFK")
                || Bukkit.getPluginManager().isPluginEnabled("PrimeChat");

        AfkManager localAfkManager = null;
        if (!externalAfkProvider) {
            localAfkManager = new AfkManager(this);
            getServer().getPluginManager().registerEvents(localAfkManager, this);
            getLogger().info("Локальная AFK-система PrimeX активирована как fallback.");
        } else {
            getLogger().info("Обнаружен внешний AFK-провайдер: PrimeX использует прямой bridge без повторного dispatch.");
        }

        Objects.requireNonNull(getCommand("afk"), "Missing command: afk")
                .setExecutor(new AfkCommand(this, localAfkManager));

        PrimeXCommand handler = new PrimeXCommand(this);
        for (String name : new String[]{
                "primex", "godmode", "heal", "kill", "revive", "die", "maim", "jesus",
                "gm", "gmc", "gms", "gma", "gmsp", "fly", "time", "uptime", "vanish"
        }) {
            PluginCommand command = Objects.requireNonNull(getCommand(name), "Missing command: " + name);
            command.setExecutor(handler);
            command.setTabCompleter(handler);
        }

        NavigationCommand navigationHandler = new NavigationCommand(this);
        for (String name : new String[]{
                "sethome", "home", "delhome", "homes",
                "setwarp", "warp", "delwarp", "warps"
        }) {
            PluginCommand command = Objects.requireNonNull(getCommand(name), "Missing command: " + name);
            command.setExecutor(navigationHandler);
            command.setTabCompleter(navigationHandler);
        }

        getServer().getPluginManager().registerEvents(new JesusListener(this), this);
        getLogger().info("PrimeX " + getDescription().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        if (vanishManager != null) vanishManager.disable();
    }

    public PrimeScheduler scheduler() { return scheduler; }
    public SessionTracker sessionTracker() { return sessionTracker; }
    public VanishManager vanishManager() { return vanishManager; }
    public HomeManager homeManager() { return homeManager; }
    public WarpManager warpManager() { return warpManager; }
    public NavigationServiceBridge navigationBridge() { return navigationBridge; }

    private void registerNavigationPermissions() {
        var manager = getServer().getPluginManager();
        registerPermission(manager, "prime.navigation.home.set", org.bukkit.permissions.PermissionDefault.TRUE);
        registerPermission(manager, "prime.navigation.home.teleport", org.bukkit.permissions.PermissionDefault.TRUE);
        registerPermission(manager, "prime.navigation.home.delete", org.bukkit.permissions.PermissionDefault.TRUE);
        registerPermission(manager, "prime.navigation.home.list", org.bukkit.permissions.PermissionDefault.TRUE);
        registerPermission(manager, "prime.navigation.home.bypass.limit", org.bukkit.permissions.PermissionDefault.OP);
        registerPermission(manager, "prime.navigation.warp.set", org.bukkit.permissions.PermissionDefault.OP);
        registerPermission(manager, "prime.navigation.warp.teleport", org.bukkit.permissions.PermissionDefault.TRUE);
        registerPermission(manager, "prime.navigation.warp.delete", org.bukkit.permissions.PermissionDefault.OP);
        registerPermission(manager, "prime.navigation.warp.list", org.bukkit.permissions.PermissionDefault.TRUE);
    }

    private void registerPermission(org.bukkit.plugin.PluginManager manager, String name,
                                    org.bukkit.permissions.PermissionDefault defaultValue) {
        if (manager.getPermission(name) == null) {
            manager.addPermission(new org.bukkit.permissions.Permission(name, defaultValue));
        }
    }

    public net.kyori.adventure.text.minimessage.MiniMessage miniMessage() { return mini; }
}
