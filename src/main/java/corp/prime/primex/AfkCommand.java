package corp.prime.primex;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class AfkCommand implements CommandExecutor {
    private final PrimeX plugin;
    private final AfkManager manager;

    public AfkCommand(PrimeX plugin, AfkManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            manager.sendConsole(sender);
            return true;
        }
        if (!plugin.getConfig().getBoolean("settings.afk.enabled", true)) {
            manager.send(player, "afk-feature-disabled");
            return true;
        }
        if (!player.hasPermission("primex.afk")) {
            manager.send(player, "no-permission");
            return true;
        }
        if (!manager.isAfk(player)) {
            long seconds = manager.getCombatSecondsLeft(player);
            if (seconds > 0L) {
                manager.send(player, "afk-combat", seconds);
                return true;
            }
        }
        boolean enabled = manager.toggle(player);
        manager.send(player, enabled ? "afk-enabled" : "afk-disabled");
        return true;
    }
}
