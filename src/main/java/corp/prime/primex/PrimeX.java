package corp.prime.primex;

import corp.prime.lib.PrimeScheduler;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class PrimeX extends JavaPlugin {
    private PrimeScheduler scheduler;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        scheduler = new PrimeScheduler(this);

        PrimeXCommand handler = new PrimeXCommand(this);
        for (String name : new String[]{
                "primex", "godmode", "heal", "kill", "revive", "die", "maim", "jesus",
                "gm", "gmc", "gms", "gma", "gmsp", "fly"
        }) {
            PluginCommand command = Objects.requireNonNull(getCommand(name), "Missing command: " + name);
            command.setExecutor(handler);
            command.setTabCompleter(handler);
        }

        getServer().getPluginManager().registerEvents(new JesusListener(this), this);
        getLogger().info("PrimeX " + getDescription().getVersion() + " enabled.");
    }

    public PrimeScheduler scheduler() {
        return scheduler;
    }
}
