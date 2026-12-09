package corp.prime.primex;

import corp.prime.lib.PrimeScheduler;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class PrimeX extends JavaPlugin {
    private PrimeScheduler scheduler;\n    private SessionTracker sessionTracker;\n    private VanishManager vanishManager;\n    private final net.kyori.adventure.text.minimessage.MiniMessage mini = net.kyori.adventure.text.minimessage.MiniMessage.miniMessage();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        scheduler = new PrimeScheduler(this);\n        sessionTracker = new SessionTracker();\n        vanishManager = new VanishManager(this);\n        getServer().getPluginManager().registerEvents(sessionTracker, this);\n        getServer().getPluginManager().registerEvents(vanishManager, this);\n        Bukkit.getOnlinePlayers().forEach(sessionTracker::start);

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

        getServer().getPluginManager().registerEvents(new JesusListener(this), this);
        getLogger().info("PrimeX " + getDescription().getVersion() + " enabled.");
    }

    @Override\n    public void onDisable() {\n        if (vanishManager != null) vanishManager.disable();\n    }\n\n    public PrimeScheduler scheduler() { return scheduler; }\n    public SessionTracker sessionTracker() { return sessionTracker; }\n    public VanishManager vanishManager() { return vanishManager; }\n    public net.kyori.adventure.text.minimessage.MiniMessage miniMessage() { return mini; }
}
